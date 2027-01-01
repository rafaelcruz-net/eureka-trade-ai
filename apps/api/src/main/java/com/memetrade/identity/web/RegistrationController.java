package com.memetrade.identity.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.domain.change.RegistrationChange;
import com.memetrade.identity.domain.completion.RegistrationCompletion;
import com.memetrade.identity.domain.completion.RegistrationCompletion.Result;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.infra.RegistrationProperties;
import com.memetrade.identity.infra.RequestDigest;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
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
import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code POST /api/v1/registration} (261229-cadastro-usuario U4, C2, F1, SD-3): a person who already has an account
 * completes the registration; since the U6 (C3, F1, F2, SD-1) {@code GET} reads it and {@code PUT} changes it. Person and tenant come only from the session, and no refusal has a value of
 * the person.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationController {

    private static final Logger log = LoggerFactory.getLogger(RegistrationController.class);

    private final ObjectProvider<RegistrationCompletion> completion;
    private final ObjectProvider<RegistrationChange> changes;
    private final RegistrationReading reading;
    private final RegistrationProperties properties;
    private final RequestDigest digests;
    private final AuthContext auth;
    private final LoginMetrics metrics;
    private final ObjectMapper json;

    /**
     * {@code completion} and {@code changes} exist only with the registration on; with it off the entry filter already
     * answered.
     */
    public RegistrationController(
            ObjectProvider<RegistrationCompletion> completion,
            ObjectProvider<RegistrationChange> changes,
            RegistrationReading reading,
            RegistrationProperties properties,
            RequestDigest digests,
            AuthContext auth,
            LoginMetrics metrics,
            ObjectMapper json) {
        this.completion = completion;
        this.changes = changes;
        this.reading = reading;
        this.properties = properties;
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
            description = "TERMS_REACCEPTANCE_REQUIRED ou ACCOUNT_BLOCKED; FORBIDDEN_ROLE para token de administrador",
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
            case Result.Limited limited -> throw limitedByTheAccount(request, limited.retryAfter());
            case Result.Refused refusal ->
                throw switch (refusal.reason()) {
                    case UNDERAGE -> refused(request, "underage", RegistrationProblems.underage());
                    case CPF_IN_USE -> refused(request, "not_accepted", RegistrationProblems.notAccepted());
                };
        };
    }

    @Operation(
            operationId = "getRegistration",
            summary = "Cadastro da própria pessoa, com o CPF mascarado",
            security = @SecurityRequirement(name = "accessToken"))
    @ApiResponse(responseCode = "200", description = "O cadastro e a sua versão")
    @ApiResponse(
            responseCode = "401",
            description = "UNAUTHENTICATED",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description =
                    "TERMS_REACCEPTANCE_REQUIRED, REGISTRATION_REQUIRED, REGISTRATION_REFUSED ou ACCOUNT_BLOCKED; FORBIDDEN_ROLE para token de administrador",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: sem cadastro ou cadastro desligado",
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
    @GetMapping(RegistrationEntryFilter.ROUTE)
    public ResponseEntity<RegistrationResponse> read() {
        long startedNanos = System.nanoTime();
        String outcome = "failure";
        try {
            Optional<RegistrationView> registration = own();
            outcome = registration.isPresent() ? "read" : "not_found";
            return registration
                    .map(view -> ResponseEntity.ok()
                            .cacheControl(CacheControl.noStore())
                            .body(RegistrationResponse.of(view)))
                    .orElseThrow(RegistrationProblems::notFound);
        } finally {
            log.info(
                    "Registration read: route={}, outcome={}, durationMs={}",
                    RegistrationEntryFilter.ROUTE,
                    outcome,
                    Duration.ofNanos(System.nanoTime() - startedNanos).toMillis());
        }
    }

    private Optional<RegistrationView> own() {
        if (!properties.enabled()) {
            return Optional.empty();
        }
        Principal person = auth.current();
        try {
            return reading.find(person.tenantId(), person.userId());
        } catch (RegistrationStorageException | DataAccessException failure) {
            log.error(
                    "Registration not read: route={}, error={}",
                    RegistrationEntryFilter.ROUTE,
                    failure.getClass().getSimpleName());
            throw RegistrationProblems.notRead();
        }
    }

    @Operation(
            operationId = "changeRegistration",
            summary = "Muda nome, e-mail e país; o CPF só entra se ainda não houver um",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Gravado; o app lê de novo")
    @ApiResponse(
            responseCode = "400",
            description =
                    "VALIDATION_FAILED: corpo fora do formato, com a data de nascimento ou acima de 4 KiB; Idempotency-Key ausente ou fora do formato",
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
            description =
                    "TERMS_REACCEPTANCE_REQUIRED, REGISTRATION_REQUIRED, REGISTRATION_REFUSED ou ACCOUNT_BLOCKED; FORBIDDEN_ROLE para token de administrador",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: sem cadastro ou cadastro desligado",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "REGISTRATION_CHANGED: mudou depois de lido; REGISTRATION_NOT_ACCEPTED, sem dizer o motivo; ou IDEMPOTENCY_CONFLICT. Nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "VALIDATION_FAILED com os campos; nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description =
                    "RATE_LIMITED: 5 por hora por conta (reason ACCOUNT_LIMIT) e 10 por minuto por IP (reason IP_LIMIT)",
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
    @PutMapping(RegistrationEntryFilter.ROUTE)
    public ResponseEntity<Void> change(
            @RequestBody RegistrationChangeBody body, @Parameter(hidden = true) HttpServletRequest request) {
        if (body.version() == null) {
            throw refused(request, "invalid_body", RegistrationProblems.invalidBody());
        }
        RegistrationChange.Result result = submit(new RegistrationChange.Submission(
                auth.current(),
                body.toInput(),
                body.version(),
                IdempotencyKey.parse(request.getHeader(IdempotencyKey.HEADER)),
                digests.ofJson(bytes(body)),
                CorrelationId.current()));
        return switch (result) {
            case RegistrationChange.Result.Saved saved ->
                ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
            case RegistrationChange.Result.NotFound missing ->
                throw refused(request, "not_found", RegistrationProblems.notFound());
            case RegistrationChange.Result.Stale stale ->
                throw refused(request, "stale", RegistrationProblems.changed());
            case RegistrationChange.Result.Invalid invalid ->
                throw refused(request, "validation", RegistrationProblems.invalidFields(invalid.fields()));
            case RegistrationChange.Result.Limited limited -> throw limitedByTheAccount(request, limited.retryAfter());
            case RegistrationChange.Result.CpfInUse inUse ->
                throw refused(request, "not_accepted", RegistrationProblems.notAccepted());
        };
    }

    private RegistrationChange.Result submit(RegistrationChange.Submission submission) {
        RegistrationChange service = changes.getIfAvailable();
        if (service == null) {
            throw RegistrationProblems.notFound();
        }
        return writing(() -> service.change(submission));
    }

    private ApiException limitedByTheAccount(HttpServletRequest request, Duration retryAfter) {
        metrics.rateLimited("registration_account");
        return refused(request, "account_limit", RegistrationProblems.tooManyAttempts(retryAfter, "ACCOUNT_LIMIT"));
    }

    private Result submit(RegistrationCompletion.Submission submission) {
        RegistrationCompletion service = completion.getIfAvailable();
        if (service == null) {
            throw RegistrationProblems.notFound();
        }
        return writing(() -> service.complete(submission));
    }

    private static <T> T writing(Supplier<T> write) {
        try {
            return write.get();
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

    private byte[] bytes(Object body) {
        try {
            return json.writeValueAsBytes(body);
        } catch (JsonProcessingException impossible) {
            // Without the cause: its message could have a value.
            throw new IllegalStateException("The registration cannot be written as JSON");
        }
    }
}
