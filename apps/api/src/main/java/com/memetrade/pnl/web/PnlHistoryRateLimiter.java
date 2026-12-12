package com.memetrade.pnl.web;

import com.memetrade.identity.api.Principal;
import com.memetrade.shared.web.PersonRouteRateLimiter;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 261211-canvas-charts U1 (NFR4.4; performance-design.md "Limitador da rota"): the own limiter of the series of the P&L
 * PAPER, {@code memetrade.pnl.history-rate-limit-per-minute} (30) reads per person in a sliding window of 60 s, checked
 * before any access to the database. A dedicated {@link PersonRouteRateLimiter} with the injectable clock, keyed by the
 * person of the token only; its idle keys are dropped by the existing {@link ReconciliationRunLimiterEvictionJob}, so
 * the api gets no new scheduler thread. In process memory, per instance, like the limiters of today.
 */
@Component
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class PnlHistoryRateLimiter {

    static final String ROUTE = "pnl-paper-history";

    private final PersonRouteRateLimiter limiter;

    public PnlHistoryRateLimiter(@Value("${memetrade.pnl.history-rate-limit-per-minute:30}") int limit, Clock clock) {
        this.limiter = new PersonRouteRateLimiter(limit, clock);
    }

    /** Empty when accepted; otherwise the wait for the {@code Retry-After} header. */
    public Optional<Duration> acquire(Principal person) {
        return limiter.acquire(person.tenantId() + "|" + person.userId(), ROUTE);
    }

    public void evictIdle() {
        limiter.evictIdle();
    }

    public int trackedKeys() {
        return limiter.trackedKeys();
    }

    public int limit() {
        return limiter.limit();
    }

    /** Clears every counter (integration tests that share the process). */
    public void clear() {
        limiter.clear();
    }
}
