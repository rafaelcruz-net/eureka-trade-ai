package com.memetrade.identity.web;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.shared.web.StrictInteger;
import com.memetrade.shared.web.StrictText;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/**
 * What the person sends to change the own registration (261229-cadastro-usuario U6, C3). The birth date is not part of it
 * (BR1.2), so a body with one is {@code 400} like any other field; what each field accepts is decided by the domain.
 */
@Schema(name = "RegistrationChange", additionalProperties = AdditionalPropertiesValue.FALSE)
public record RegistrationChangeBody(
        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 120) @JsonDeserialize(using = StrictText.class)
        String fullName,

        @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 254) @JsonDeserialize(using = StrictText.class)
        String email,

        @Schema(requiredMode = RequiredMode.REQUIRED, pattern = "^[A-Z]{2}$", description = "ISO 3166-1 alfa-2")
        @JsonDeserialize(using = StrictText.class)
        String country,

        @Schema(maxLength = 14, description = "Obrigatório ao mudar para BR sem CPF gravado; recusado se já há um")
        @JsonDeserialize(using = StrictText.class)
        String cpf,

        @Schema(requiredMode = RequiredMode.REQUIRED, format = "int64", description = "A versão lida")
        @JsonDeserialize(using = StrictInteger.class)
        Integer version) {

    RegistrationInput toInput() {
        return new RegistrationInput(fullName, email, country, null, cpf);
    }

    /** Never a value of the person. */
    @Override
    public String toString() {
        return "RegistrationChangeBody[hidden]";
    }
}
