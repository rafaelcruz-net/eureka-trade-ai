package com.memetrade.scanner.web;

import com.memetrade.identity.api.AuthContext;
import com.memetrade.marketdata.api.PriceHistoryQuery;
import com.memetrade.marketdata.api.PriceHistoryUnavailableException;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.scanner.web.ScannerMetrics.TrendResult;
import com.memetrade.scanner.web.ScannerTrendsDtos.ScannerTrendsDto;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261211-canvas-charts U2, C3, {@code GET /api/v1/scanner/trends?tokens=} (F2; BR3.1 to BR3.4; NFR4.1 to NFR4.4,
 * NFR1.12, NFR8.1, NFR8.5): the trend of the last 24 hours of the tokens of the visible page, global market data. The
 * session, the role rule, the new acceptance of the terms and the per-person limit of the group {@code scanner} (shared
 * with the list) run before, as filters. Here, before any database access:
 *
 * <ol>
 *   <li>the whole text of {@code tokens} has at most 8 000 characters, checked BEFORE it is split;
 *   <li>each comma-separated item is {@code chain:mint}, with a known chain (today only {@code solana}) and a Base58
 *       mint of 32 to 44 characters, the pattern of the {@code AssessmentController};
 *   <li>repeated items count once, in the order of the first occurrence; 1 to 100 distinct items.
 * </ol>
 *
 * Otherwise {@code 400 VALIDATION_FAILED}, never echoing the value received. An unknown token is no error: it has an
 * empty {@code points} and {@code INSUFFICIENT}. The deadline of the query or a database failure answers
 * {@code 503 SERVICE_UNAVAILABLE}, without a retry here. {@code asOf} is the single instant of the read.
 */
@RestController
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class ScannerTrendsController {

    private static final Logger log = LoggerFactory.getLogger(ScannerTrendsController.class);

    /** The {@code maxLength} of {@code tokens} in C3. */
    static final int MAX_TEXT_LENGTH = 8_000;

    /** The chains of {@code ScannerRow.chain}; today only {@code solana}. */
    static final Set<String> KNOWN_CHAINS = Set.of("solana");

    private static final Pattern MINT = Pattern.compile("[1-9A-HJ-NP-Za-km-z]{32,44}");

    private final PriceHistoryQuery history;
    private final AuthContext auth;
    private final Clock clock;
    private final MeterRegistry meters;

    public ScannerTrendsController(PriceHistoryQuery history, AuthContext auth, Clock clock, MeterRegistry meters) {
        this.history = history;
        this.auth = auth;
        this.clock = clock;
        this.meters = meters;
    }

    @Operation(
            operationId = "getScannerTrends",
            summary = "Tendência das últimas 24 h dos tokens pedidos (FR2.4 a FR2.6)",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Uma entrada por token distinto pedido, na ordem da primeira ocorrência"),
                @ApiResponse(
                        responseCode = "400",
                        description =
                                "VALIDATION_FAILED: lista vazia, acima de 100 itens distintos ou item mal formado",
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
    @GetMapping("/api/v1/scanner/trends")
    public ScannerTrendsDto trends(
            @Parameter(
                            required = true,
                            description = "Lista separada por vírgula de chain:mint, de 1 a 100 itens. chain é o"
                                    + " identificador da rede como em ScannerRow.chain (hoje só solana); mint é o"
                                    + " endereço Base58 como em ScannerRow.mint. Itens repetidos são aceitos e"
                                    + " respondidos uma vez só",
                            schema = @Schema(type = "string", maxLength = MAX_TEXT_LENGTH))
                    @RequestParam(required = false)
                    String tokens,
            @Parameter(hidden = true) @RequestParam MultiValueMap<String, String> parameters) {
        auth.current();
        Optional<List<TokenId>> parsed = parse(parameters.get("tokens"));
        if (parsed.isEmpty()) {
            ScannerMetrics.trendRead(meters, TrendResult.INVALID);
            throw ApiException.validation("tokens", "Must be 1 to 100 distinct chain:mint items.");
        }
        Instant now = clock.instant();
        List<TokenTrendView> trends;
        try {
            trends = history.trends(parsed.get(), now);
        } catch (PriceHistoryUnavailableException failure) {
            ScannerMetrics.trendRead(meters, TrendResult.ERROR);
            log.warn(
                    "event=scanner_trend_read_failed reason={} exceptionClass={} correlationId={}",
                    failure.reason().name().toLowerCase(java.util.Locale.ROOT),
                    failure.getCause() == null
                            ? failure.getClass().getSimpleName()
                            : failure.getCause().getClass().getSimpleName(),
                    CorrelationId.current());
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "The trend cannot be read now.");
        }
        ScannerMetrics.trendRead(meters, TrendResult.OK);
        trends.forEach(trend -> ScannerMetrics.direction(meters, trend.direction()));
        return ScannerTrendsDto.of(now, trends);
    }

    /**
     * BR3.1: exactly one value of at most 8 000 characters (checked before it is split), comma-separated
     * {@code chain:mint} items, repeated ones counted once in the order of the first occurrence, 1 to 100 distinct.
     */
    static Optional<List<TokenId>> parse(List<String> values) {
        if (values == null || values.size() != 1) {
            return Optional.empty();
        }
        String text = values.getFirst();
        if (text == null || text.isEmpty() || text.length() > MAX_TEXT_LENGTH) {
            return Optional.empty();
        }
        LinkedHashSet<TokenId> distinct = new LinkedHashSet<>();
        for (String item : text.split(",", -1)) {
            int colon = item.indexOf(':');
            if (colon <= 0 || colon != item.lastIndexOf(':')) {
                return Optional.empty();
            }
            String chain = item.substring(0, colon);
            String mint = item.substring(colon + 1);
            if (!KNOWN_CHAINS.contains(chain) || !MINT.matcher(mint).matches()) {
                return Optional.empty();
            }
            distinct.add(new TokenId(chain, mint));
            if (distinct.size() > PriceHistoryQuery.MAX_TREND_TOKENS) {
                return Optional.empty();
            }
        }
        return distinct.isEmpty() ? Optional.empty() : Optional.of(List.copyOf(distinct));
    }
}
