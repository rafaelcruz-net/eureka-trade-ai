package com.memetrade.waitlist.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.testsupport.InMemoryLockProvider;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.waitlist.domain.InviteRequest;
import com.memetrade.waitlist.domain.WaitlistStorageException;
import com.memetrade.waitlist.domain.WaitlistStore;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 261221-site-comercial U1, Step 6, written before the code (BR3.1, BR3.2; NFR8.5, NFR8.6; RD-4, OD-3): the round of
 * the purge, its batches, its failures and its metrics, without a database.
 */
class WaitlistPurgeJobTest {

    private static final Instant START = Instant.parse("2027-01-10T12:00:00Z");

    private final MutableClock clock = startingClock();
    private final BatchStore store = new BatchStore();
    private final InMemoryLockProvider locks = new InMemoryLockProvider();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final WaitlistPurgeJob job = new WaitlistPurgeJob(
            store,
            new DefaultLockingTaskExecutor(locks),
            new WaitlistPurgeMetrics(registry, clock),
            WaitlistProperties.defaults(),
            clock);

    @Test
    void fullBatchesGoOnAndAShortOneEndsTheRoundWithTheLimitReadAtItsStart() {
        store.batches.addAll(List.of(500, 500, 12));

        WaitlistPurgeJob.Round round = job.runOnce();

        assertThat(round.ran()).isTrue();
        assertThat(round.succeeded()).isTrue();
        assertThat(round.deleted()).isEqualTo(1012);
        assertThat(round.batches()).isEqualTo(3);
        assertThat(store.limits).containsExactly(500, 500, 500);
        // The clock advances one minute per batch in this store; the limit of the round does not.
        assertThat(store.expiredAt).containsOnly(START.minus(Duration.ofDays(90)));
    }

    @Test
    void aFailureInTheSecondBatchEndsTheRoundKeepsTheFirstAndTheNextRoundGoesOn() {
        store.batches.add(500);
        store.failAt = 2;

        WaitlistPurgeJob.Round failed = job.runOnce();

        assertThat(failed.succeeded()).isFalse();
        assertThat(failed.deleted()).isEqualTo(500);
        store.failAt = 0;
        store.batches.add(7);
        assertThat(job.runOnce().deleted()).isEqualTo(7);
        assertThat(registry.get("waitlist_purged_total").counter().count()).isEqualTo(507);
        assertThat(runs("failure")).isEqualTo(1);
        assertThat(runs("success")).isEqualTo(1);
    }

    @Test
    void aRoundHeldByAnotherInstanceDeletesNothingAndCountsNothing() {
        locks.hold("waitlistRequestPurge");
        store.batches.add(3);

        WaitlistPurgeJob.Round round = job.runOnce();

        assertThat(round.ran()).isFalse();
        assertThat(store.limits).isEmpty();
        assertThat(runs("success")).isZero();
        assertThat(runs("failure")).isZero();
    }

    @Test
    void theLastSuccessStartsAtTheStartOfTheProcessAndMovesOnlyOnSuccess() {
        assertThat(lastSuccess()).isEqualTo(START.getEpochSecond());

        clock.set(START.plus(Duration.ofHours(1)));
        store.failAt = 1;
        job.runOnce();
        assertThat(lastSuccess()).isEqualTo(START.getEpochSecond());

        store.failAt = 0;
        clock.set(START.plus(Duration.ofHours(2)));
        job.runOnce();
        assertThat(lastSuccess())
                .isGreaterThanOrEqualTo(START.plus(Duration.ofHours(2)).getEpochSecond());
    }

    @Test
    void itRunsOnlyInTheApiThirtySecondsAfterTheStartAndAtTheIntervalOfTheSettings() throws Exception {
        Scheduled schedule = WaitlistPurgeJob.class.getMethod("scheduled").getAnnotation(Scheduled.class);

        assertThat(WaitlistPurgeJob.class.getAnnotation(ProcessRole.class).value())
                .isEqualTo(ProcessRole.Kind.API);
        assertThat(schedule.initialDelayString()).isEqualTo("PT30S");
        assertThat(schedule.fixedRateString()).startsWith("${memetrade.waitlist.purge-interval");
    }

    private double runs(String result) {
        return registry.get("waitlist_purge_runs_total")
                .tag("result", result)
                .counter()
                .count();
    }

    private double lastSuccess() {
        return registry.get("waitlist_purge_last_success_seconds").gauge().value();
    }

    private static MutableClock startingClock() {
        MutableClock clock = new MutableClock();
        clock.set(START);
        return clock;
    }

    /** Answers the sizes of {@link #batches} in order, then 0; the clock moves one minute per batch. */
    private final class BatchStore implements WaitlistStore {
        private final Deque<Integer> batches = new ArrayDeque<>();
        private final List<Integer> limits = new ArrayList<>();
        private final List<Instant> expiredAt = new ArrayList<>();
        private int failAt;
        private int calls;

        @Override
        public boolean save(InviteRequest request, Instant expired) {
            throw new UnsupportedOperationException("the purge never writes a request");
        }

        @Override
        public int deleteExpired(Instant expired, int limit) {
            calls++;
            if (failAt != 0 && calls == failAt) {
                throw new WaitlistStorageException("57014");
            }
            limits.add(limit);
            expiredAt.add(expired);
            clock.advance(Duration.ofMinutes(1));
            Integer size = batches.poll();
            return size == null ? 0 : size;
        }
    }
}
