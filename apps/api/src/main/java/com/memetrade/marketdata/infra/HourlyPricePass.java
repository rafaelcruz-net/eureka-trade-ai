package com.memetrade.marketdata.infra;

import com.memetrade.marketdata.domain.HourlyPriceRules;
import com.memetrade.marketdata.domain.PassBudget;
import com.memetrade.marketdata.infra.JdbcHourlyPriceStore.Written;
import com.memetrade.shared.scheduling.PassOutcome;
import com.memetrade.shared.scheduling.SeriesPass;
import com.memetrade.shared.web.CorrelationId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261211-canvas-charts U3, C5 (F1; BR1.1 to BR1.8, BR2.1, BR6.1; NFR7.1 to NFR7.9, NFR8.1 to NFR8.9): the hourly price
 * pass, the second {@link SeriesPass} of the scheduler (after the P&L PAPER history), only in the worker. Single run
 * across instances (ShedLock {@value #LOCK_NAME}, at most 4 min 30 s so it is free before the next pass). One single
 * {@code now} computes everything:
 *
 * <ol>
 *   <li>{@code L}, the latest hour of the table, and the writable hours ({@link HourlyPriceRules#writableHours}): from
 *       {@code max(L + 1 h, C - 23 h)} up to the last hour with {@code H + 1 h 5 min <= now}, oldest first;
 *   <li>the sources enabled now, read once; then each hour in its own short transaction ({@code REQUIRES_NEW},
 *       {@code READ COMMITTED}, lock wait of 1 s), one statement for every token of the list, a whole hour or nothing;
 *   <li>before each hour and each purge batch, the budget of 4 minutes ({@link PassBudget}): past it nothing new starts
 *       and the rest goes to the next pass in the same order, without a failure ({@code charts_price_pass_deferred});
 *   <li>a failed hour rolls back only that hour and stops the later ones in this pass (they wait, to keep the order);
 *   <li>then, even after a failure, the purge of the points older than 7 days in batches of {@value #PURGE_BATCH}, one
 *       transaction per batch.
 * </ol>
 *
 * It never throws to the scheduler: any failure is {@code failed=true}, logged with the name of the pass and the class of
 * the exception, never a token nor a value. It reads only the stored samples, never a market source (BR1.7). At the end
 * of every pass, a skipped one included, it updates the gauge of the age of {@code L}.
 */
@Component
@Order(2)
public class HourlyPricePass implements SeriesPass {

    private static final Logger log = LoggerFactory.getLogger(HourlyPricePass.class);

    public static final String NAME = "price";
    public static final String LOCK_NAME = "charts_price_pass";
    public static final Duration LOCK_AT_MOST_FOR = Duration.ofMinutes(4).plusSeconds(30);
    static final Duration LOCK_AT_LEAST_FOR = Duration.ofSeconds(30);
    static final int PURGE_BATCH = 10_000;

    private final JdbcHourlyPriceStore store;
    private final TransactionTemplate writes;
    private final LockingTaskExecutor locks;
    private final LatestPriceHourTracker tracker;
    private final Clock clock;

    public HourlyPricePass(
            JdbcHourlyPriceStore store,
            PlatformTransactionManager transactions,
            LockingTaskExecutor locks,
            LatestPriceHourTracker tracker,
            Clock clock) {
        this.store = store;
        this.writes = new TransactionTemplate(transactions);
        this.writes.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.writes.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.locks = locks;
        this.tracker = tracker;
        this.clock = clock;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public PassOutcome run(Instant now) {
        Instant started = clock.instant();
        LockConfiguration lock = new LockConfiguration(now, LOCK_NAME, LOCK_AT_MOST_FOR, LOCK_AT_LEAST_FOR);
        PassOutcome outcome;
        try {
            LockingTaskExecutor.TaskResult<PassOutcome> result = locks.executeWithLock(() -> pass(now), lock);
            outcome = result.wasExecuted() ? result.getResult() : PassOutcome.skipped(NAME, now);
        } catch (Throwable failure) {
            log.error(
                    "event=charts_pass_failed pass={} exceptionClass={}",
                    NAME,
                    failure.getClass().getSimpleName());
            outcome = PassOutcome.failure(NAME, now, elapsed(started).toMillis());
        }
        refreshLatestHour();
        return outcome;
    }

    private PassOutcome pass(Instant now) {
        Instant started = clock.instant();
        PassBudget budget = PassBudget.startingAt(now);
        Work work = new Work();
        List<Instant> hours = HourlyPriceRules.writableHours(now, store.latestHour());
        if (!hours.isEmpty()) {
            write(hours, now, budget, work);
        }
        purge(HourlyPriceRules.purgeCutoff(now), budget, work);
        report(work);
        return new PassOutcome(
                NAME, now, elapsed(started).toMillis(), work.known, work.unknown, work.purged, 0, false, work.failed);
    }

    /** BR1.5, BR1.8, NFR7.4: the hours in order, each in its own transaction, until a failure or the budget. */
    private void write(List<Instant> hours, Instant now, PassBudget budget, Work work) {
        List<String> sources = store.enabledSources();
        for (int index = 0; index < hours.size(); index++) {
            Instant before = clock.instant();
            if (!budget.allowsStartAt(before)) {
                work.hoursDeferred = hours.size() - index;
                return;
            }
            Instant hour = hours.get(index);
            try {
                Written written = writes.execute(status -> {
                    store.lockTimeoutOfOneSecond();
                    return store.writeHour(hour, now, sources);
                });
                if (written != null) {
                    work.known += written.known();
                    work.unknown += written.unknown();
                }
                work.hoursWritten++;
                work.slowestHourMillis =
                        Math.max(work.slowestHourMillis, elapsed(before).toMillis());
            } catch (RuntimeException failure) {
                work.failed = true;
                log.error(
                        "event=charts_price_hour_failed pass={} exceptionClass={} correlationId={}",
                        NAME,
                        failure.getClass().getSimpleName(),
                        CorrelationId.current());
                return;
            }
        }
    }

    /** BR2.1, NFR7.4: batches of the points older than the cutoff, until a short batch, a failure or the budget. */
    private void purge(Instant cutoff, PassBudget budget, Work work) {
        try {
            while (true) {
                Instant before = clock.instant();
                if (!budget.allowsStartAt(before)) {
                    work.purgeDeferred = true;
                    return;
                }
                Integer deleted = writes.execute(status -> {
                    store.lockTimeoutOfOneSecond();
                    return store.purgeBefore(cutoff, PURGE_BATCH);
                });
                int batch = deleted == null ? 0 : deleted;
                work.purged += batch;
                work.purgeBatches++;
                work.slowestPurgeBatchMillis =
                        Math.max(work.slowestPurgeBatchMillis, elapsed(before).toMillis());
                if (batch < PURGE_BATCH) {
                    return;
                }
            }
        } catch (RuntimeException failure) {
            work.failed = true;
            log.error(
                    "event=charts_price_purge_failed pass={} exceptionClass={} correlationId={}",
                    NAME,
                    failure.getClass().getSimpleName(),
                    CorrelationId.current());
        }
    }

    /** NFR8.8, NFR8.9: the deferred work and the catch-up of more than one step, counts only. */
    private static void report(Work work) {
        if (work.hoursDeferred > 0 || work.purgeDeferred) {
            log.info(
                    "event=charts_price_pass_deferred pass={} hoursDeferred={} purgeDeferred={} correlationId={}",
                    NAME,
                    work.hoursDeferred,
                    work.purgeDeferred,
                    CorrelationId.current());
        }
        if (work.hoursWritten > 1 || work.purgeBatches > 1) {
            log.info(
                    "event=charts_price_pass_catchup pass={} hoursWritten={} slowestHourMillis={} purgeBatches={}"
                            + " slowestPurgeBatchMillis={} correlationId={}",
                    NAME,
                    work.hoursWritten,
                    work.slowestHourMillis,
                    work.purgeBatches,
                    work.slowestPurgeBatchMillis,
                    CorrelationId.current());
        }
    }

    /** NFR8.5: the gauge reads {@code L} after every pass; a failure here never fails the pass. */
    private void refreshLatestHour() {
        Optional<Instant> latest;
        try {
            latest = store.latestHour();
        } catch (RuntimeException failure) {
            log.warn(
                    "event=charts_price_latest_hour_unread pass={} exceptionClass={}",
                    NAME,
                    failure.getClass().getSimpleName());
            return;
        }
        tracker.update(latest);
    }

    private Duration elapsed(Instant started) {
        Duration elapsed = Duration.between(started, clock.instant());
        return elapsed.isNegative() ? Duration.ZERO : elapsed;
    }

    /** What one pass did, for the outcome and the log. */
    private static final class Work {
        int known;
        int unknown;
        int purged;
        int hoursWritten;
        int hoursDeferred;
        long slowestHourMillis;
        int purgeBatches;
        long slowestPurgeBatchMillis;
        boolean purgeDeferred;
        boolean failed;
    }
}
