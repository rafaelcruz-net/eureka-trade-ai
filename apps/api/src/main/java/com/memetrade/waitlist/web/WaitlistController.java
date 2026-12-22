package com.memetrade.waitlist.web;

import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.waitlist.domain.EmailAddress;
import com.memetrade.waitlist.domain.WaitlistService;
import com.memetrade.waitlist.domain.WaitlistStorageException;
import com.memetrade.waitlist.web.WaitlistDtos.InviteRequestBody;
import com.memetrade.waitlist.web.WaitlistDtos.InviteRequestReceipt;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The request for an invite made on the commercial site (C1, F3), without a session. A new request and a repeated one
 * leave from the same line, with the same status and body (BR1.5, SD-6). The Idempotency-Key was already checked by the
 * common filter and is not kept: the single request per e-mail makes a repeated send harmless (BR1.7).
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistController {

    /** Request attribute with the SQLState of a failure, read by the log line of {@link WaitlistGateFilter}. */
    static final String FAILURE_STATE = WaitlistController.class.getName() + ".sqlState";

    private final WaitlistService service;

    public WaitlistController(WaitlistService service) {
        this.service = service;
    }

    @Operation(
            operationId = "requestInvite",
            summary = "Pedido de convite pelo site; sem sessão; o e-mail nunca vai para log")
    @SecurityRequirements
    @Parameter(
            name = IdempotencyKey.HEADER,
            in = ParameterIn.HEADER,
            required = true,
            schema = @Schema(type = "string", format = "uuid"))
    @ApiResponse(
            responseCode = "202",
            description = "Recebido. Mesmo corpo para pedido novo e para e-mail que já estava na lista; a chave é"
                    + " exigida e nunca guardada: repetir o envio cai no pedido único por e-mail e devolve o mesmo 202")
    @ApiResponse(
            responseCode = "400",
            description = "VALIDATION_FAILED em email (formato, espaço, controle, mais de 254) ou campo desconhecido;"
                    + " corpo acima de 1 KiB; Idempotency-Key ausente ou fora do formato",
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
            description = "Trava desligada; NOT_FOUND, sem ler o corpo",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "RATE_LIMITED: 5 por minuto por IP (IPv6 por bloco /64); contado antes de ler o corpo, então"
                    + " não diz nada sobre o e-mail",
            headers = @Header(name = "Retry-After", schema = @Schema(type = "integer")),
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemResponse.class)))
    @PostMapping(WaitlistGateFilter.ROUTE)
    public ResponseEntity<InviteRequestReceipt> requestInvite(
            @RequestBody InviteRequestBody body, @Parameter(hidden = true) HttpServletRequest request) {
        EmailAddress email = EmailAddress.parse(body.email())
                .orElseThrow(() -> ApiException.validation("email", "Must be a valid e-mail address."));
        try {
            service.request(email);
        } catch (WaitlistStorageException failure) {
            request.setAttribute(FAILURE_STATE, failure.sqlState());
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable.");
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(InviteRequestReceipt.RECEIVED);
    }

    /**
     * BR1.9, SD-4: a body that is missing, is not JSON or has another field. The common handler names the unknown field
     * in the answer; here the name of a field may itself be an e-mail, so the answer says only "body".
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemResponse> refuseBody() {
        ApiException refused = ApiException.validation("body", "Request body must be a JSON object with only email.");
        return ResponseEntity.status(refused.code().status())
                .contentType(MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON))
                .body(ProblemResponse.of(refused, CorrelationId.current()));
    }
}
