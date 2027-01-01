package com.memetrade.administration.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.administration.application.ChangeAccountBlock;
import com.memetrade.administration.application.CorrectRegistration;
import com.memetrade.administration.domain.ActionReasonStorageException;
import com.memetrade.administration.web.AdminUserDtos.AccountBlockReasonBody;
import com.memetrade.administration.web.AdminUserDtos.RegistrationCorrectionBody;
import com.memetrade.administration.web.AdminUserDtos.UserPageResponse;
import com.memetrade.administration.web.AdminUserDtos.UserRegistrationResponse;
import com.memetrade.administration.web.AdminUserDtos.UserSearchBody;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.AccountBlocksUnavailable;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.identity.api.RegistrationCorrections.Outcome;
import com.memetrade.identity.api.RegistrationUnavailable;
import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.api.UserDirectory;
import com.memetrade.identity.api.UserDirectory.Position;
import com.memetrade.identity.api.UserDirectory.Query;
import com.memetrade.identity.api.UserDirectory.UserPage;
import com.memetrade.identity.api.UserDirectoryUnavailable;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.shared.web.KeysetCursor;
import com.memetrade.shared.web.ProblemWriter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The people with an account, for the administrator (261229-cadastro-usuario U6, C6; BR3.1 to BR3.5, BR4.1 to BR4.6): the
 * list with its filter and search, one registration opened and corrected, and the block of an account (U7, BR1.1 to
 * BR2.4), which works with the registration on and off. The administrative route rule refuses any
 * other role, each operation checks it again, and so does the identity module (SD-2). No answer is cached; what each
 * call logs is in {@link AdminUsersEntryFilter}.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class AdminUsersController {

    static final int DEFAULT_PAGE_SIZE = 50;
    static final int MAX_PAGE_SIZE = 100;

    private static final int MIN_TERM = 2;
    private static final int MAX_TERM = 254;

    /** It names only the route: the position never has the filter nor the term (BR4.5). */
    private static final String CURSOR_SCOPE = "admin-users";

    /** What the database can compare; a position outside was not given by this route. */
    private static final Instant LATEST = Instant.parse("9999-12-31T00:00:00Z");

    private static final Logger log = LoggerFactory.getLogger(AdminUsersController.class);

    private final AdminAccess admins;
    private final UserDirectory users;
    private final RegistrationCorrections registrations;
    private final CorrectRegistration corrections;
    private final AccountBlocks blocks;
    private final ChangeAccountBlock accountBlock;
    private final ObjectMapper json;

    public AdminUsersController(
            AdminAccess admins,
            UserDirectory users,
            RegistrationCorrections registrations,
            CorrectRegistration corrections,
            AccountBlocks blocks,
            ChangeAccountBlock accountBlock,
            ObjectMapper json) {
        this.admins = admins;
        this.users = users;
        this.registrations = registrations;
        this.corrections = corrections;
        this.blocks = blocks;
        this.accountBlock = accountBlock;
        this.json = json;
    }

    @Operation(
            operationId = "searchUsers",
            summary =
                    "Lista, filtro e busca de usuários, contas mais novas primeiro; a Idempotency-Key é exigida como em"
                            + " toda escrita, e nada da busca fica guardado",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "200", description = "Página de contas em uso, sem administradores")
    @ApiResponse(
            responseCode = "400",
            description =
                    "VALIDATION_FAILED: campo desconhecido, filtro, termo, cursor ou tamanho fora do formato; corpo acima de 8 KiB; Idempotency-Key ausente ou fora do formato",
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
            description = "FORBIDDEN_ROLE para token de convidado, auditado como REQUEST_FORBIDDEN",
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
    @PostMapping(AdminUsersEntryFilter.SEARCH)
    public ResponseEntity<UserPageResponse> search(
            @RequestBody UserSearchBody body, @Parameter(hidden = true) HttpServletRequest request) {
        Principal administrator = admins.requireAdministrator(request);
        AdminUsersEntryFilter.outcome(request, "validation");
        Query query = queryOf(body);
        UserPage page = withoutTheMessage("searchUsers", () -> users.page(query, administrator));
        AdminUsersEntryFilter.outcome(request, "read");
        AdminUsersEntryFilter.rows(request, page.items().size());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(UserPageResponse.of(
                        page, page.next().map(last -> new KeysetCursor(last.createdAt(), last.userId())
                                .encode(CURSOR_SCOPE))));
    }

    private static Query queryOf(UserSearchBody body) {
        Optional<State> state = Optional.ofNullable(body.state()).map(name -> AdminUserDtos.searchable(name)
                .orElseThrow(() -> ApiException.validation("state", "Unknown state.")));
        int limit = body.limit() == null ? DEFAULT_PAGE_SIZE : body.limit();
        if (limit < 1 || limit > MAX_PAGE_SIZE) {
            throw ApiException.validation("limit", "Must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
        return new Query(
                state,
                Optional.ofNullable(body.term()).map(AdminUsersController::term),
                Optional.ofNullable(body.cursor()).map(AdminUsersController::position),
                limit);
    }

    private static String term(String raw) {
        String term = raw.strip();
        int length = term.codePointCount(0, term.length());
        if (length < MIN_TERM || length > MAX_TERM) {
            throw ApiException.validation("term", "Must have from " + MIN_TERM + " to " + MAX_TERM + " characters.");
        }
        // The database refuses a NUL, and half of a pair is not a character.
        if (term.codePoints().anyMatch(c -> Character.isISOControl(c) || Character.getType(c) == Character.SURROGATE)) {
            throw ApiException.validation("term", "Has a character that is not accepted.");
        }
        return term;
    }

    private static Position position(String cursor) {
        KeysetCursor last = KeysetCursor.decode(cursor, CURSOR_SCOPE);
        if (last.at().isBefore(Instant.EPOCH) || last.at().isAfter(LATEST)) {
            throw ApiException.validation("cursor", "Invalid cursor.");
        }
        return new Position(last.at(), last.id());
    }

    @Operation(
            operationId = "getUserRegistration",
            summary = "Cadastro de uma pessoa, para corrigir; o CPF vem mascarado",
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
            description = "FORBIDDEN_ROLE para token de convidado, auditado como REQUEST_FORBIDDEN",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: sem conta em uso, sem cadastro ou cadastro desligado",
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
    @GetMapping(AdminUsersEntryFilter.REGISTRATION)
    public ResponseEntity<UserRegistrationResponse> read(
            @PathVariable("userId") UUID userId, @Parameter(hidden = true) HttpServletRequest request) {
        Principal administrator = admins.requireAdministrator(request);
        Optional<RegistrationView> registration =
                withoutTheMessage("getUserRegistration", () -> registrations.read(userId, administrator));
        AdminUsersEntryFilter.outcome(request, registration.isPresent() ? "read" : "not_found");
        return registration
                .map(view -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .body(UserRegistrationResponse.of(view)))
                .orElseThrow(AdminUserErrors::notFound);
    }

    @Operation(
            operationId = "correctUserRegistration",
            summary = "Corrige o cadastro de uma pessoa, com motivo; a situação da conta não muda",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Corrigido, ou nada havia para mudar")
    @ApiResponse(
            responseCode = "400",
            description =
                    "VALIDATION_FAILED: corpo fora do formato ou acima de 8 KiB; Idempotency-Key ausente ou fora do formato",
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
            description = "FORBIDDEN_ROLE para token de convidado, auditado como REQUEST_FORBIDDEN",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: sem conta em uso, sem cadastro ou cadastro desligado",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "REGISTRATION_CHANGED: mudou depois de lido; CPF_ALREADY_REGISTERED; ou IDEMPOTENCY_CONFLICT. Nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "VALIDATION_FAILED com os campos, inclusive reason, ou UNDERAGE; nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "SERVICE_UNAVAILABLE; nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PutMapping(AdminUsersEntryFilter.REGISTRATION)
    public ResponseEntity<Void> correct(
            @PathVariable("userId") UUID userId,
            @RequestBody RegistrationCorrectionBody body,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal administrator = admins.requireAdministrator(request);
        if (body.version() == null) {
            throw refused(request, "invalid_body", AdminUserErrors.invalidBody());
        }
        CorrectRegistration.Command command = new CorrectRegistration.Command(
                administrator,
                userId,
                body.toCorrection(),
                body.reason(),
                IdempotencyKey.parse(request.getHeader(IdempotencyKey.HEADER)),
                registrations.digestOf(bytes(userId, body)),
                CorrelationId.current());
        Outcome outcome = withoutTheMessage("correctUserRegistration", () -> corrections.correct(command));
        return switch (outcome) {
            case Outcome.Corrected corrected -> accepted(request, "accepted");
            case Outcome.NothingChanged nothing -> accepted(request, "accepted");
            case Outcome.NotFound missing -> throw refused(request, "not_found", AdminUserErrors.notFound());
            case Outcome.Stale stale -> throw refused(request, "stale", AdminUserErrors.changed());
            case Outcome.Invalid invalid ->
                throw refused(request, "validation", AdminUserErrors.invalidFields(invalid.fields()));
            case Outcome.Refused refusal ->
                throw switch (refusal.reason()) {
                    case UNDERAGE -> refused(request, "underage", AdminUserErrors.underage());
                    case CPF_IN_USE -> refused(request, "cpf_in_use", AdminUserErrors.cpfAlreadyRegistered());
                };
        };
    }

    @Operation(
            operationId = "blockUser",
            summary = "Bloqueia uma conta de convidado, com motivo; o saque e as saídas continuam",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Bloqueada, ou já estava")
    @ApiResponse(
            responseCode = "400",
            description =
                    "VALIDATION_FAILED: corpo fora do formato ou acima de 8 KiB; Idempotency-Key ausente ou fora do formato",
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
            description = "FORBIDDEN_ROLE para token de convidado, auditado como REQUEST_FORBIDDEN",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: sem conta em uso",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "ADMIN_ACCOUNT_NOT_BLOCKABLE: conta de administrador; ou IDEMPOTENCY_CONFLICT. Nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "VALIDATION_FAILED em reason; nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "LOCK_TIMEOUT ou SERVICE_UNAVAILABLE; nada mudou, e o administrador pode tentar de novo",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(AdminUsersEntryFilter.BLOCK)
    public ResponseEntity<Void> block(
            @PathVariable("userId") UUID userId,
            @RequestBody AccountBlockReasonBody body,
            @Parameter(hidden = true) HttpServletRequest request) {
        return change(request, userId, body, "blockUser", accountBlock::block);
    }

    @Operation(
            operationId = "unblockUser",
            summary = "Desbloqueia uma conta, com motivo; os bots ficam pausados até a pessoa retomar",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Desbloqueada, com os bots pausados, ou já estava livre")
    @ApiResponse(
            responseCode = "400",
            description =
                    "VALIDATION_FAILED: corpo fora do formato ou acima de 8 KiB; Idempotency-Key ausente ou fora do formato",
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
            description = "FORBIDDEN_ROLE para token de convidado, auditado como REQUEST_FORBIDDEN",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: sem conta de convidado em uso",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "IDEMPOTENCY_CONFLICT; nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description = "VALIDATION_FAILED em reason; nada muda",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "LOCK_TIMEOUT ou SERVICE_UNAVAILABLE; nada mudou, e o administrador pode tentar de novo",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(AdminUsersEntryFilter.UNBLOCK)
    public ResponseEntity<Void> unblock(
            @PathVariable("userId") UUID userId,
            @RequestBody AccountBlockReasonBody body,
            @Parameter(hidden = true) HttpServletRequest request) {
        return change(request, userId, body, "unblockUser", accountBlock::unblock);
    }

    private ResponseEntity<Void> change(
            HttpServletRequest request,
            UUID userId,
            AccountBlockReasonBody body,
            String operation,
            Function<ChangeAccountBlock.Command, ChangeAccountBlock.Outcome> action) {
        Principal administrator = admins.requireAdministrator(request);
        ChangeAccountBlock.Command command = new ChangeAccountBlock.Command(
                administrator,
                userId,
                body.reason(),
                IdempotencyKey.parse(request.getHeader(IdempotencyKey.HEADER)),
                blocks.digestOf(bytes(userId, body)),
                CorrelationId.current());
        return switch (withoutTheMessage(operation, () -> action.apply(command))) {
            case ChangeAccountBlock.Outcome.Changed changed -> accepted(request, "changed");
            case ChangeAccountBlock.Outcome.NothingChanged nothing -> accepted(request, "unchanged");
            case ChangeAccountBlock.Outcome.WrongReason wrong ->
                throw refused(request, "validation", AdminUserErrors.invalidReason(wrong.message()));
            case ChangeAccountBlock.Outcome.NotFound missing ->
                throw refused(request, "not_found", AdminUserErrors.notFound());
            case ChangeAccountBlock.Outcome.AdministratorAccount administratorAccount ->
                throw refused(request, "administrator", AdminUserErrors.administratorAccount());
        };
    }

    private static ResponseEntity<Void> accepted(HttpServletRequest request, String outcome) {
        AdminUsersEntryFilter.outcome(request, outcome);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static ApiException refused(HttpServletRequest request, String outcome, ApiException problem) {
        AdminUsersEntryFilter.outcome(request, outcome);
        return problem;
    }

    /** The body of the route plus the account of its path: the same key for another account is another content. */
    private byte[] bytes(UUID userId, Record body) {
        try {
            return json.writeValueAsBytes(new Object[] {userId, body});
        } catch (JsonProcessingException impossible) {
            // Without the cause: its message could have a value.
            throw new IllegalStateException("The body cannot be written as JSON");
        }
    }

    /** A failure of the database is logged only by its class: its message could have a value of the person. */
    private static <T> T withoutTheMessage(String operation, Supplier<T> action) {
        try {
            return action.get();
        } catch (UserDirectoryUnavailable
                | RegistrationUnavailable
                | AccountBlocksUnavailable
                | ActionReasonStorageException
                | DataAccessException
                | TransactionException failure) {
            log.error(
                    "Admin users failed: operation={}, error={}",
                    operation,
                    failure.getClass().getSimpleName());
            throw AdminUserErrors.unavailable();
        }
    }

    /** The common handler names an unknown field in the answer; here that name could be a value of the person. */
    @ExceptionHandler({HttpMessageNotReadableException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemResponse> refuseBody(HttpServletRequest request) {
        ApiException problem = refused(request, "invalid_body", AdminUserErrors.invalidBody());
        return ResponseEntity.status(problem.code().status())
                .contentType(MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON))
                .body(ProblemResponse.of(problem, CorrelationId.current()));
    }
}
