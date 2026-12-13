package com.memetrade.scanner.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.marketdata.api.PriceSeriesPoint;
import com.memetrade.marketdata.api.PriceSeriesValue;
import com.memetrade.marketdata.api.PriceSeriesView;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;
import java.util.List;

/**
 * 261211-canvas-charts U3, C4 (BR3.1 to BR3.7): the JSON shape of the price series of the token detail. Prices travel as
 * decimal text, never JSON numbers; an absent bucket is {@code PriceSeriesUnknown} with its reason, never a zero nor a
 * {@code null}. No account field: the series is market data shared by everybody (GLOBAL).
 */
public final class TokenPriceHistoryDtos {

    private TokenPriceHistoryDtos() {}

    @Schema(
            name = "PriceSeriesValue",
            oneOf = {PriceSeriesKnownDto.class, PriceSeriesUnknownDto.class},
            discriminatorProperty = "status",
            discriminatorMapping = {
                @DiscriminatorMapping(value = "KNOWN", schema = PriceSeriesKnownDto.class),
                @DiscriminatorMapping(value = "UNKNOWN", schema = PriceSeriesUnknownDto.class)
            })
    public interface PriceSeriesValueDto {
        static PriceSeriesValueDto of(PriceSeriesValue value) {
            return switch (value) {
                case PriceSeriesValue.Known known ->
                    new PriceSeriesKnownDto("KNOWN", known.price().toPlainString());
                case PriceSeriesValue.Unknown unknown ->
                    new PriceSeriesUnknownDto("UNKNOWN", unknown.reason().name());
            };
        }
    }

    @Schema(name = "PriceSeriesKnown")
    public record PriceSeriesKnownDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "KNOWN")
            String status,

            @Schema(requiredMode = RequiredMode.REQUIRED, pattern = ScannerDtos.DECIMAL)
            String price)
            implements PriceSeriesValueDto {}

    @Schema(name = "PriceSeriesUnknown")
    public record PriceSeriesUnknownDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "UNKNOWN")
            String status,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"NO_SAMPLE", "NOT_RECORDED", "BEFORE_HISTORY"},
                    description =
                            "NO_SAMPLE: balde ou hora sem amostra válida; NOT_RECORDED: hora sem ponto a partir do"
                                    + " primeiro ponto do token (só no 1D); BEFORE_HISTORY: antes do início do histórico do"
                                    + " token")
            String reason)
            implements PriceSeriesValueDto {}

    @Schema(name = "PriceSeriesPoint")
    public record PriceSeriesPointDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, type = "string", format = "date-time")
            Instant at,

            @Schema(requiredMode = RequiredMode.REQUIRED) PriceSeriesValueDto value) {

        static PriceSeriesPointDto of(PriceSeriesPoint point) {
            return new PriceSeriesPointDto(point.at(), PriceSeriesValueDto.of(point.value()));
        }
    }

    @Schema(name = "TokenPriceHistory", description = "Sem campo de conta: dado de mercado comum a todos (GLOBAL).")
    public record TokenPriceHistoryDto(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"1h", "4h", "1D"})
            String window,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"PT5M", "PT1H"},
                    description = "PT5M no 1h e no 4h; PT1H no 1D")
            String bucket,

            @JsonInclude(JsonInclude.Include.NON_NULL)
            @Schema(type = "string", format = "date-time", description = "Ausente quando não há ponto KNOWN na janela")
            Instant firstPointAt,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"UP", "DOWN", "FLAT", "INSUFFICIENT"})
            String direction,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    description = "12 (1h) ou 48 (4h) baldes de 5 min, ou 24 horas (1D), em ordem crescente, início do"
                            + " balde em UTC")
            List<PriceSeriesPointDto> points) {

        static TokenPriceHistoryDto of(PriceSeriesView view) {
            return new TokenPriceHistoryDto(
                    view.window().wire(),
                    view.bucket().toString(),
                    view.firstPointAt().orElse(null),
                    view.direction().name(),
                    view.points().stream().map(PriceSeriesPointDto::of).toList());
        }
    }
}
