package com.memetrade.identity.web;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.shared.web.StrictText;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/**
 * What the person typed, in the check and in the creation (261229-cadastro-usuario C1). Any other field and any value
 * that is not a text is {@code 400}; what each field accepts is decided by the domain.
 */
@Schema(name = "RegistrationInput", additionalProperties = AdditionalPropertiesValue.FALSE)
public record RegistrationBody(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 120) @JsonDeserialize(using = StrictText.class)
        String fullName,

        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 254) @JsonDeserialize(using = StrictText.class)
        String email,

        @Schema(requiredMode = RequiredMode.REQUIRED, pattern = "^[A-Z]{2}$", description = "ISO 3166-1 alfa-2")
        @JsonDeserialize(using = StrictText.class)
        String country,

        @Schema(requiredMode = RequiredMode.REQUIRED, format = "date") @JsonDeserialize(using = StrictText.class)
        String birthDate,

        @Schema(
                maxLength = 14,
                description = "Com ou sem pontuação. Obrigatório com country BR; recusado com outro país")
        @JsonDeserialize(using = StrictText.class)
        String cpf) {

    RegistrationInput toInput() {
        return new RegistrationInput(fullName, email, country, birthDate, cpf);
    }

    /** Never a value of the person (BR3.4). */
    @Override
    public String toString() {
        return "RegistrationBody[hidden]";
    }
}
