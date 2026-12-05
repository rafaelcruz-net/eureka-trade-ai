package com.memetrade.realexecution.archsample;

import com.memetrade.pnl.api.RealBotHoldings;
import java.time.Duration;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4 (test sources only): a class of the REAL execution that reads the P&L, as the job of the
 * closing must never do (it receives the quantity through {@code CloseQuantitySource}). The rule
 * {@code REALEXECUTION_DOES_NOT_DEPEND_ON_PNL} must fail on it.
 */
public final class ReadingThePnlSample {

    private final RealBotHoldings holdings;

    public ReadingThePnlSample(RealBotHoldings holdings) {
        this.holdings = holdings;
    }

    public Object read(UUID tenantId, UUID userId, UUID botId) {
        return holdings.holdings(tenantId, userId, botId, Duration.ofMillis(500));
    }
}
