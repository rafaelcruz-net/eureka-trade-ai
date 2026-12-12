package com.memetrade.pnl.web;

import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.application.PaperPnlHistoryQuery;
import com.memetrade.pnl.domain.PnlSeries;
import com.memetrade.pnl.domain.PnlSeries.Period;
import com.memetrade.pnl.web.PnlHistoryDtos.PaperPnlHistoryDto;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.ProblemWriter;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261211-canvas-charts U1, C1 (F2; BR2.1, BR2.2, BR2.8; NFR4.1, NFR4.2, NFR4.4, NFR8.6): the series of the P&L PAPER of
 * the person of the token. The order is the limiter (30 reads per person and minute, {@code 429} with
 * {@code Retry-After}), then the validation of {@code period} (absent, repeated or not exactly {@code 1D}, {@code 7D} or
 * {@code 30D} is {@code 400 VALIDATION_FAILED}, never echoing the value), then the database. There is no account
 * parameter: an unknown query parameter (for example {@code userId}) is ignored and never used. The new acceptance of
 * the terms is enforced by the filters of today before this controller. PAPER only.
 */
@RestController
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class PnlHistoryController {

    private static final Logger log = LoggerFactory.getLogger(PnlHistoryController.class);

    static final String READS = "charts.series.reads";

    private final PaperPnlHistoryQuery query;
    private final PnlHistoryRateLimiter limiter;
    private final AuthContext auth;
    private final MeterRegistry meters;

    public PnlHistoryController(
            PaperPnlHistoryQuery query, PnlHistoryRateLimiter limiter, AuthContext auth, MeterRegistry meters) {
        this.query = query;
        this.limiter = limiter;
        this.auth = auth;
        this.meters = meters;
    }

    @Operation(
            operationId = "getPaperPnlHistory",
            summary = "Série horária do P&L PAPER da conta autenticada (FR1.7). Só PAPER, nunca somada a outro modo"
                    + " (C-01).",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Série do período, só com horas fechadas (a hora hh a partir de hh:20 UTC,"
                                + " ADR-007)"),
                @ApiResponse(
                        responseCode = "400",
                        description = "VALIDATION_FAILED: período ausente ou fora de 1D, 7D e 30D",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "403",
                        description = "TERMS_REACCEPTANCE_REQUIRED: versão nova dos termos sem aceite",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "429",
                        description = "RATE_LIMITED: o limite de leitura por pessoa das rotas do painel (Retry-After"
                                + " diz quando tentar de novo)",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "SERVICE_UNAVAILABLE: não foi possível ler a série agora",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/pnl/paper/history")
    public ResponseEntity<PaperPnlHistoryDto> history(
            @Parameter(
                            required = true,
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"1D", "7D", "30D"}))
                    @RequestParam(required = false)
                    String period,
            @Parameter(hidden = true) @RequestParam MultiValueMap<String, String> parameters) {
        Principal person = auth.current();
        limiter.acquire(person).ifPresent(wait -> {
            reads("none", "rate_limited").increment();
            throw new ApiException(
                    ErrorCode.RATE_LIMITED,
                    "Too many reads of the series; try again later.",
                    List.of(),
                    null,
                    Map.of("Retry-After", String.valueOf(wait.toSeconds())));
        });
        Period chosen = period(parameters.get("period"));
        PnlSeries series;
        try {
            series = query.read(person, chosen);
        } catch (DataAccessException failure) {
            reads(chosen.wire(), "error").increment();
            log.warn(
                    "event=charts_series_read_failed period={} exceptionClass={}",
                    chosen.wire(),
                    failure.getClass().getSimpleName());
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "The series cannot be read now.");
        }
        reads(chosen.wire(), "ok").increment();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(PaperPnlHistoryDto.of(series));
    }

    /** BR2.2: exactly one value, exactly {@code 1D}, {@code 7D} or {@code 30D}; the value is never echoed. */
    private Period period(List<String> values) {
        Optional<Period> parsed =
                values == null || values.size() != 1 ? Optional.empty() : Period.parse(values.getFirst());
        if (parsed.isEmpty()) {
            reads("none", "invalid").increment();
            throw ApiException.validation("period", "Must be exactly one of 1D, 7D or 30D.");
        }
        return parsed.get();
    }

    private Counter reads(String period, String outcome) {
        return meters.counter(READS, "period", period, "outcome", outcome);
    }
}
