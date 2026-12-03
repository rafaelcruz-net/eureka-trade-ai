package com.memetrade.decision.infra;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The purge {@value #PURGE_ID} of the decision module (261201-bot-delete-discovery U1, BR2.5; security-design.md SD-2):
 * every day, with the daily purge of the worker, the cycle selection records older than {@value #RETENTION_DAYS} days
 * are deleted in batches of {@value #BATCH}, each one its own short statement, until a batch is not full. Once across
 * instances (ShedLock {@value #LOCK_NAME}); a repeated round deletes nothing more. The only caller of
 * {@link CycleSelectionRecordRepository#purgeOlderThan}; the log carries the total only.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class CycleSelectionPurgeJob {

    public static final String PURGE_ID = "cycleSelectionPurge";
    public static final int RETENTION_DAYS = 30;
    static final int BATCH = 1_000;
    static final String LOCK_NAME = "decision-cycle-selection-purge";

    private static final Logger log = LoggerFactory.getLogger(CycleSelectionPurgeJob.class);

    private final CycleSelectionRecordRepository records;
    private final LockingTaskExecutor shedLock;
    private final Clock clock;

    public CycleSelectionPurgeJob(CycleSelectionRecordRepository records, LockingTaskExecutor shedLock, Clock clock) {
        this.records = records;
        this.shedLock = shedLock;
        this.clock = clock;
    }

    /** @param ran false when another instance held the lock; {@code deleted} is then 0 */
    public record Round(boolean ran, long deleted) {}

    public Round runOnce() {
        return CorrelationId.withNew(() -> {
            LockConfiguration lock =
                    new LockConfiguration(clock.instant(), LOCK_NAME, Duration.ofMinutes(30), Duration.ZERO);
            try {
                LockingTaskExecutor.TaskResult<Round> result = shedLock.executeWithLock(this::round, lock);
                return result.wasExecuted() ? result.getResult() : new Round(false, 0);
            } catch (RuntimeException | Error unexpected) {
                throw unexpected;
            } catch (Throwable checked) {
                throw new IllegalStateException("The cycle selection purge failed with a checked exception", checked);
            }
        });
    }

    private Round round() {
        Instant cutoff = clock.instant().minus(Duration.ofDays(RETENTION_DAYS));
        long deleted = 0;
        while (true) {
            int batch = records.purgeOlderThan(cutoff, BATCH);
            deleted += batch;
            if (batch < BATCH) {
                break;
            }
        }
        log.info("Cycle selection purge: cutoff={}, records={}", cutoff, deleted);
        return new Round(true, deleted);
    }
}
