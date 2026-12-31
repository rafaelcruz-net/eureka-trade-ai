package com.memetrade.bots.application;

import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.RealHolding;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.BotHoldingsAdapter;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.marketdata.api.MarketDataQuery;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenQuantity;
import com.memetrade.shared.config.ProcessRole;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

/**
 * 261229-cadastro-usuario U4 (functional-spec.md F9; BR6.1, BR6.3; SD-6): the open positions of one bot of the person,
 * in the mode of the bot only. PAPER comes from the PAPER ledger; REAL from the read the close request uses, with the
 * quantity that may be sold now, whatever the state of the bot and the switch of the REAL. A failure, or a token whose
 * decimals nobody knows, is {@link PositionsUnavailable}, never an empty list nor a zero.
 */
@Service
@ProcessRole(ProcessRole.Kind.API)
public class BotPositionsReader {

    private static final Logger log = LoggerFactory.getLogger(BotPositionsReader.class);
    private static final String SOLANA = "solana";

    private final JdbcBotRepository bots;
    private final LedgerReadModel paper;
    private final BotHoldingsAdapter real;
    private final MarketDataQuery market;

    public BotPositionsReader(
            JdbcBotRepository bots, LedgerReadModel paper, BotHoldingsAdapter real, MarketDataQuery market) {
        this.bots = bots;
        this.paper = paper;
        this.real = real;
        this.market = market;
    }

    /** One open position: the symbol is absent when nobody observed it. */
    public record OpenPosition(String mint, Optional<String> symbol, String quantity) {}

    /** The positions of the bot, all of its one mode ({@code PAPER} or {@code REAL}). */
    public record BotPositions(String mode, List<OpenPosition> items) {
        public BotPositions {
            items = List.copyOf(items);
        }
    }

    /**
     * @throws BotNotFoundException the bot is not the person's, or it is deleted
     * @throws PositionsUnavailable the positions could not be read
     */
    public BotPositions positions(Principal person, UUID botId) {
        try {
            Bot bot = bots.findNotDeleted(botId, TenantScope.of(person)).orElseThrow(BotNotFoundException::new);
            List<OpenPosition> items = bot.real() ? real(person, botId) : paper(person, botId);
            return new BotPositions(bot.market().name(), items);
        } catch (DataAccessException | TransactionException failure) {
            throw unavailable(botId, failure.getClass().getSimpleName());
        }
    }

    private List<OpenPosition> paper(Principal person, UUID botId) {
        List<LedgerReadModel.PositionView> open =
                paper.openPositions(person.tenantId(), person.userId(), Optional.of(botId));
        Map<TokenId, String> symbols = market.symbolsOfOrFail(
                open.stream().map(BotPositionsReader::token).collect(Collectors.toSet()));
        return open.stream()
                .sorted(Comparator.comparing(LedgerReadModel.PositionView::tokenMint))
                .map(position -> new OpenPosition(
                        position.tokenMint(),
                        Optional.ofNullable(symbols.get(token(position))),
                        TokenQuantity.text(position.quantity())))
                .toList();
    }

    private List<OpenPosition> real(Principal person, UUID botId) {
        BotHoldingsAdapter.Positions read = real.positions(person.tenantId(), person.userId(), botId);
        if (read instanceof BotHoldingsAdapter.Positions.Unavailable failed) {
            throw unavailable(botId, failed.reason());
        }
        List<RealHolding> open = ((BotHoldingsAdapter.Positions.Available) read)
                .holdings().stream()
                        .filter(holding -> holding.availableBaseUnits() > 0)
                        .sorted(Comparator.comparing(RealHolding::mint))
                        .toList();
        var tokens = open.stream()
                .map(holding -> new TokenId(SOLANA, holding.mint()))
                .collect(Collectors.toSet());
        Map<TokenId, MarketValue> decimals = market.decimalsOf(tokens);
        Map<TokenId, String> symbols = market.symbolsOfOrFail(tokens);
        return open.stream()
                .map(holding -> {
                    TokenId token = new TokenId(SOLANA, holding.mint());
                    return new OpenPosition(
                            holding.mint(),
                            Optional.ofNullable(symbols.get(token)),
                            TokenQuantity.text(BigInteger.valueOf(holding.availableBaseUnits()), decimals.get(token))
                                    .orElseThrow(() -> unavailable(botId, "UNKNOWN_DECIMALS")));
                })
                .toList();
    }

    private static TokenId token(LedgerReadModel.PositionView position) {
        return new TokenId(position.chain(), position.tokenMint());
    }

    private static PositionsUnavailable unavailable(UUID botId, String reason) {
        log.warn("event=BOT_POSITIONS_UNAVAILABLE botId={} reason={}", botId, reason);
        return new PositionsUnavailable(reason);
    }
}
