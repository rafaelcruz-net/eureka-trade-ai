package com.memetrade.scanner.web;

import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.marketdata.api.TrendPoint;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;
import java.util.List;

/**
 * 261211-canvas-charts U2, C3 (BR2.1, BR3.2): the JSON shape of the trend of the tokens of a page. Prices travel as
 * decimal text, never JSON numbers; a token without a point has an empty {@code points} and {@code INSUFFICIENT}. No
 * account field: the trend is market data shared by everybody (GLOBAL).
 */
public final class ScannerTrendsDtos {

    private ScannerTrendsDtos() {}

    @Schema(name = "PricePoint")
    public record PricePointDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date-time")
            Instant at,

            @Schema(requiredMode = RequiredMode.REQUIRED, pattern = ScannerDtos.DECIMAL)
            String price) {

        static PricePointDto of(TrendPoint point) {
            return new PricePointDto(point.at(), point.price().toPlainString());
        }
    }

    @Schema(
            name = "TokenTrend",
            description = "Um token desconhecido vem com points vazio e direction INSUFFICIENT, nunca com erro")
    public record TokenTrendDto(
            @Schema(requiredMode = RequiredMode.REQUIRED) String chain,
            @Schema(requiredMode = RequiredMode.REQUIRED) String mint,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"UP", "DOWN", "FLAT", "INSUFFICIENT"})
            String direction,

            @ArraySchema(
                    maxItems = TokenTrendView.MAX_POINTS,
                    arraySchema =
                            @Schema(
                                    requiredMode = RequiredMode.REQUIRED,
                                    description = "Só as horas com amostra (23 fechadas mais a corrente); uma hora sem"
                                            + " amostra não aparece"))
            List<PricePointDto> points) {

        static TokenTrendDto of(TokenTrendView view) {
            return new TokenTrendDto(
                    view.token().chain(),
                    view.token().mint(),
                    view.direction().name(),
                    view.points().stream().map(PricePointDto::of).toList());
        }
    }

    @Schema(name = "ScannerTrends")
    public record ScannerTrendsDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date-time")
            Instant asOf,

            @ArraySchema(
                    maxItems = com.memetrade.marketdata.api.PriceHistoryQuery.MAX_TREND_TOKENS,
                    arraySchema = @Schema(requiredMode = RequiredMode.REQUIRED))
            List<TokenTrendDto> items) {

        static ScannerTrendsDto of(Instant asOf, List<TokenTrendView> trends) {
            return new ScannerTrendsDto(
                    asOf, trends.stream().map(TokenTrendDto::of).toList());
        }
    }
}
