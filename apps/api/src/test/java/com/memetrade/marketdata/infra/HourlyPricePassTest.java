package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.shared.scheduling.ChartSeriesScheduler;
import com.memetrade.shared.scheduling.PassOutcome;
import com.memetrade.shared.scheduling.SeriesPass;
import com.memetrade.testsupport.InMemoryLockProvider;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

/**
 * 261211-canvas-charts U3, Step 6 (BR1.5, BR1.8, BR2.1, BR6.1; NFR7.2, NFR7.4, NFR7.6, NFR8.5): the hourly price pass
 * with a fake store and the injectable clock. The hours go oldest first, each in its own transaction with the lock wait
 * of 1 s; the budget of 4 minutes stops a new hour and a new purge batch without a failure; a failed hour stops the later
 * ones, the purge runs anyway and the pass never throws; a lock held elsewhere skips it; the gauge of the age of L is
 * updated after every pass; and the P&L pass of the scheduler runs even when this one fails.
 */
class HourlyPricePassTest {

    private static final Instant NOW = Instant.parse("2026-12-10T14:20:00Z");

    private final MutableClock clock = new MutableClock(NOW);
    private final InMemoryLockProvider lockProvider = new InMemoryLockProvider();
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private FakeStore store;
    private LatestPriceHourTracker tracker;
    private HourlyPricePass pass;

    @BeforeEach
    void setUp() {
        store = new FakeStore(clock);
        tracker = new LatestPriceHourTracker(meters, clock);
        pass = new HourlyPricePass(
                store, new NoTransactions(), new DefaultLockingTaskExecutor(lockProvider), tracker, clock);
    }

    private static Instant at(String time) {
        return Instant.parse("2026-12-10T" + time + "Z");
    }

    @Test
    void theMissingHoursAreWrittenOldestFirstEachWithTheLockWaitAndTheCountsAdded() {
        store.latest = Optional.of(at("10:00:00"));

        PassOutcome outcome = pass.run(NOW);

        assertThat(store.writtenHours).containsExactly(at("11:00:00"), at("12:00:00"), at("13:00:00"));
        assertThat(store.recordedAt).containsOnly(NOW);
        assertThat(store.lockTimeouts).isEqualTo(3 + 1);
        assertThat(store.sourcesUsed).containsOnly(List.of("sim-a", "sim-b"));
        assertThat(outcome.passName()).isEqualTo("price");
        assertThat(outcome.knownWritten()).isEqualTo(3 * 2);
        assertThat(outcome.unknownWritten()).isEqualTo(3);
        assertThat(outcome.failed()).isFalse();
        assertThat(outcome.skippedLocked()).isFalse();
        assertThat(store.purgeCutoffs).containsExactly(NOW.minus(Duration.ofDays(7)));
    }

    @Test
    void theBudgetStopsNewHoursAndTheRestWaitsForTheNextPassWithoutAFailure() {
        store.latest = Optional.of(at("08:00:00"));
        store.minutesPerHour = 1.5;

        PassOutcome outcome = pass.run(NOW);

        // 14:20, 14:21:30 and 14:23 start an hour; at 14:24:30 the budget of 4 minutes is gone.
        assertThat(store.writtenHours).containsExactly(at("09:00:00"), at("10:00:00"), at("11:00:00"));
        assertThat(store.purgeCutoffs)
                .as("the purge does not start past the budget")
                .isEmpty();
        assertThat(outcome.failed()).isFalse();

        clock.set(at("14:25:00"));
        pass.run(at("14:25:00"));
        assertThat(store.writtenHours).endsWith(at("12:00:00"), at("13:00:00"));
    }

    @Test
    void aFailedHourStopsTheLaterOnesThePurgeRunsAndThePassNeverThrows() {
        store.latest = Optional.of(at("08:00:00"));
        store.failing = Set.of(at("11:00:00"));
        store.oldRows = 25_000;

        PassOutcome outcome = pass.run(NOW);

        assertThat(store.writtenHours).containsExactly(at("09:00:00"), at("10:00:00"));
        assertThat(store.attemptedHours).containsExactly(at("09:00:00"), at("10:00:00"), at("11:00:00"));
        assertThat(outcome.failed()).isTrue();
        assertThat(outcome.purgedRows()).isEqualTo(25_000);
        assertThat(store.purgeBatches).containsExactly(10_000, 10_000, 5_000);
        assertThat(outcome.knownWritten()).isEqualTo(2 * 2);
    }

    @Test
    void aFailedPurgeFailsThePassButKeepsTheHoursWritten() {
        store.latest = Optional.of(at("12:00:00"));
        store.purgeFails = true;

        PassOutcome outcome = pass.run(NOW);

        assertThat(store.writtenHours).containsExactly(at("13:00:00"));
        assertThat(outcome.failed()).isTrue();
        assertThat(outcome.knownWritten()).isEqualTo(2);
    }

    @Test
    void nothingWritableWritesNothingAndStillPurges() {
        store.latest = Optional.of(at("13:00:00"));
        store.oldRows = 3;

        PassOutcome outcome = pass.run(NOW);

        assertThat(store.attemptedHours).isEmpty();
        assertThat(store.sourcesRead).isZero();
        assertThat(outcome.purgedRows()).isEqualTo(3);
        assertThat(outcome.failed()).isFalse();
    }

