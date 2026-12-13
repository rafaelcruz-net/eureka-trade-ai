package com.memetrade.scanner.web;

import com.memetrade.identity.api.AuthContext;
import com.memetrade.marketdata.api.PriceHistoryQuery;
import com.memetrade.marketdata.api.PriceHistoryUnavailableException;
import com.memetrade.marketdata.api.PriceSeriesView;
import com.memetrade.marketdata.api.PriceWindow;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.scanner.web.ScannerMetrics.PriceResult;
import com.memetrade.scanner.web.TokenPriceHistoryDtos.TokenPriceHistoryDto;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.shared.web.ProblemWriter;
import io.micrometer.core.instrument.MeterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261211-canvas-charts U3, C4, {@code GET /api/v1/tokens/{chain}/{mint}/price-history?window=} (F3; BR4.1 to BR4.5;
 * NFR4.1 to NFR4.4, NFR1.11, NFR8.6, NFR8.9): the price series of one token for the detail of the scanner, global market
 * data. The session, the role rule, the new acceptance of the terms and the per-person limit of the group
 * {@code scanner} (shared with the list and the trend) run before, as filters. Here, before any database access and in
 * this order:
 *
 * <ol>
 *   <li>{@code window} present once and exactly {@code 1h}, {@code 4h} or {@code 1D} ({@code 1d} and {@code 5m} are
 *       refused);
 *   <li>{@code chain} and {@code mint} by the one rule of a token of the charts ({@link TokenInput}).
 * </ol>
 *
 * Otherwise {@code 400 VALIDATION_FAILED} naming the field, never echoing the value received. Then
 * {@link PriceHistoryQuery#series} at the single instant of the read, without the {@code Principal}: empty is
 * {@code 404 TOKEN_NOT_FOUND}; the deadline of the query or a database failure is {@code 503 SERVICE_UNAVAILABLE}, never
 * a series of UNKNOWN points and without a retry here.
 */
@RestController
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class TokenPriceHistoryController {

    private static final Logger log = LoggerFactory.getLogger(TokenPriceHistoryController.class);

    private final PriceHistoryQuery history;
    private final AuthContext auth;
    private final Clock clock;
    private final MeterRegistry meters;

    public TokenPriceHistoryController(PriceHistoryQuery history, AuthContext auth, Clock clock, MeterRegistry meters) {
        this.history = history;
        this.auth = auth;
        this.clock = clock;
        this.meters = meters;
    }

    @Operation(
            operationId = "getTokenPriceHistory",
            summary = "Série de preço do token por janela (FR3.4)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "1h: 12 baldes de 5 min; 4h: 48 baldes de 5 min; 1D: 24 horas. Token conhecido"
                                + " fora da lista: 200 com lacunas"),
                @ApiResponse(
                        responseCode = "400",
                        description = "VALIDATION_FAILED: janela fora de 1h, 4h e 1D, ou chain ou mint mal formado",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "403",
                        description = "TERMS_REACCEPTANCE_REQUIRED",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "404",
                        description = "TOKEN_NOT_FOUND: nenhuma coleta trouxe este token",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "429",
                        description = "RATE_LIMITED: o mesmo limite de leitura do scanner",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "SERVICE_UNAVAILABLE",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/tokens/{chain}/{mint}/price-history")
    public TokenPriceHistoryDto priceHistory(
            @PathVariable String chain,
            @PathVariable String mint,
            @Parameter(
                            required = true,
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"1h", "4h", "1D"}))
                    @RequestParam(required = false)
                    String window,
            @Parameter(hidden = true) @RequestParam MultiValueMap<String, String> parameters) {
        auth.current();
        PriceWindow chosen = window(parameters.get("window"));
        TokenId token = token(chain, mint, chosen);
        Instant now = clock.instant();
        Optional<PriceSeriesView> series;
        try {
            series = history.series(token, chosen, now);
        } catch (PriceHistoryUnavailableException failure) {
            ScannerMetrics.priceRead(meters, PriceResult.ERROR, chosen.wire());
            log.warn(
                    "event=charts_price_read_failed reason={} exceptionClass={} correlationId={}",
                    failure.reason().name().toLowerCase(Locale.ROOT),
                    failure.getCause() == null
                            ? failure.getClass().getSimpleName()
                            : failure.getCause().getClass().getSimpleName(),
                    CorrelationId.current());
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "The price series cannot be read now.");
        }
        if (series.isEmpty()) {
            ScannerMetrics.priceRead(meters, PriceResult.NOT_FOUND, chosen.wire());
            throw new ApiException(ErrorCode.TOKEN_NOT_FOUND, "No collection brought this token.");
        }
        ScannerMetrics.priceRead(meters, PriceResult.OK, chosen.wire());
        return TokenPriceHistoryDto.of(series.get());
    }

    /** BR4.1: exactly one value, exactly {@code 1h}, {@code 4h} or {@code 1D}; the value is never echoed. */
    private PriceWindow window(List<String> values) {
        Optional<PriceWindow> parsed =
                values == null || values.size() != 1 ? Optional.empty() : PriceWindow.parse(values.getFirst());
        if (parsed.isEmpty()) {
            ScannerMetrics.priceRead(meters, PriceResult.INVALID, ScannerMetrics.NO_WINDOW);
            throw ApiException.validation("window", "Must be exactly one of 1h, 4h or 1D.");
        }
        return parsed.get();
    }

    /** BR4.1, NFR4.4: the one rule of a token of the charts; the value is never echoed. */
    private TokenId token(String chain, String mint, PriceWindow window) {
        if (!TokenInput.knownChain(chain)) {
            ScannerMetrics.priceRead(meters, PriceResult.INVALID, window.wire());
            throw ApiException.validation("chain", "Must be a known chain.");
        }
        if (!TokenInput.validMint(mint)) {
            ScannerMetrics.priceRead(meters, PriceResult.INVALID, window.wire());
            throw ApiException.validation("mint", "Must be a Base58 mint of 32 to 44 characters.");
        }
        return new TokenId(chain, mint);
    }
}
