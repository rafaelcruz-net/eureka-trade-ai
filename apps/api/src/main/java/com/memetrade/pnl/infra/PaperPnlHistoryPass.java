package com.memetrade.pnl.infra;

import com.memetrade.pnl.api.AccountRef;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.application.PaperTotalAt;
import com.memetrade.pnl.domain.PnlCalculator.Amount;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.shared.scheduling.PassOutcome;
import com.memetrade.shared.scheduling.SeriesPass;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
 * 261211-canvas-charts U1 (F1; BR1.1 to BR1.7, BR3.1, BR3.2, BR4.2; ADR-001, ADR-007; NFR5.2, NFR5.4, NFR5.5, NFR7.2 to
 * NFR7.6): the hourly pass of the snapshots of the P&L PAPER, the first {@link SeriesPass} of the scheduler. Single run
 * across instances (ShedLock {@value #LOCK_NAME}, at most 4 min 30 s so it is free before the next pass).
 *
 * <ul>
 *   <li>the target hour hh is the whole hour of {@code now}; from hh:00 to hh:14:59 only a KNOWN total is written; the
 *       first pass from hh:15:00 to hh:19:59 is the final attempt and writes UNKNOWN(PRICE_UNKNOWN) when the total is
 *       still unknown; from hh:20 the hour is not written any more (it is read as NOT_RECORDED);
 *   <li>the accounts come in pages of {@value #PAGE} from {@link BotDirectory#accountsWithPaperBots}, which leaves out
 *       the anonymized ones; an account that already has the hour is not computed again;
 *   <li>the total of each account is read by {@link PaperTotalAt} in its own read-only transaction; the snapshot is
 *       written after it, in a new short transaction with a lock wait of 1 s, never replacing one;
 *   <li>the failure of one account is logged and counted, and the pass goes on; the failure of the query of the accounts
 *       fails the pass, which never throws to the scheduler;
 *   <li>then the snapshots older than 31 days are deleted in batches of {@value #PURGE_BATCH}, one transaction per batch,
 *       until the pass reaches 4 minutes.
 * </ul>
 *
 * Logs carry the internal identifier of an account and counts only, never personal data.
 */
@Component
@Order(1)
public class PaperPnlHistoryPass implements SeriesPass {

    private static final Logger log = LoggerFactory.getLogger(PaperPnlHistoryPass.class);

    public static final String NAME = "pnl";
    public static final String LOCK_NAME = "charts_pnl_pass";
    public static final Duration LOCK_AT_MOST_FOR = Duration.ofMinutes(4).plusSeconds(30);
    static final Duration LOCK_AT_LEAST_FOR = Duration.ofSeconds(30);
    static final int PAGE = 200;
    static final int PURGE_BATCH = 10_000;
    /** BR3.1, BR4.3: the snapshots older than 31 days are deleted (PAPER_HISTORY of the retention catalog). */
    public static final Duration RETENTION = Duration.ofDays(31);

    /** J7: the id of the purge of the snapshots, declared by {@link PnlRetentionDeclarationConfig}. */
    public static final String PURGE_ID = "pnlSnapshotPurge";

    static final Duration PURGE_DEADLINE = Duration.ofMinutes(4);
    static final Duration FINAL_ATTEMPT_FROM = Duration.ofMinutes(15);
    static final Duration WRITE_UNTIL = Duration.ofMinutes(20);

    private final BotDirectory directory;
    private final PaperTotalAt totals;
    private final JdbcPnlSnapshotStore store;
    private final TransactionTemplate writes;
    private final LockingTaskExecutor locks;
    private final Clock clock;

    public PaperPnlHistoryPass(
            BotDirectory directory,
            PaperTotalAt totals,
            JdbcPnlSnapshotStore store,
            PlatformTransactionManager transactions,
            LockingTaskExecutor locks,
            Clock clock) {
        this.directory = directory;
        this.totals = totals;
        this.store = store;
        this.writes = new TransactionTemplate(transactions);
        this.writes.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.locks = locks;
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
        try {
            LockingTaskExecutor.TaskResult<PassOutcome> result = locks.executeWithLock(() -> pass(now), lock);
            return result.wasExecuted() ? result.getResult() : PassOutcome.skipped(NAME, now);
        } catch (RuntimeException | Error failure) {
            log.error(
                    "event=charts_pass_failed pass={} exceptionClass={}",
                    NAME,
                    failure.getClass().getSimpleName());
            return PassOutcome.failure(NAME, now, elapsed(started).toMillis());
        } catch (Throwable checked) {
            log.error(
                    "event=charts_pass_failed pass={} exceptionClass={}",
                    NAME,
                    checked.getClass().getSimpleName());
            return PassOutcome.failure(NAME, now, elapsed(started).toMillis());
        }
    }

    private PassOutcome pass(Instant now) {
        Instant started = clock.instant();
        Instant hour = now.truncatedTo(ChronoUnit.HOURS);
        Duration intoTheHour = Duration.between(hour, now);
        Counts counts = new Counts();
        if (intoTheHour.compareTo(WRITE_UNTIL) < 0) {
            boolean finalAttempt = intoTheHour.compareTo(FINAL_ATTEMPT_FROM) >= 0;
            Optional<AccountRef> after = Optional.empty();
            List<AccountRef> page;
            do {
                page = directory.accountsWithPaperBots(PAGE, after);
                for (AccountRef account : page) {
                    snapshot(account, hour, now, finalAttempt, counts);
                }
                after = page.isEmpty() ? after : Optional.of(page.getLast());
            } while (page.size() == PAGE);
        }
        int purged = purge(now.minus(RETENTION), started);
        return new PassOutcome(
                NAME,
                now,
                elapsed(started).toMillis(),
                counts.known,
                counts.unknown,
                purged,
                counts.failures,
                false,
                false);
    }

    /** BR1.2, BR1.3, BR3.2: the snapshot of one account, in its own transactions; a failure is counted, never thrown. */
    private void snapshot(AccountRef account, Instant hour, Instant now, boolean finalAttempt, Counts counts) {
        try {
            if (store.hasSnapshot(account.tenantId(), account.userId(), hour)) {
                return;
            }
            Amount total = totals.totalAt(account, now);
            SeriesValue value;
            if (total instanceof Amount.Known known) {
                value = new SeriesValue.Known(known.value());
            } else if (finalAttempt) {
                value = new SeriesValue.Unknown(SeriesValue.UnknownReason.PRICE_UNKNOWN);
            } else {
                return;
            }
            PnlSnapshot snapshot = new PnlSnapshot(account.tenantId(), account.userId(), hour, value, now);
            Boolean written = writes.execute(status -> {
                store.lockTimeoutOfOneSecond();
                return store.write(snapshot);
            });
            if (Boolean.TRUE.equals(written)) {
                if (value instanceof SeriesValue.Known) {
                    counts.known++;
                } else {
                    counts.unknown++;
                }
            }
        } catch (RuntimeException failure) {
            counts.failures++;
            log.warn(
                    "event=charts_pass_account_failed pass={} userId={} exceptionClass={}",
                    NAME,
                    account.userId(),
                    failure.getClass().getSimpleName());
        }
    }

    /** BR3.1: batches of the hours older than the cutoff, until a batch is short or the pass reaches 4 minutes. */
    private int purge(Instant cutoff, Instant started) {
        int purged = 0;
        while (elapsed(started).compareTo(PURGE_DEADLINE) < 0) {
            Integer deleted = writes.execute(status -> store.purgeBefore(cutoff, PURGE_BATCH));
            int batch = deleted == null ? 0 : deleted;
            purged += batch;
            if (batch < PURGE_BATCH) {
                break;
            }
        }
        return purged;
    }

    private Duration elapsed(Instant started) {
        Duration elapsed = Duration.between(started, clock.instant());
        return elapsed.isNegative() ? Duration.ZERO : elapsed;
    }

    private static final class Counts {
        int known;
        int unknown;
        int failures;
    }
}
