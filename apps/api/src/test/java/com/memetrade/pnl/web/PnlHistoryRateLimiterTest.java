package com.memetrade.pnl.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U1, Step 10 (NFR4.4): the limiter of the series of the P&L PAPER, with the injectable clock: 30
 * reads per person in a sliding window of 60 s, the wait for {@code Retry-After}, one count per person and the idle
 * keys dropped by the eviction of the existing job.
 */
@Tag("u1-pnl-chart")
class PnlHistoryRateLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-30T10:00:00Z"));
    private final PnlHistoryRateLimiter limiter = new PnlHistoryRateLimiter(30, clock);

    @Test
    void thirtyReadsInAMinuteAreAcceptedAndTheThirtyFirstWaitsForTheOldestToLeave() {
        Principal person = person();
        for (int i = 0; i < 30; i++) {
            assertThat(limiter.acquire(person)).as("read %d", i + 1).isEmpty();
            clock.advance(Duration.ofSeconds(1));
        }

        assertThat(limiter.acquire(person))
                .hasValueSatisfying(wait -> assertThat(wait).isPositive().isLessThanOrEqualTo(Duration.ofSeconds(60)));
        assertThat(limiter.limit()).isEqualTo(30);
    }

    @Test
    void theWindowSlidesAndTheReadsComeBack() {
        Principal person = person();
        for (int i = 0; i < 30; i++) {
            limiter.acquire(person);
        }
        assertThat(limiter.acquire(person)).isPresent();

        clock.advance(Duration.ofSeconds(61));

        assertThat(limiter.acquire(person)).isEmpty();
    }

    @Test
    void eachPersonHasItsOwnCount() {
        Principal one = person();
        Principal two = person();
        for (int i = 0; i < 30; i++) {
            limiter.acquire(one);
        }

        assertThat(limiter.acquire(one)).isPresent();
        assertThat(limiter.acquire(two)).isEmpty();
    }

    @Test
    void theEvictionDropsTheIdleKeysAndTheJobCallsIt() {
        limiter.acquire(person());
        limiter.acquire(person());
        assertThat(limiter.trackedKeys()).isEqualTo(2);

        clock.advance(Duration.ofMinutes(3));
        ReconciliationRunLimiter reconciliation = new ReconciliationRunLimiter(6, clock);
        new ReconciliationRunLimiterEvictionJob(reconciliation, limiter).evict();

        assertThat(limiter.trackedKeys()).isZero();
    }

    @Test
    void clearForgetsEveryCount() {
        Principal person = person();
        for (int i = 0; i < 30; i++) {
            limiter.acquire(person);
        }

        limiter.clear();

        assertThat(limiter.acquire(person)).isEmpty();
    }

    private static Principal person() {
        return new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);
    }
}
