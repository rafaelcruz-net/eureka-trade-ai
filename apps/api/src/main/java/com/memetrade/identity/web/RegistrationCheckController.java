package com.memetrade.identity.web;

import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.domain.invite.InviteLookupService;
import com.memetrade.identity.domain.invite.InviteLookupService.InviteForCheck;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationEvents;
import com.memetrade.identity.domain.registration.RegistrationEvents.Refusal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.shared.web.ProblemWriter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code POST /api/v1/invites/{code}/registration-check} (261229-cadastro-usuario C1, BR4.1): tells the person what is
 * wrong before asking for a signature. It writes nothing, records no audit event and never says that a CPF has an
 * account: this class has no way to reach a stored registration, and the architecture tests keep it so.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationCheckController {

    private final InviteLookupService invites;
    private final RegistrationChecks checks;
    private final RegistrationEvents events;

    public RegistrationCheckController(
            InviteLookupService invites, RegistrationChecks checks, RegistrationEvents events) {
        this.invites = invites;
        this.checks = checks;
        this.events = events;
    }

    @Operation(
            operationId = "checkRegistration",
            summary = "Confere o cadastro de quem recebeu o convite, sem sessão; não grava nada, e o CPF é conferido"
                    + " só pelos dígitos")
    @SecurityRequirements
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Pode seguir para os aceites; a chave é exigida e nunca guardada")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED: corpo fora do formato ou acima de 4 KiB; Idempotency-Key ausente ou fora"
                    + " do formato",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Outra origem no navegador, ou o pedido declara um modo de operação (guarda comum da API)",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "INVITE_NOT_FOUND, igual para código desconhecido e mal formado; NOT_FOUND com o cadastro"
                    + " desligado, sem ler o corpo",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "INVITE_INVALID com reason EXPIRED, REVOKED, USED, TENANT_INACTIVE ou EMAIL_MISSING;"
                    + " VALIDATION_FAILED com os campos; UNDERAGE; ou INVITE_EMAIL_MISMATCH. Não diz se o CPF já tem"
                    + " conta",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "RATE_LIMITED: 10 por minuto por IP, contado antes de ler o corpo",
            headers = @Header(name = "Retry-After", schema = @Schema(type = "integer")),
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "SERVICE_UNAVAILABLE",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(RegistrationCheckGateFilter.ROUTE)
    public ResponseEntity<Void> check(
            @Parameter(description = "Código do convite recebido no link") @PathVariable("code") String code,
            @RequestBody RegistrationBody body,
            @Parameter(hidden = true) HttpServletRequest request) {
        InviteForCheck invite = invites.forCheck(code).orElseThrow(() -> {
            refused(request, "invite_not_found");
            return new ApiException(ErrorCode.INVITE_NOT_FOUND, "Invitation not found.");
        });
        if (invite.refusal().isPresent()) {
            refused(request, "invite_invalid");
            throw AuthController.invalidInvitation(invite.refusal().get());
        }
        return switch (checks.check(body.toInput(), invite.email())) {
            case RegistrationChecks.Result.Valid valid ->
                ResponseEntity.noContent().build();
            case RegistrationChecks.Result.Invalid invalid -> {
                refused(request, "validation", Refusal.VALIDATION);
                throw RegistrationProblems.invalidFields(invalid.fields());
            }
            case RegistrationChecks.Result.Underage underage -> {
                refused(request, "underage", Refusal.UNDERAGE);
                throw RegistrationProblems.underage();
            }
            case RegistrationChecks.Result.EmailMismatch mismatch -> {
                refused(request, "email_mismatch", Refusal.EMAIL_MISMATCH);
                throw RegistrationProblems.emailMismatch();
            }
        };
    }

    private void refused(HttpServletRequest request, String outcome, Refusal reason) {
        refused(request, outcome);
        events.refused(reason);
    }

    private static void refused(HttpServletRequest request, String outcome) {
        request.setAttribute(RegistrationCheckGateFilter.REFUSAL, outcome);
    }

    /**
     * BR1.1: a body that is missing, is not a JSON object, has another field or a value of another type. The common
     * handler names the unknown field in the answer; here that name could be a value of the person.
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemResponse> refuseBody(HttpServletRequest request) {
        refused(request, "invalid_body");
        ApiException refused = invalidBody();
        return ResponseEntity.status(refused.code().status())
                .contentType(MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON))
                .body(ProblemResponse.of(refused, CorrelationId.current()));
    }

    static ApiException invalidBody() {
        return ApiException.validation("body", "Request body must be a JSON object with only the registration fields.");
    }
}
