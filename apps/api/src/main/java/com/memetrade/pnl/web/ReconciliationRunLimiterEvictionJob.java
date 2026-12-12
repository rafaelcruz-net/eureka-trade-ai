package com.memetrade.pnl.web;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drops the "check now" limiter keys idle for more than 2 minutes, every minute (NFR6.5); no customer data. Since
 * 261211-canvas-charts U1 (NFR4.4) it also drops the idle keys of the limiter of the series of the P&L PAPER, so that
 * limiter needs no scheduler thread of its own.
 */
@Component
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class ReconciliationRunLimiterEvictionJob {

    private final ReconciliationRunLimiter limiter;
    private final PnlHistoryRateLimiter historyLimiter;

    public ReconciliationRunLimiterEvictionJob(ReconciliationRunLimiter limiter, PnlHistoryRateLimiter historyLimiter) {
        this.limiter = limiter;
        this.historyLimiter = historyLimiter;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void evict() {
        limiter.evictIdle();
        historyLimiter.evictIdle();
    }
}
