package com.memetrade.bots.infra;

import com.memetrade.bots.domain.RealHolding;
import com.memetrade.pnl.api.BotHolding;
import com.memetrade.pnl.api.HoldingsResult;
import com.memetrade.pnl.api.RealBotHoldings;
import com.memetrade.realexecution.api.CloseQuantitySource;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U4 (rules.md BR2.1; contract C9; performance-design.md PD-1): the REAL positions of a bot
 * for the close request, the deletion and the job of the closing, from the read of the P&L REAL
 * ({@code pnl.api.RealBotHoldings}, the same that the REAL cycle uses). It runs in its own read-only transaction, never
 * inside the transaction of a command nor under the lock of the bot; its budget is
 * {@code memetrade.real.close.holdings-budget} of the process (1 s in the api, 500 ms in the worker), read at every call.
 * It is the only implementation of {@link CloseQuantitySource} (ArchUnit), so the REAL execution reads the quantity of
 * the bot without depending on the P&L, and the only class outside the cycle of the worker that reads the own holdings.
 */
@Component
public class BotHoldingsAdapter implements CloseQuantitySource {

    static final String BUDGET_PROPERTY = "memetrade.real.close.holdings-budget";
    static final Duration DEFAULT_BUDGET = Duration.ofSeconds(1);

    private final RealBotHoldings holdings;
    private final Environment environment;

    public BotHoldingsAdapter(RealBotHoldings holdings, Environment environment) {
        this.holdings = holdings;
        this.environment = environment;
    }

    /** The positions of the bot, or why they could not be read; never an empty list in place of a failure. */
    public sealed interface Positions {

        record Available(List<RealHolding> holdings) implements Positions {
            public Available {
                holdings = List.copyOf(holdings);
            }
        }

        record Unavailable(String reason) implements Positions {
            public Unavailable {
                Objects.requireNonNull(reason, "reason");
            }
        }
    }

    /** BR2.1: every REAL position of the bot, within the budget of the process. */
    public Positions positions(UUID tenantId, UUID userId, UUID botId) {
        HoldingsResult result = holdings.holdings(tenantId, userId, botId, budget());
        return switch (result) {
            case HoldingsResult.Available available ->
                new Positions.Available(available.holdings().stream()
                        .map(BotHoldingsAdapter::holding)
                        .toList());
            case HoldingsResult.Unavailable unavailable ->
                new Positions.Unavailable(unavailable.reason().name());
        };
    }

    @Override
    public Quantity available(UUID tenantId, UUID userId, UUID botId, String mint) {
        return switch (positions(tenantId, userId, botId)) {
            case Positions.Available available ->
                new Quantity.Available(available.holdings().stream()
                        .filter(holding -> holding.mint().equals(mint))
                        .mapToLong(RealHolding::availableBaseUnits)
                        .sum());
            case Positions.Unavailable unavailable -> new Quantity.Unavailable(unavailable.reason());
        };
    }

    private Duration budget() {
        String configured = environment.getProperty(BUDGET_PROPERTY);
        return configured == null ? DEFAULT_BUDGET : DurationStyle.detectAndParse(configured);
    }

    private static RealHolding holding(BotHolding holding) {
        return new RealHolding(holding.mint(), holding.ownTokenBaseUnits(), holding.availableTokenBaseUnits());
    }
}
