package com.memetrade.administration.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.RegistrationCorrections.Correction;
import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.api.UserDirectory.RegisteredPerson;
import com.memetrade.identity.api.UserDirectory.UserPage;
import com.memetrade.identity.api.UserDirectory.UserRow;
import com.memetrade.shared.web.StrictInteger;
import com.memetrade.shared.web.StrictText;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The bodies of the routes of the people with an account (261229-cadastro-usuario U6, C6). None has a field for the whole
 * CPF in an answer, and the standard text of each one hides the person, the term and the reason.
 */
public final class AdminUserDtos {

    private static final String HIDDEN = "[hidden]";

    private AdminUserDtos() {}

    /** What may be asked; any other field, type or value is {@code 400}. */
    @Schema(name = "UserSearch", additionalProperties = AdditionalPropertiesValue.FALSE)
    public record UserSearchBody(
            @Schema(
                    allowableValues = {"ACTIVE", "REGISTRATION_PENDING", "REGISTRATION_REFUSED", "BLOCKED"},
                    description = "Só as contas nesta situação; ausente traz todas")
            @JsonDeserialize(using = StrictText.class)
            String state,

            @Schema(
                    minLength = 2,
                    maxLength = 254,
                    description = "Parte do nome ou do e-mail, ou o endereço completo da carteira; nunca fica guardado")
            @JsonDeserialize(using = StrictText.class)
            String term,

            @Schema(description = "nextCursor da página anterior") @JsonDeserialize(using = StrictText.class)
            String cursor,

            @Schema(minimum = "1", maximum = "100", defaultValue = "50") @JsonDeserialize(using = StrictInteger.class)
            Integer limit) {

        @Override
        public String toString() {
            return "UserSearchBody" + HIDDEN;
        }
    }

    @Schema(name = "UserPage", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record UserPageResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) List<UserRowResponse> items,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "null na última página")
            String nextCursor) {

        static UserPageResponse of(UserPage page, Optional<String> nextCursor) {
            return new UserPageResponse(
                    page.items().stream().map(UserRowResponse::of).toList(), nextCursor.orElse(null));
        }
    }

    @Schema(name = "UserRow", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record UserRowResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED, format = "uuid")
            UUID userId,

            @Schema(requiredMode = RequiredMode.REQUIRED) String walletAddress,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date-time")
            Instant createdAt,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"ACTIVE", "REGISTRATION_PENDING", "REGISTRATION_REFUSED", "BLOCKED"})
            String state,

            @Schema(
                    implementation = RegisteredPersonResponse.class,
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"object", "null"},
                    description = "null sem cadastro ou com o cadastro desligado")
            RegisteredPersonResponse registration) {

        static UserRowResponse of(UserRow row) {
            return new UserRowResponse(
                    row.userId(),
                    row.walletAddress(),
                    row.createdAt(),
                    row.state().name(),
                    row.registration().map(RegisteredPersonResponse::of).orElse(null));
        }

        @Override
        public String toString() {
            return "UserRowResponse[userId=" + userId + "]";
        }
    }

    @Schema(name = "RegisteredPerson", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record RegisteredPersonResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) String fullName,
            @Schema(requiredMode = RequiredMode.REQUIRED) String email,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "ISO 3166-1 alfa-2")
            String country,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "De hoje, em São Paulo")
            int age,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "Só os seis dígitos do meio; null sem CPF")
            String cpfMasked) {

        static RegisteredPersonResponse of(RegisteredPerson person) {
            return new RegisteredPersonResponse(
                    person.fullName(),
                    person.email(),
                    person.country(),
                    person.age(),
                    person.cpfMasked().orElse(null));
        }

        @Override
        public String toString() {
            return "RegisteredPersonResponse" + HIDDEN;
        }
    }

    /** The registration opened to be corrected: the same fields the person reads. */
    @Schema(name = "Registration", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record UserRegistrationResponse(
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

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "int64", description = "Volta na correção")
            int version) {

        static UserRegistrationResponse of(RegistrationView view) {
            return new UserRegistrationResponse(
                    view.fullName(),
                    view.email(),
                    view.country(),
                    view.birthDate(),
                    view.cpfMasked().orElse(null),
                    view.version());
        }

        @Override
        public String toString() {
            return "UserRegistrationResponse" + HIDDEN;
        }
    }

    @Schema(name = "RegistrationCorrection", additionalProperties = AdditionalPropertiesValue.FALSE)
    public record RegistrationCorrectionBody(
            @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 120) @JsonDeserialize(using = StrictText.class)
            String fullName,

            @Schema(requiredMode = RequiredMode.REQUIRED, maxLength = 254) @JsonDeserialize(using = StrictText.class)
            String email,

            @Schema(requiredMode = RequiredMode.REQUIRED, pattern = "^[A-Z]{2}$", description = "ISO 3166-1 alfa-2")
            @JsonDeserialize(using = StrictText.class)
            String country,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date") @JsonDeserialize(using = StrictText.class)
            String birthDate,

            @Schema(maxLength = 14, description = "Ausente: mantém o que está gravado")
            @JsonDeserialize(using = StrictText.class)
            String cpf,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "int64", description = "A versão lida")
            @JsonDeserialize(using = StrictInteger.class)
            Integer version,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    minLength = 1,
                    maxLength = 500,
                    description = "Fica guardado até a exclusão da conta; não pode ter um CPF")
            @JsonDeserialize(using = StrictText.class)
            String reason) {

        Correction toCorrection() {
            return new Correction(fullName, email, country, birthDate, cpf, version);
        }

        @Override
        public String toString() {
            return "RegistrationCorrectionBody" + HIDDEN;
        }
    }

    /** Why an account is blocked or unblocked (261229-cadastro-usuario U7, C6); no answer ever has it. */
    @Schema(name = "AccountBlockReason", additionalProperties = AdditionalPropertiesValue.FALSE)
    public record AccountBlockReasonBody(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    minLength = 1,
                    maxLength = 500,
                    description = "Nunca é mostrado a ninguém; não pode ter um CPF")
            @JsonDeserialize(using = StrictText.class)
            String reason) {

        @Override
        public String toString() {
            return "AccountBlockReasonBody" + HIDDEN;
        }
    }

    /** The states a search may ask for. */
    static Optional<State> searchable(String name) {
        return Stream.of(State.values())
                .filter(state -> state.name().equals(name))
                .findFirst();
    }
}
