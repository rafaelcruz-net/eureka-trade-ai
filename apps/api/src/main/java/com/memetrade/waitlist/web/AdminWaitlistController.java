package com.memetrade.waitlist.web;

import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.waitlist.api.WaitlistPageView;
import com.memetrade.waitlist.api.WaitlistRequests;
import com.memetrade.waitlist.domain.WaitlistAdministration;
import com.memetrade.waitlist.domain.WaitlistAdministration.Invitation;
import com.memetrade.waitlist.infra.WaitlistProperties;
import com.memetrade.waitlist.web.AdminWaitlistDtos.IssueInviteBody;
import com.memetrade.waitlist.web.AdminWaitlistDtos.IssuedInviteResponse;
import com.memetrade.waitlist.web.AdminWaitlistDtos.WaitlistPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The waitlist for the administrator (261221-site-comercial U3, C3; BR1.1 to BR1.3, BR4.6): the list, the invitation of
 * a request and its deletion by hand. The administrative route rule answers {@code 403 FORBIDDEN_ROLE} to any other role
 * (audited) and each operation checks the role again. The routes work whether the public request is on or off, so the
 * administrator can always delete. No answer is cached, and a log line has the route model and the result only.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class AdminWaitlistController {

    static final int DEFAULT_PAGE_SIZE = 50;

    private static final String LIST = "/api/v1/admin/waitlist/requests";
    private static final String INVITE = LIST + "/{requestId}/invite";
    private static final String DELETE = LIST + "/{requestId}/delete";

    private static final Logger log = LoggerFactory.getLogger(AdminWaitlistController.class);

    private final AdminAccess admins;
    private final WaitlistRequests requests;
    private final WaitlistAdministration administration;
    private final WaitlistProperties properties;
    private final TransactionTemplate transactions;

    public AdminWaitlistController(
            AdminAccess admins,
            WaitlistRequests requests,
            WaitlistAdministration administration,
            WaitlistProperties properties,
            TransactionTemplate transactions) {
        this.admins = admins;
        this.requests = requests;
        this.administration = administration;
        this.properties = properties;
        this.transactions = transactions;
    }

    @Operation(
            operationId = "listWaitlistRequests",
            summary = "Pedidos de convite do site, mais antigos primeiro (US4.1)",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = "cursor",
            in = ParameterIn.QUERY,
            description = "Cursor opaco devolvido em nextCursor",
            schema = @Schema(type = "string"))
    @Parameter(
            name = "limit",
            in = ParameterIn.QUERY,
            description = "Itens por página",
            schema = @Schema(type = "integer", minimum = "1", maximum = "100", defaultValue = "50"))
    @ApiResponse(responseCode = "200", description = "Página sem os pedidos que completaram o prazo de guarda")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED em limit ou cursor",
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
    @GetMapping(LIST)
    public ResponseEntity<WaitlistPageResponse> list(
            @Parameter(hidden = true) @RequestParam(name = "cursor", required = false) String cursor,
            @Parameter(hidden = true) @RequestParam(name = "limit", required = false) Integer limit,
            @Parameter(hidden = true) HttpServletRequest request) {
        admins.requireAdministrator(request);
        int size = limit == null ? DEFAULT_PAGE_SIZE : limit;
        WaitlistPageView page = transactions.execute(status -> requests.list(Optional.ofNullable(cursor), size));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(WaitlistPageResponse.of(page, properties.retention()));
    }

    @Operation(
            operationId = "inviteFromWaitlist",
            summary = "Emite o convite e apaga o pedido na mesma transação (US4.2); o código só vem nesta resposta",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(
            responseCode = "201",
            description = "Convite emitido com o código completo; o pedido saiu da lista; repetir com a mesma chave"
                    + " devolve o mesmo convite sem o código")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED: Idempotency-Key ausente, requestId ou corpo inválido",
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
            description = "WAITLIST_REQUEST_NOT_FOUND: o pedido já saiu da lista ou completou o prazo; nada é emitido",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "IDEMPOTENCY_CONFLICT: mesma chave com outro conteúdo (DIFFERENT_CONTENT) ou ainda em"
                    + " andamento (IN_PROGRESS)",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "422",
            description =
                    "VALIDATION_FAILED nos campos tenantId (tenant inexistente ou não ativo) ou expiresAt (fora de"
                            + " 1 hora a 30 dias); o pedido fica",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(INVITE)
    public ResponseEntity<IssuedInviteResponse> invite(
            @PathVariable("requestId") UUID requestId,
            @RequestBody IssueInviteBody body,
            @Parameter(hidden = true) HttpServletRequest request) {
        Principal admin = admins.requireAdministrator(request);
        body.requireComplete();
        Invitation invitation =
                administration.invite(requestId, body.tenantId(), body.expiresAt(), admin, keyOf(request));
        log.info(
                "Waitlist request invited: route={}, replayed={}",
                INVITE,
                invitation.code().isEmpty());
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(IssuedInviteResponse.of(invitation));
    }

    @Operation(
            operationId = "deleteWaitlistRequest",
            summary = "Apaga um pedido à mão (US4.3); auditado só com o requestId",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(responseCode = "204", description = "Apagado; repetir com a mesma chave devolve 204")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED: Idempotency-Key ausente ou requestId inválido",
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
            description = "WAITLIST_REQUEST_NOT_FOUND: o pedido já saiu da lista",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "IDEMPOTENCY_CONFLICT: mesma chave para outro pedido ou ainda em andamento",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(DELETE)
    public ResponseEntity<Void> delete(
            @PathVariable("requestId") UUID requestId, @Parameter(hidden = true) HttpServletRequest request) {
        Principal admin = admins.requireAdministrator(request);
        boolean replayed = administration.delete(requestId, admin, keyOf(request));
        log.info("Waitlist request deleted: route={}, replayed={}", DELETE, replayed);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static IdempotencyKey keyOf(HttpServletRequest request) {
        return IdempotencyKey.parse(request.getHeader(IdempotencyKey.HEADER));
    }
}
