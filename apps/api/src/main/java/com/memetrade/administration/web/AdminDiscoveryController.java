package com.memetrade.administration.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.administration.application.DefaultFilterAdministration;
import com.memetrade.administration.application.DefaultFilterAdministration.CreateCommand;
import com.memetrade.administration.web.DefaultFilterDtos.AffectedBotsDto;
import com.memetrade.administration.web.DefaultFilterDtos.HistoryDto;
import com.memetrade.administration.web.DefaultFilterDtos.ProblemDto;
import com.memetrade.administration.web.DefaultFilterDtos.VersionDto;
import com.memetrade.administration.web.DefaultFilterDtos.VersionRequest;
import com.memetrade.discovery.api.DefaultFilterCommands.ConfirmedCount;
import com.memetrade.discovery.api.DefaultFilterCommands.DraftRule;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ProblemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Routes of the default filter for the administrator (261201-bot-delete-discovery U5; contract C5; BR1.1, BR1.7, BR1.8,
 * BR2.2; security-design.md SD-1, SD-3). Only the role ADMIN: the administrative route rule refuses any other role and
 * each method checks it again through {@link AdminAccess} (401 without a session, 403 {@code FORBIDDEN_ROLE} audited as
 * {@code REQUEST_FORBIDDEN}). The author of a version is the principal of the token. Refusals are RFC 7807 with
 * {@code code} and {@code correlationId} ({@link AdminDiscoveryErrors}). No answer is cached.
 */
@RestController
@RequestMapping(path = "/api/v1/admin/discovery")
@ProcessRole(ProcessRole.Kind.API)
public class AdminDiscoveryController {

    private final AdminAccess admins;
    private final DefaultFilterAdministration filters;
    private final ObjectMapper json;

    public AdminDiscoveryController(AdminAccess admins, DefaultFilterAdministration filters, ObjectMapper json) {
        this.admins = admins;
        this.filters = filters;
        this.json = json;
    }

    @Operation(
            operationId = "listDefaultFilterVersions",
            summary = "Todas as versões do filtro padrão, a vigente e o limite de risco dos pesos ativos (BR1.7)",
            security = @SecurityRequirement(name = "accessToken"))
    @ApiResponse(responseCode = "200", description = "Histórico completo, da versão mais nova para a mais antiga")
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
            description = "RISK_WEIGHTS_UNAVAILABLE: os pesos de risco ativos não puderam ser lidos",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping("/default-filter/versions")
    public ResponseEntity<HistoryDto> versions(@Parameter(hidden = true) HttpServletRequest request) {
        admins.requireAdministrator(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(HistoryDto.of(filters.history()));
    }

    @Operation(
            operationId = "createDefaultFilterVersion",
            summary = "Cria a versão vigente + 1 do filtro padrão; vale a partir do próximo ciclo (BR1.2 a BR2.4)",
            security = @SecurityRequirement(name = "accessToken"))
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(
            responseCode = "201",
            description =
                    "Versão criada e auditada; repetir com a mesma chave e o mesmo corpo devolve a mesma resposta")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED: Idempotency-Key ausente, corpo ilegível ou campo não aceito",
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
            responseCode = "409",
            description = "FILTER_VERSION_CONFLICT (com currentVersion), AFFECTED_COUNT_CHANGED (com affected) ou"
                    + " IDEMPOTENCY_CONFLICT (mesma chave com outro corpo)",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDto.class)))
    @ApiResponse(
            responseCode = "422",
            description = "FILTER_INVALID ou FILTER_BELOW_MINIMUM (com violations) ou FILTER_UNCHANGED",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDto.class)))
    @ApiResponse(
            responseCode = "503",
            description = "RISK_WEIGHTS_UNAVAILABLE, AFFECTED_COUNT_UNAVAILABLE ou SERVICE_UNAVAILABLE (auditoria);"
                    + " nada foi criado",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping("/default-filter/versions")
    public ResponseEntity<VersionDto> create(
            @RequestBody VersionRequest body, @Parameter(hidden = true) HttpServletRequest request) {
        Principal administrator = admins.requireAdministrator(request);
        IdempotentResponse response =
                filters.create(administrator, request.getHeader(IdempotencyKey.HEADER), command(body), VersionDto::of);
        try {
            return ResponseEntity.status(response.status())
                    .cacheControl(CacheControl.noStore())
                    .body(json.readValue(response.body(), VersionDto.class));
        } catch (JsonProcessingException unreadable) {
            throw new IllegalStateException("A stored default filter answer could not be read", unreadable);
        }
    }

    @Operation(
            operationId = "countAffectedBots",
            summary = "Bots que usam o filtro padrão, por modo e sem os excluídos; nunca somados (BR2.2)",
            security = @SecurityRequirement(name = "accessToken"))
    @ApiResponse(responseCode = "200", description = "As duas contagens, sem total")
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
            description = "AFFECTED_COUNT_UNAVAILABLE",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping("/affected-bots")
    public ResponseEntity<AffectedBotsDto> affected(@Parameter(hidden = true) HttpServletRequest request) {
        admins.requireAdministrator(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AffectedBotsDto.of(filters.affected()));
    }

    private static CreateCommand command(VersionRequest body) {
        List<DraftRule> rules = body.rules() == null
                ? null
                : body.rules().stream()
                        .map(rule -> rule == null ? null : new DraftRule(rule.field(), rule.operator(), rule.value()))
                        .toList();
        if (body.confirmedAffected() != null
                && (body.confirmedAffected().paper() < 0
                        || body.confirmedAffected().real() < 0)) {
            throw ApiException.validation("confirmedAffected", "A count of bots is never negative.");
        }
        Optional<ConfirmedCount> confirmed = Optional.ofNullable(body.confirmedAffected())
                .map(count -> new ConfirmedCount(count.paper(), count.real()));
        return new CreateCommand(body.baseVersion(), rules, confirmed);
    }
}
