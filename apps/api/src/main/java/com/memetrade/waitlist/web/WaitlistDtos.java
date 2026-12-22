package com.memetrade.waitlist.web;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/** Bodies of the request for an invite (C1). */
public final class WaitlistDtos {

    private WaitlistDtos() {}

    @Schema(name = "InviteRequestBody", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    public record InviteRequestBody(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    maxLength = 254,
                    description = "Um @, texto antes e depois, domínio com ponto, sem espaço nem caractere de controle;"
                            + " normalizado por trim e minúsculas")
            String email) {

        @Override
        public String toString() {
            // The e-mail never reaches a log (SD-5).
            return "InviteRequestBody[hidden]";
        }
    }

    /** The same receipt for a new request and for an e-mail that was already in the list (BR1.5). */
    @Schema(name = "InviteRequestReceipt", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    public record InviteRequestReceipt(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"RECEIVED"})
            String status) {

        static final InviteRequestReceipt RECEIVED = new InviteRequestReceipt("RECEIVED");
    }
}
