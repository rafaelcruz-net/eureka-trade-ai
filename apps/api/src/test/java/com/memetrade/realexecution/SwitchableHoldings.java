package com.memetrade.realexecution;

import com.memetrade.pnl.api.HoldingsResult;
import com.memetrade.pnl.api.RealBotHoldings;
import com.memetrade.pnl.api.UnavailableReason;
import com.memetrade.pnl.application.RealBotHoldingsReader;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 261201-bot-delete-discovery U4 (test support, review iteration 1, finding 1): the read of the positions of a bot as
 * the tests of the close request see it. It delegates to the real {@link RealBotHoldingsReader}, except while a test
 * switched it to "unavailable": then every read answers {@code Unavailable(READ_FAILED)} at once, deterministically
 * (the old trick of a budget of 1 ns raced with the read). {@link AbstractRealCloseIT} switches it back after each
 * test, so the shared context is never left polluted.
 */
public final class SwitchableHoldings implements RealBotHoldings {

    private final RealBotHoldingsReader real;
    private final AtomicBoolean unavailable = new AtomicBoolean();

    public SwitchableHoldings(RealBotHoldingsReader real) {
        this.real = real;
    }

    /** Every read answers unavailable until {@link #reset()}. */
    public void unavailable() {
        unavailable.set(true);
    }

    public void reset() {
        unavailable.set(false);
    }

    @Override
    public HoldingsResult holdings(UUID tenantId, UUID userId, UUID botId, Duration budget) {
        if (unavailable.get()) {
            return new HoldingsResult.Unavailable(UnavailableReason.READ_FAILED);
        }
        return real.holdings(tenantId, userId, botId, budget);
    }

    /** The double wins over the real read in the contexts of the tests of the close request only. */
    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {
        @Bean
        @Primary
        SwitchableHoldings switchableHoldings(RealBotHoldingsReader real) {
            return new SwitchableHoldings(real);
        }
    }
}
