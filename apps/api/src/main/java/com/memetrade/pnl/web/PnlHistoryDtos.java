package com.memetrade.pnl.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.pnl.domain.PnlSeries;
import com.memetrade.pnl.domain.SeriesPoint;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.pnl.web.PnlDtos.KnownPnlDto;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;
import java.util.List;

/**
 * 261211-canvas-charts U1, C1 (BR2.5, BR2.7, BR2.8): the shape of the series of the P&L PAPER. Amounts are the exact
 * decimals of the snapshots as {@code DecimalString}, through the {@code PnlKnown} schema of today; an unknown point is
 * {@code PnlSeriesUnknown} with its reason, never a zero. No account parameter: the account is the one of the token.
 */
public final class PnlHistoryDtos {

    private PnlHistoryDtos() {}

    @Schema(
            name = "PnlSeriesValue",
            oneOf = {KnownPnlDto.class, PnlSeriesUnknownDto.class},
            discriminatorProperty = "status",
            discriminatorMapping = {
                @DiscriminatorMapping(value = "KNOWN", schema = KnownPnlDto.class),
                @DiscriminatorMapping(value = "UNKNOWN", schema = PnlSeriesUnknownDto.class)
            })
    public interface PnlSeriesValueDto {
        static PnlSeriesValueDto of(SeriesValue value) {
            return switch (value) {
                case SeriesValue.Known known ->
                    new KnownPnlDto("KNOWN", known.amount().toPlainString());
                case SeriesValue.Unknown unknown ->
                    new PnlSeriesUnknownDto("UNKNOWN", unknown.reason().name());
            };
        }
    }

    @Schema(name = "PnlSeriesUnknown")
    public record PnlSeriesUnknownDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "UNKNOWN")
            String status,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"PRICE_UNKNOWN", "NOT_RECORDED", "BEFORE_HISTORY"},
                    description = "PRICE_UNKNOWN: retrato gravado como UNKNOWN; NOT_RECORDED: hora sem retrato (FR1.8);"
                            + " BEFORE_HISTORY: antes do primeiro retrato (FR1.10)")
            String reason)
            implements PnlSeriesValueDto {}

    @Schema(name = "PnlSeriesPoint")
    public record PnlSeriesPointDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, type = "string", format = "date-time")
            Instant at,

            @Schema(requiredMode = RequiredMode.REQUIRED) PnlSeriesValueDto value) {

        static PnlSeriesPointDto of(SeriesPoint point) {
            return new PnlSeriesPointDto(point.at(), PnlSeriesValueDto.of(point.value()));
        }
    }

    @Schema(
            name = "PaperPnlHistory",
            description = "Sem parâmetro de conta; a conta vem do token de acesso (NFR4). Moeda sempre USD.")
    public record PaperPnlHistoryDto(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"1D", "7D", "30D"})
            String period,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"PT1H", "PT4H"},
                    description = "PT1H no 1D e no 7D; PT4H no 30D")
            String bucket,

            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "USD")
            String currency,

            @JsonInclude(JsonInclude.Include.NON_NULL)
            @Schema(
                    type = "string",
                    format = "date-time",
                    description = "Primeiro retrato da conta (histórico desde). Ausente, nunca null, quando ainda não"
                            + " há retrato.")
            Instant firstSnapshotAt,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    description = "false quando a conta nunca teve bot PAPER (AC1.3.4)")
            boolean hasPaperBot,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    description = "24 (1D), 168 (7D) ou 180 (30D) pontos, em ordem crescente, início do balde em UTC")
            List<PnlSeriesPointDto> points) {

        static PaperPnlHistoryDto of(PnlSeries series) {
            return new PaperPnlHistoryDto(
                    series.period().wire(),
                    series.bucket().name(),
                    "USD",
                    series.firstSnapshotAt().orElse(null),
                    series.hasPaperBot(),
                    series.points().stream().map(PnlSeriesPointDto::of).toList());
        }
    }
}