    @Test
    void aLockHeldByAnotherInstanceSkipsThePassAndTheGaugeIsStillUpdated() {
        store.latest = Optional.of(at("12:00:00"));
        lockProvider.hold(HourlyPricePass.LOCK_NAME);

        PassOutcome outcome = pass.run(NOW);

        assertThat(outcome.skippedLocked()).isTrue();
        assertThat(store.attemptedHours).isEmpty();
        assertThat(tracker.latestHour()).contains(at("12:00:00"));
        assertThat(meters.get(LatestPriceHourTracker.GAUGE).gauge().value())
                .isEqualTo(Duration.between(at("13:00:00"), NOW).getSeconds());
    }

    @Test
    void anUnreadableTableFailsThePassWithoutThrowingAndWithoutAGauge() {
        store.unreadable = true;

        PassOutcome outcome = pass.run(NOW);

        assertThat(outcome.failed()).isTrue();
        assertThat(meters.find(LatestPriceHourTracker.GAUGE).gauge()).isNull();
    }

    @Test
    void theGaugeIsRegisteredOnlyAfterTheFirstKnownLatestHourAndGrowsWithTheClock() {
        store.latest = Optional.empty();
        store.writes = false;
        pass.run(NOW);
        assertThat(meters.find(LatestPriceHourTracker.GAUGE).gauge()).isNull();

        store.latest = Optional.of(at("13:00:00"));
        pass.run(NOW);
        clock.advance(Duration.ofHours(2));

        assertThat(meters.get(LatestPriceHourTracker.GAUGE).gauge().value())
                .isEqualTo(Duration.ofMinutes(20 + 120).toSeconds());
    }

    @Test
    void thePnlPassOfTheSchedulerRunsEvenWhenThePricePassFails() {
        store.unreadable = true;
        List<String> ran = new ArrayList<>();
        SeriesPass pnl = new SeriesPass() {
            @Override
            public String name() {
                return "pnl";
            }

            @Override
            public PassOutcome run(Instant now) {
                ran.add("pnl");
                return new PassOutcome("pnl", now, 0, 1, 0, 0, 0, false, false);
            }
        };
        ChartSeriesScheduler scheduler = new ChartSeriesScheduler(List.of(pnl, pass), meters, clock);

        List<PassOutcome> outcomes = scheduler.runOnce();

        assertThat(ran).containsExactly("pnl");
        assertThat(outcomes).extracting(PassOutcome::result).containsExactly("ok", "failed");
        assertThat(scheduler.passNames()).containsExactly("pnl", "price");
        assertThat(meters.counter("charts.pass.runs", "pass", "price", "result", "failed")
                        .count())
                .isEqualTo(1.0);
    }

    @Test
    void theListAndTheWriteOfTheHourUseTheSameMembershipConstant() throws Exception {
        String listing = java.nio.file.Files.readString(
                java.nio.file.Path.of(
                        "src",
                        "main",
                        "java",
                        "com",
                        "memetrade",
                        "marketdata",
                        "infra",
                        "JdbcMarketListingQuery.java"),
                java.nio.charset.StandardCharsets.UTF_8);

        assertThat(listing)
                .contains("ListingMembership.LIVE_SOURCES")
                .contains("ListingMembership.observedRecently(")
                .doesNotContain("market_observation r join live");
        assertThat(JdbcHourlyPriceStore.WRITE_HOUR_SQL)
                .contains(ListingMembership.LIVE_SOURCES)
                .contains(ListingMembership.observedRecently(""));
    }

    /** A store in memory: two KNOWN and one UNKNOWN point per hour written. */
    static final class FakeStore extends JdbcHourlyPriceStore {
        private final MutableClock clock;
        Optional<Instant> latest = Optional.empty();
        Set<Instant> failing = Set.of();
        boolean purgeFails;
        boolean unreadable;
        boolean writes = true;
        double minutesPerHour;
        int oldRows;
        int lockTimeouts;
        int sourcesRead;
        final List<Instant> attemptedHours = new ArrayList<>();
        final List<Instant> writtenHours = new ArrayList<>();
        final List<Instant> recordedAt = new ArrayList<>();
        final List<List<String>> sourcesUsed = new ArrayList<>();
        final List<Integer> purgeBatches = new ArrayList<>();
        final List<Instant> purgeCutoffs = new ArrayList<>();

        FakeStore(MutableClock clock) {
            super(null);
            this.clock = clock;
        }

        @Override
        public Optional<Instant> latestHour() {
            if (unreadable) {
                throw new org.springframework.dao.DataAccessResourceFailureException("test");
            }
            return latest;
        }

        @Override
        public List<String> enabledSources() {
            sourcesRead++;
            return List.of("sim-a", "sim-b");
        }

        @Override
        public Written writeHour(Instant hourStart, Instant now, List<String> enabledSources) {
            attemptedHours.add(hourStart);
            clock.advance(Duration.ofMillis((long) (minutesPerHour * 60_000)));
            if (failing.contains(hourStart)) {
                throw new org.springframework.dao.QueryTimeoutException("test");
            }
            writtenHours.add(hourStart);
            recordedAt.add(now);
            sourcesUsed.add(List.copyOf(enabledSources));
            if (writes) {
                latest = Optional.of(hourStart);
            }
            return new Written(2, 1);
        }

        @Override
        public int purgeBefore(Instant cutoff, int batch) {
            if (purgeFails) {
                throw new org.springframework.dao.QueryTimeoutException("test");
            }
            purgeCutoffs.add(cutoff);
            int deleted = Math.min(batch, oldRows);
            oldRows -= deleted;
            purgeBatches.add(deleted);
            return deleted;
        }

        @Override
        public void lockTimeoutOfOneSecond() {
            lockTimeouts++;
        }
    }

    static final class NoTransactions implements PlatformTransactionManager {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // nothing to commit
        }

        @Override
        public void rollback(TransactionStatus status) {
            // nothing to roll back
        }
    }
}
