package com.memetrade.identity.infra;

import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.invite.InviteStorageException;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Erases the e-mail of the invitations that ended, 30 s after the start and every hour, once across instances (ShedLock
 * {@value #LOCK_NAME}), only in the API process and whether the registration is on or off (261229-cadastro-usuario U2
 * BR3.2, RD-2). The use and the revocation erase their own; this one takes the invitations that expired and whatever
 * was left behind. The 24 hours of the declaration are the promised ceiling, not a wait. The invitation stays.
 *
 * <p>The instant is read from the injectable clock at the start of the round. Each batch of at most
 * {@value #BATCH_SIZE} is its own transaction; a failure ends the round, keeps the batches done and waits for the next
 * hour. The log carries counts only, never an e-mail or an identifier.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class InviteEmailPurgeJob {

    public static final String LOCK_NAME = "inviteEmailPurge";

    static final int BATCH_SIZE = 500;
    static final Duration LOCK_AT_MOST_FOR = Duration.ofMinutes(10);

    private static final Logger log = LoggerFactory.getLogger(InviteEmailPurgeJob.class);

    private final InviteRepository invites;
    private final LockingTaskExecutor locks;
    private final InviteEmailPurgeMetrics metrics;
    private final Clock clock;

    public InviteEmailPurgeJob(
            InviteRepository invites, LockingTaskExecutor locks, InviteEmailPurgeMetrics metrics, Clock clock) {
        this.invites = invites;
        this.locks = locks;
        this.metrics = metrics;
        this.clock = clock;
    }

    /**
     * One round of the purge.
     *
     * @param ran false when another instance held the round
     * @param succeeded false when the round failed (the batches done stay erased)
     */
    public record Round(boolean ran, boolean succeeded, long erased, int batches) {}

    @Scheduled(initialDelayString = "PT30S", fixedRateString = "${memetrade.identity.purge.invite-email-interval}")
    public void scheduled() {
        runOnce();
    }

    public Round runOnce() {
        return CorrelationId.withNew(() -> {
            LockConfiguration lock = new LockConfiguration(clock.instant(), LOCK_NAME, LOCK_AT_MOST_FOR, Duration.ZERO);
            try {
                LockingTaskExecutor.TaskResult<Round> result = locks.executeWithLock(this::round, lock);
                if (!result.wasExecuted()) {
                    log.info("Invite e-mail purge skipped: another instance holds the round");
                    return new Round(false, false, 0, 0);
                }
                return result.getResult();
            } catch (RuntimeException | Error unexpected) {
                throw unexpected;
            } catch (Throwable checked) {
                throw new IllegalStateException("The purge of the e-mails of the invitations failed", checked);
            }
        });
    }

    private Round round() {
        long startedNanos = System.nanoTime();
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        long erased = 0;
        int batches = 0;
        try {
            int batch;
            do {
                batch = invites.eraseEmailOfClosedInvites(now, BATCH_SIZE);
                batches++;
                erased += batch;
                metrics.batchErased(batch);
            } while (batch == BATCH_SIZE);
        } catch (InviteStorageException failure) {
            metrics.failed();
            log.error(
                    "Invite e-mail purge failed: sqlState={}, erasedBeforeFailure={}, batches={}, durationMs={}",
                    failure.sqlState(),
                    erased,
                    batches,
                    millisSince(startedNanos));
            return new Round(true, false, erased, batches);
        }
        metrics.succeeded();
        log.info(
                "Invite e-mail purge finished: erased={}, batches={}, durationMs={}",
                erased,
                batches,
                millisSince(startedNanos));
        return new Round(true, true, erased, batches);
    }

    private static long millisSince(long startedNanos) {
        return Duration.ofNanos(System.nanoTime() - startedNanos).toMillis();
    }
}
