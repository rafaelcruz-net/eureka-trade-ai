package com.memetrade.identity.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.domain.completion.RegistrationCompletion;
import com.memetrade.identity.domain.completion.RegistrationCompletion.Result;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.infra.RequestDigest;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code POST /api/v1/registration} (261229-cadastro-usuario U4, C2, F1, SD-3): a person who already has an account
 * completes the registration. Person and tenant come only from the session, and no answer has a value of the person.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationController {

    private static final Logger log = LoggerFactory.getLogger(RegistrationController.class);

    private final ObjectProvider<RegistrationCompletion> completion;
    private final RequestDigest digests;
    private final AuthContext auth;
    private final LoginMetrics metrics;
    private final ObjectMapper json;

    /** {@code completion} exists only with the registration on; with it off the entry filter already answered. */
    public RegistrationController(
            ObjectProvider<RegistrationCompletion> completion,
            RequestDigest digests,
            AuthContext auth,
            LoginMetrics metrics,
            ObjectMapper json) {
        this.completion = completion;
        this.digests = digests;
        this.auth = auth;
        this.metrics = metrics;
        this.json = json;
    }

    @Operation(
            operationId = "completeRegistration",
            summary = "Completa o cadastro de quem já tem conta; pessoa e tenant vêm do token, e o e-mail não é"
                    + " comparado com nada",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Gravado; a marca de recusa some e a conta fica ativa")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED: corpo fora do formato ou acima de 4 KiB; Idempotency-Key ausente ou fora"
                    + " do formato",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "UNAUTHENTICATED",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "TERMS_REACCEPTANCE_REQUIRED, ou FORBIDDEN_ROLE para token de administrador",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: cadastro desligado, sem ler o corpo",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "REGISTRATION_ALREADY_COMPLETE; REGISTRATION_NOT_ACCEPTED, sem dizer o motivo (a conta fica"
                    + " recusada); ou IDEMPOTENCY_CONFLICT",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "VALIDATION_FAILED com os campos (nada muda), ou UNDERAGE (a conta fica recusada)",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "RATE_LIMITED: 5 por hora por conta (reason ACCOUNT_LIMIT) e 10 por minuto por IP (reason"
                    + " IP_LIMIT), somados com a conferência do convite; a situação não muda",
            headers = @Header(name = "Retry-After", schema = @Schema(type = "integer")),
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "SERVICE_UNAVAILABLE; a pessoa pode tentar de novo",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(RegistrationEntryFilter.ROUTE)
    public ResponseEntity<Void> complete(
            @RequestBody RegistrationBody body, @Parameter(hidden = true) HttpServletRequest request) {
        Result result = submit(new RegistrationCompletion.Submission(
                auth.current(),
                body.toInput(),
                IdempotencyKey.parse(request.getHeader(IdempotencyKey.HEADER)),
                digests.ofJson(bytes(body)),
                CorrelationId.current()));
        return switch (result) {
            case Result.Completed completed -> ResponseEntity.noContent().build();
            case Result.AlreadyComplete already ->
                throw refused(request, "already_complete", RegistrationProblems.alreadyComplete());
            case Result.Invalid invalid ->
                throw refused(request, "validation", RegistrationProblems.invalidFields(invalid.fields()));
            case Result.Limited limited -> {
                metrics.rateLimited("registration_account");
                throw refused(
                        request,
                        "account_limit",
                        RegistrationProblems.tooManyAttempts(limited.retryAfter(), "ACCOUNT_LIMIT"));
            }
            case Result.Refused refusal ->
                throw switch (refusal.reason()) {
                    case UNDERAGE -> refused(request, "underage", RegistrationProblems.underage());
                    case CPF_IN_USE -> refused(request, "not_accepted", RegistrationProblems.notAccepted());
                };
        };
    }

    private Result submit(RegistrationCompletion.Submission submission) {
        RegistrationCompletion service = completion.getIfAvailable();
        if (service == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Resource not found.");
        }
        try {
            return service.complete(submission);
        } catch (RegistrationStorageException | DataAccessException | TransactionException failure) {
            // Rolled back. Only the class: a message of the database could have a value.
            log.error(
                    "Registration not written: route={}, error={}",
                    RegistrationEntryFilter.ROUTE,
                    failure.getClass().getSimpleName());
            throw RegistrationProblems.notSaved();
        }
    }

    private static ApiException refused(HttpServletRequest request, String outcome, ApiException problem) {
        RegistrationGateFilter.refused(request, outcome);
        return problem;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemResponse> refuseBody(HttpServletRequest request) {
        RegistrationGateFilter.refused(request, "invalid_body");
        return RegistrationProblems.invalidBodyAnswer();
    }

    private byte[] bytes(RegistrationBody body) {
        try {
            return json.writeValueAsBytes(body);
        } catch (JsonProcessingException impossible) {
            // Without the cause: its message could have a value.
            throw new IllegalStateException("The registration cannot be written as JSON");
        }
    }
}
