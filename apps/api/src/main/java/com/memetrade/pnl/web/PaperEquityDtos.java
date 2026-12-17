package com.memetrade.pnl.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.pnl.domain.PaperEquity;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;

/**
 * 261216-web-canvas-fidelity U2 (US2.1; BR2.5, BR2.6; NFR8.9, NFR8.11): the PAPER equity of the person of the token on
 * the wire. The amount is the exact decimal as text (US$, six places); an equity that cannot be trusted is
 * {@code PaperEquityUnknown} with its reason, never a zero. No account parameter and no value of another mode.
 */
public final class PaperEquityDtos {

    private PaperEquityDtos() {}

    @Schema(
            name = "PaperEquity",
            oneOf = {PaperEquityAtDto.class, PaperEquityUnknownDto.class},
            discriminatorProperty = "kind",
            discriminatorMapping = {
                @DiscriminatorMapping(value = "AT", schema = PaperEquityAtDto.class),
                @DiscriminatorMapping(value = "UNKNOWN", schema = PaperEquityUnknownDto.class)
            })
    public interface PaperEquityDto {
        static PaperEquityDto of(PaperEquity equity) {
            return switch (equity) {
                case PaperEquity.At at ->
                    new PaperEquityAtDto(
                            "AT", "USD", at.amount().toPlainString(), at.asOf().orElse(null));
                case PaperEquity.Unknown unknown ->
                    new PaperEquityUnknownDto("UNKNOWN", "USD", unknown.reason().name());
            };
        }
    }

    @Schema(name = "PaperEquityAt", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    public record PaperEquityAtDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "AT")
            String kind,

            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "USD")
            String currency,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    type = "string",
                    pattern = "^-?[0-9]+\\.[0-9]{6}$",
                    description = "Soma exata do último patrimônio marcado das contas simuladas abertas ou em"
                            + " fechamento, em US$ com seis casas; 0.000000 sem conta aberta")
            String amount,

            @JsonInclude(JsonInclude.Include.NON_NULL)
            @Schema(
                    type = "string",
                    format = "date-time",
                    description = "A marcação mais antiga da soma, em UTC. Ausente, nunca null, sem conta aberta.")
            Instant asOf)
            implements PaperEquityDto {}

    @Schema(name = "PaperEquityUnknown", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    public record PaperEquityUnknownDto(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "UNKNOWN")
            String kind,

            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "USD")
            String currency,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"NOT_MARKED", "PRICE_UNKNOWN", "STALE", "READ_FAILED"},
                    description = "NOT_MARKED: conta aberta ainda sem marcação; PRICE_UNKNOWN: marcação sem preço"
                            + " confiável; STALE: marcação com mais de 5 minutos; READ_FAILED: a leitura falhou")
            String reason)
            implements PaperEquityDto {}
}
