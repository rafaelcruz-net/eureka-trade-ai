package com.memetrade.realexecution.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memetrade.botwallet.api.RealStateQuery;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.RealLedger;
import com.memetrade.marketdata.api.MarketDataQuery;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenQuantity;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.ProblemWriter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.AdditionalPropertiesValue;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261229-cadastro-usuario U4 (contract C9; BR6.2, BR6.3; SD-6): the open REAL positions of the bot wallets of the
 * person, added by token, whatever the switch of the REAL. It includes what belongs to no bot and never anything PAPER.
 * A failure, or a token whose decimals nobody knows, is 503, never an empty list nor a zero.
 */
@RestController
@ProcessRole(ProcessRole.Kind.API)
@Tag(name = "REAL — ordens e modo")
public class RealPositionsController {

    private static final Logger log = LoggerFactory.getLogger(RealPositionsController.class);

    private final RealStateQuery wallets;
    private final RealLedger ledger;
    private final MarketDataQuery market;
    private final AuthContext auth;

    public RealPositionsController(
            RealStateQuery wallets, RealLedger ledger, MarketDataQuery market, AuthContext auth) {
        this.wallets = wallets;
        this.ledger = ledger;
        this.market = market;
        this.auth = auth;
    }

    @Operation(
            operationId = "listRealPositions",
            summary = "Posições REAL abertas da pessoa, somadas por token, sem preço nem resultado",
            security = @SecurityRequirement(name = "accessToken"),
            responses = {
                @ApiResponse(responseCode = "200", description = "As posições; vazia sem carteira do bot"),
                @ApiResponse(
                        responseCode = "503",
                        description = "POSITIONS_UNAVAILABLE; nunca uma lista vazia no lugar da falha",
                        content =
                                @Content(
                                        mediaType = ProblemWriter.PROBLEM_JSON,
                                        schema = @Schema(implementation = ProblemResponse.class)))
            })
    @GetMapping("/api/v1/real/positions")
    public ResponseEntity<RealPositionsDto> positions() {
        Principal person = auth.current();
        List<RealPositionDto> items;
        try {
            items = read(person);
        } catch (DataAccessException | TransactionException failure) {
            throw unavailable(failure.getClass().getSimpleName());
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new RealPositionsDto(items));
    }

    private List<RealPositionDto> read(Principal person) {
        SortedMap<String, BigInteger> byMint = new TreeMap<>();
        for (UUID wallet : wallets.botWalletIds(person.tenantId(), person.userId())) {
            // The sum by token in the database: the view of the P&L brings every entry, past the 1 s of NFR7.5.
            ledger.tokenBalances(person.tenantId(), wallet).forEach((mint, units) -> {
                if (units > 0) {
                    byMint.merge(mint, BigInteger.valueOf(units), BigInteger::add);
                }
            });
        }
        var tokens =
                byMint.keySet().stream().map(RealPositionsController::token).collect(Collectors.toSet());
        Map<TokenId, MarketValue> decimals = market.decimalsOf(tokens);
        Map<TokenId, String> symbols = market.symbolsOfOrFail(tokens);
        return byMint.entrySet().stream()
                .map(entry -> new RealPositionDto(
                        entry.getKey(),
                        symbols.get(token(entry.getKey())),
                        TokenQuantity.text(entry.getValue(), decimals.get(token(entry.getKey())))
                                .orElseThrow(() -> unavailable("UNKNOWN_DECIMALS"))))
                .toList();
    }

    private static TokenId token(String mint) {
        return new TokenId("solana", mint);
    }

    private static ApiException unavailable(String reason) {
        log.warn("event=REAL_POSITIONS_UNAVAILABLE reason={}", reason);
        return new ApiException(ErrorCode.POSITIONS_UNAVAILABLE, "The positions could not be read.");
    }

    @Schema(name = "RealPositions", additionalProperties = AdditionalPropertiesValue.FALSE)
    public record RealPositionsDto(
            @Schema(requiredMode = RequiredMode.REQUIRED) List<RealPositionDto> items) {}

    /** {@code symbol} is present, and null, when nobody observed it. */
    @Schema(name = "RealOpenPosition", additionalProperties = AdditionalPropertiesValue.FALSE)
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record RealPositionDto(
            @Schema(requiredMode = RequiredMode.REQUIRED) String mint,

            @Schema(
                    requiredMode = RequiredMode.REQUIRED,
                    types = {"string", "null"},
                    description = "null: a tela mostra o mint")
            String symbol,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "Decimal exato em texto")
            String quantity) {}
}
