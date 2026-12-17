package com.memetrade.pnl.web;

import com.memetrade.identity.api.AuthContext;
import com.memetrade.pnl.application.PaperEquityQuery;
import com.memetrade.pnl.web.PaperEquityDtos.PaperEquityDto;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.ProblemWriter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261216-web-canvas-fidelity U2 (F2; US2.1; BR2.5, BR2.6; NFR8.7, NFR8.8, NFR8.12): the PAPER equity of the person of
 * the token, for the card "Simulado · PAPER" of the dashboard. There is no account parameter: the tenant and the person
 * come from the authentication context, and a {@code userId} or {@code tenantId} in the query is ignored. A read that
 * fails or runs out of time answers 200 with the unknown equity (never a zero). The new acceptance of the terms is
 * enforced by the filters of today before this controller.
 */
@RestController
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class PaperEquityController {

    private final PaperEquityQuery query;
    private final AuthContext auth;

    public PaperEquityController(PaperEquityQuery query, AuthContext auth) {
        this.query = query;
        this.auth = auth;
    }

    @Operation(
            operationId = "getPaperEquity",
            summary = "Patrimônio simulado (PAPER) da conta autenticada, em US$; só PAPER, nunca somado a outro modo",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "O patrimônio com a marcação mais antiga, ou desconhecido com o motivo"),
                @ApiResponse(
                        responseCode = "403",
                        description = "TERMS_REACCEPTANCE_REQUIRED: versão nova dos termos sem aceite",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/pnl/paper/equity")
    public ResponseEntity<PaperEquityDto> equity() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(PaperEquityDto.of(query.read(auth.current())));
    }
}
