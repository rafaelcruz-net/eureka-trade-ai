package com.memetrade.waitlist.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.identity.api.InviteView;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import com.memetrade.waitlist.api.WaitlistPageView;
import com.memetrade.waitlist.api.WaitlistRequestView;
import com.memetrade.waitlist.domain.WaitlistAdministration.Invitation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Administrative bodies of the waitlist (261221-site-comercial U3, C3). {@code Invite} is the schema of the invitation
 * routes of the Identity, declared again because this module uses only the public packages of the others;
 * AdminOpenApiContractTest keeps one schema of each name. The issuance has its own body, {@code
 * IssueInviteFromWaitlistRequest}: it has no e-mail, because it comes from the request (261229-cadastro-usuario U2
 * BR2.1).
 */
public final class AdminWaitlistDtos {

    private AdminWaitlistDtos() {}

    @Schema(name = "WaitlistPage", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record WaitlistPageResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) List<WaitlistRequestResponse> items,

            @Schema(
                    types = {"string", "null"},
                    description = "null quando não há próxima página")
            String nextCursor) {

        static WaitlistPageResponse of(WaitlistPageView page, Duration retention) {
            return new WaitlistPageResponse(
                    page.items().stream()
                            .map(item -> WaitlistRequestResponse.of(item, retention))
                            .toList(),
                    page.nextCursor().orElse(null));
        }
    }

    @Schema(name = "WaitlistRequest", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
    public record WaitlistRequestResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED, format = "uuid")
            UUID requestId,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    description = "Dado pessoal: só nesta resposta; mostrar como texto, nunca interpretar")
            String email,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date-time")
            Instant requestedAt,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    format = "date-time",
                    description = "requestedAt mais o prazo de guarda que a limpeza aplica, 90 dias (UTC)")
            Instant deleteBy) {

        static WaitlistRequestResponse of(WaitlistRequestView request, Duration retention) {
            return new WaitlistRequestResponse(
                    request.requestId(),
                    request.email(),
                    request.requestedAt(),
                    request.requestedAt().plus(retention));
        }

        @Override
        public String toString() {
            // The e-mail never reaches a log (BR4.6).
            return "WaitlistRequestResponse[requestId=" + requestId + "]";
        }
    }

    @Schema(name = "IssueInviteFromWaitlistRequest")
    public record IssueInviteBody(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    format = "uuid",
                    description = "Exceção à regra de tenant: o administrador escolhe um tenant ativo (ADR-002)")
            UUID tenantId,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    format = "date-time",
                    description = "Entre agora + 1 hora e agora + 30 dias, inclusive (UTC)")
            Instant expiresAt) {

        /** Both fields are required; every missing one is reported at once with {@code 400 VALIDATION_FAILED}. */
        void requireComplete() {
            List<FieldViolation> missing = new ArrayList<>();
            if (tenantId == null) {
                missing.add(new FieldViolation("tenantId", "Is required."));
            }
            if (expiresAt == null) {
                missing.add(new FieldViolation("expiresAt", "Is required."));
            }
            if (!missing.isEmpty()) {
                throw new ApiException(
                        ErrorCode.VALIDATION_FAILED, "One or more fields are invalid.", missing, null, Map.of());
            }
        }
    }

    @Schema(name = "Invite")
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record IssuedInviteResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED, format = "uuid")
            UUID inviteId,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "uuid")
            UUID tenantId,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"PENDING", "USED", "EXPIRED", "REVOKED"})
            String status,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date-time")
            Instant expiresAt,

            @Schema(requiredMode = RequiredMode.REQUIRED, format = "date-time")
            Instant createdAt,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    format = "date-time",
                    types = {"string", "null"})
            Instant usedAt,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    format = "date-time",
                    types = {"string", "null"})
            Instant revokedAt,

            @Schema(requiredMode = RequiredMode.REQUIRED, minLength = 4, maxLength = 4, description = "4 últimos")
            String codeSuffix,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "Só em convite aberto; null em usado, revogado, vencido ou sem e-mail")
            String email,

            @Schema(
                    description = "Código completo: só na resposta 201 da emissão, nunca numa repetição",
                    minLength = 43)
            @JsonInclude(JsonInclude.Include.NON_NULL)
            String code) {

        /** The code is there only in the first answer (BR2.4, BR2.5). */
        static IssuedInviteResponse of(Invitation invitation) {
            InviteView invite = invitation.invite();
            return new IssuedInviteResponse(
                    invite.inviteId(),
                    invite.tenantId(),
                    invite.status().name(),
                    invite.expiresAt(),
                    invite.createdAt(),
                    invite.usedAt(),
                    invite.revokedAt(),
                    invite.codeSuffix(),
                    invite.email().orElse(null),
                    invitation.code().orElse(null));
        }

        @Override
        public String toString() {
            return "IssuedInviteResponse[inviteId=" + inviteId + ", status=" + status + "]";
        }
    }
}
