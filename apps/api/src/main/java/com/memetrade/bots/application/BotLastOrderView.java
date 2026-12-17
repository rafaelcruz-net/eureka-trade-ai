package com.memetrade.bots.application;

import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;
import java.util.Objects;

/**
 * 261216-web-canvas-fidelity U2, C1 (BR2.1, BR2.2, BR2.4, BR2.9): the last order of a bot in its own mode, as the list
 * of bots shows it. PAPER: the last execution; REAL: the last confirmed order. {@code NONE} when the bot never operated,
 * {@code AT} with the instant in UTC, {@code UNKNOWN} when the read of its mode failed (never a guess).
 */
@Schema(
        name = "BotLastOrder",
        description = "Última ordem do bot no próprio modo (PAPER - última execução; REAL - última ordem confirmada)",
        oneOf = {BotLastOrderView.None.class, BotLastOrderView.At.class, BotLastOrderView.Unknown.class},
        discriminatorProperty = "kind",
        discriminatorMapping = {
            @DiscriminatorMapping(value = "NONE", schema = BotLastOrderView.None.class),
            @DiscriminatorMapping(value = "AT", schema = BotLastOrderView.At.class),
            @DiscriminatorMapping(value = "UNKNOWN", schema = BotLastOrderView.Unknown.class)
        })
public sealed interface BotLastOrderView {

    BotLastOrderView NONE = new None("NONE");

    BotLastOrderView UNKNOWN = new Unknown("UNKNOWN");

    static BotLastOrderView at(Instant at) {
        return new At("AT", Objects.requireNonNull(at));
    }

    @Schema(name = "BotLastOrderNone", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    record None(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "NONE")
            String kind) implements BotLastOrderView {}

    @Schema(name = "BotLastOrderAt", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    record At(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "AT")
            String kind,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    type = "string",
                    format = "date-time",
                    description = "Instante em UTC")
            Instant at)
            implements BotLastOrderView {}

    @Schema(name = "BotLastOrderUnknown", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    record Unknown(
            @Schema(requiredMode = RequiredMode.REQUIRED, allowableValues = "UNKNOWN")
            String kind) implements BotLastOrderView {}
}
