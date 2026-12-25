package com.memetrade.sitevisits.web;

import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.sitevisits.domain.DeclaredRobot;
import com.memetrade.sitevisits.domain.SiteVisitService;
import com.memetrade.sitevisits.domain.SiteVisitStorageException;
import com.memetrade.sitevisits.web.SiteVisitMetrics.Outcome;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The count of openings of the page of the commercial site (C2, F1), without a session. A counted visit and a robot that
 * declares itself get the same answer. The browser header is only looked at here and then forgotten; the
 * Idempotency-Key was already checked by the common filter and is not kept (BR1.2 to BR1.4).
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class SiteVisitController {

    /** Request attribute with the {@link Outcome} of a {@code 204}, read by {@link VisitGateFilter}. */
    static final String OUTCOME = SiteVisitController.class.getName() + ".outcome";

    /** Request attribute with the SQLState of a failure, read by the log line of {@link VisitGateFilter}. */
    static final String FAILURE_STATE = SiteVisitController.class.getName() + ".sqlState";

    private final SiteVisitService service;

    public SiteVisitController(SiteVisitService service) {
        this.service = service;
    }

    @Operation(
            operationId = "countSiteVisit",
            summary = "Conta uma abertura da página no dia UTC; sem cookie, sem IP, sem corpo")
    @SecurityRequirements
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(
            responseCode = "204",
            description = "Contada, ou robô declarado, que não conta; a resposta é a mesma. A chave é exigida e nunca"
                    + " guardada: repetir a chamada conta de novo",
            content = @Content)
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED: a chamada tem corpo, ou Idempotency-Key ausente ou fora do formato",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "Outra origem no navegador, ou a chamada declara um modo de operação",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "NOT_FOUND: o caminho não está na forma normal",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "RATE_LIMITED: 60 por minuto por IP (IPv6 por bloco /64)",
            headers = @Header(name = "Retry-After", schema = @Schema(type = "integer")),
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "SERVICE_UNAVAILABLE: a visita não foi contada",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(VisitGateFilter.ROUTE)
    public ResponseEntity<Void> countVisit(@Parameter(hidden = true) HttpServletRequest request) {
        if (DeclaredRobot.declaredBy(request.getHeader(HttpHeaders.USER_AGENT))) {
            request.setAttribute(OUTCOME, Outcome.ROBOT);
            return ResponseEntity.noContent().build();
        }
        try {
            service.count();
        } catch (SiteVisitStorageException failure) {
            request.setAttribute(FAILURE_STATE, failure.sqlState());
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable.");
        }
        request.setAttribute(OUTCOME, Outcome.COUNTED);
        return ResponseEntity.noContent().build();
    }
}
