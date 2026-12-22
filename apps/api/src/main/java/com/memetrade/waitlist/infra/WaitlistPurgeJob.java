package com.memetrade.waitlist.infra;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.waitlist.domain.WaitlistStorageException;
import com.memetrade.waitlist.domain.WaitlistStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Deletes the requests for an invite that completed their term, 90 days by default (BR3.1, BR3.2, RD-4), 30 s after the
 * start and every hour, once across instances (ShedLock {@value #LOCK_NAME}), only in the API process and whether the
 * route is on or off.
 *
 * <p>The limit is read from the injectable clock at the start of the round. Each batch of at most {@value #BATCH_SIZE}
 * is its own transaction; a failure ends the round, keeps the batches done and waits for the next hour. The log carries
 * counts only, never an e-mail or an identifier.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistPurgeJob {

    public static final String LOCK_NAME = "waitlistRequestPurge";

    static final int BATCH_SIZE = 500;
    static final Duration LOCK_AT_MOST_FOR = Duration.ofMinutes(10);

    private static final Logger log = LoggerFactory.getLogger(WaitlistPurgeJob.class);

    private final WaitlistStore store;
    private final LockingTaskExecutor locks;
    private final WaitlistPurgeMetrics metrics;
    private final Duration retention;
    private final Clock clock;

    public WaitlistPurgeJob(
            WaitlistStore store,
            LockingTaskExecutor locks,
            WaitlistPurgeMetrics metrics,
            WaitlistProperties properties,
            Clock clock) {
        this.store = store;
        this.locks = locks;
        this.metrics = metrics;
        this.retention = properties.retention();
        this.clock = clock;
    }

    /**
     * One round of the purge.
     *
     * @param ran false when another instance held the round
     * @param succeeded false when the round failed (the batches done stay deleted)
     */
    public record Round(boolean ran, boolean succeeded, long deleted, int batches) {}

    @Scheduled(initialDelayString = "PT30S", fixedRateString = "${memetrade.waitlist.purge-interval}")
    public void scheduled() {
        runOnce();
    }

    public Round runOnce() {
        return CorrelationId.withNew(() -> {
            LockConfiguration lock = new LockConfiguration(clock.instant(), LOCK_NAME, LOCK_AT_MOST_FOR, Duration.ZERO);
            try {
                LockingTaskExecutor.TaskResult<Round> result = locks.executeWithLock(this::round, lock);
                if (!result.wasExecuted()) {
                    log.info("Waitlist purge skipped: another instance holds the round");
                    return new Round(false, false, 0, 0);
                }
                return result.getResult();
            } catch (RuntimeException | Error unexpected) {
                throw unexpected;
            } catch (Throwable checked) {
                throw new IllegalStateException("The waitlist purge failed", checked);
            }
        });
    }

    private Round round() {
        long startedNanos = System.nanoTime();
        Instant expiredAt = clock.instant().minus(retention);
        long deleted = 0;
        int batches = 0;
        try {
            int batch;
            do {
                batch = store.deleteExpired(expiredAt, BATCH_SIZE);
                batches++;
                deleted += batch;
                metrics.batchDeleted(batch);
            } while (batch == BATCH_SIZE);
        } catch (WaitlistStorageException failure) {
            metrics.failed();
            log.error(
                    "Waitlist purge failed: sqlState={}, deletedBeforeFailure={}, batches={}, durationMs={}",
                    failure.sqlState(),
                    deleted,
                    batches,
                    millisSince(startedNanos));
            return new Round(true, false, deleted, batches);
        }
        metrics.succeeded();
        log.info(
                "Waitlist purge finished: deleted={}, batches={}, durationMs={}",
                deleted,
                batches,
                millisSince(startedNanos));
        return new Round(true, true, deleted, batches);
    }

    private static long millisSince(long startedNanos) {
        return Duration.ofNanos(System.nanoTime() - startedNanos).toMillis();
    }
}
