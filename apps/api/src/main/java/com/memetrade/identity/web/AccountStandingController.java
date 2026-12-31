package com.memetrade.identity.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/v1/account-standing} (261229-cadastro-usuario U4, BR3.3, C2): the standing of the account of the
 * session, reached in any standing and also with the registration off.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class AccountStandingController {

    private final AccountStandings standings;
    private final AuthContext auth;

    public AccountStandingController(AccountStandings standings, AuthContext auth) {
        this.standings = standings;
        this.auth = auth;
    }

    @Operation(
            operationId = "getAccountStanding",
            summary = "Situação da própria conta; liberada em qualquer situação e com o cadastro desligado (ACTIVE)",
            security = @SecurityRequirement(name = "accessToken"))
    @ApiResponse(responseCode = "200", description = "Situação e, se recusada, o motivo neutro; Cache-Control no-store")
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
            responseCode = "503",
            description = "SERVICE_UNAVAILABLE; a carteira do bot e o saque continuam",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping("/api/v1/account-standing")
    public ResponseEntity<AccountStandingResponse> standing() {
        Principal person = auth.current();
        AccountStanding standing;
        try {
            standing = standings.standing(person.tenantId(), person.userId());
        } catch (AccountStandingUnavailable unavailable) {
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable.");
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new AccountStandingResponse(
                        standing.state(), standing.refusalReason().orElse(null)));
    }

    /** The answer; {@code refusalReason} is present, and null, when there is no refusal. */
    @Schema(name = "AccountStanding", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record AccountStandingResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) AccountStanding.State state,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "NOT_ACCEPTED é o texto neutro; o motivo de um bloqueio nunca vem")
            AccountStanding.RefusalReason refusalReason) {}
}
