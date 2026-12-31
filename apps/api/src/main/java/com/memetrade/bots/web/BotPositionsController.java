package com.memetrade.bots.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.bots.application.BotPositionsReader;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.QueryParameters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261229-cadastro-usuario U4 (contract C9; BR6.1, BR6.3; SD-6): the open positions of a bot of the person, PAPER or
 * REAL, without price nor result, so a person without access to the P&L still knows what is left to sell.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
public class BotPositionsController {

    private final BotPositionsReader reader;
    private final AuthContext auth;

    public BotPositionsController(BotPositionsReader reader, AuthContext auth) {
        this.reader = reader;
        this.auth = auth;
    }

    @Operation(
            operationId = "listBotPositions",
            summary = "Posições abertas do bot, PAPER ou REAL, sem preço nem resultado",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "As posições do bot, todas do modo dele"),
                @ApiResponse(
                        responseCode = "404",
                        description = "NOT_FOUND: bot de outra conta, excluído ou inexistente",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class))),
                @ApiResponse(
                        responseCode = "503",
                        description = "POSITIONS_UNAVAILABLE; nunca uma lista vazia no lugar da falha",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/bots/{botId}/positions")
    public ResponseEntity<BotPositionsDto> positions(
            @Parameter(schema = @Schema(type = "string", format = "uuid")) @PathVariable("botId") String botId) {
        BotPositionsReader.BotPositions read =
                reader.positions(auth.current(), QueryParameters.requireUuid("botId", botId));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new BotPositionsDto(
                        read.mode(),
                        read.items().stream()
                                .map(item -> new BotPositionDto(
                                        item.mint(), item.symbol().orElse(null), item.quantity()))
                                .toList()));
    }

    @Schema(name = "BotPositions", additionalProperties = AdditionalPropertiesValue.FALSE)
    public record BotPositionsDto(
            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    allowableValues = {"PAPER", "REAL"})
            String mode,

            @Schema(requiredMode = RequiredMode.REQUIRED) List<BotPositionDto> items) {}

    /** {@code symbol} is present, and null, when nobody observed it. */
    @Schema(name = "BotPosition", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record BotPositionDto(
            @Schema(requiredMode = RequiredMode.REQUIRED) String mint,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "null: a tela mostra o mint")
            String symbol,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "Decimal exato em texto")
            String quantity) {}
}
