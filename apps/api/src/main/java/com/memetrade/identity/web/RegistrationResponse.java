package com.memetrade.identity.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.identity.api.RegistrationView;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.LocalDate;

/** The own registration of the person (261229-cadastro-usuario U6, C3): there is no field for the whole CPF. */
@Schema(name = "Registration", additionalProperties = AdditionalPropertiesValue.FALSE)
@JsonInclude(JsonInclude.Include.ALWAYS)
public record RegistrationResponse(
        @Schema(requiredMode = RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = RequiredMode.REQUIRED) String email,

        @Schema(requiredMode = RequiredMode.REQUIRED, description = "ISO 3166-1 alfa-2")
        String country,

        @Schema(requiredMode = RequiredMode.REQUIRED, format = "date")
        LocalDate birthDate,

        @Schema(
                requiredMode = RequiredMode.REQUIRED,
                types = {"string", "null"},
                description = "Só os seis dígitos do meio; null sem CPF")
        String cpfMasked,

        @Schema(requiredMode = RequiredMode.REQUIRED, format = "int64", description = "Volta na mudança")
        int version) {

    static RegistrationResponse of(RegistrationView view) {
        return new RegistrationResponse(
                view.fullName(),
                view.email(),
                view.country(),
                view.birthDate(),
                view.cpfMasked().orElse(null),
                view.version());
    }

    /** Never a value of the person. */
    @Override
    public String toString() {
        return "RegistrationResponse[hidden]";
    }
}
