package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.waitlist.domain.InviteRequest;
import com.memetrade.waitlist.domain.WaitlistStorageException;
import com.memetrade.waitlist.domain.WaitlistStore;
import com.memetrade.waitlist.infra.WaitlistProperties;
import com.memetrade.waitlist.infra.WaitlistPurgeJob;
import com.memetrade.waitlist.infra.WaitlistPurgeMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261221-site-comercial U1, Step 6, written before the code (BR3.1, BR3.2; NFR8.5, NFR8.6; PD-3, RD-4): the purge on
 * PostgreSQL, with the controlled clock.
 */
class WaitlistPurgeIT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2027-02-01T00:00:00Z");
    private static final Instant EXPIRED = NOW.minus(Duration.ofDays(90));

    @Autowired
    private WaitlistPurgeJob job;

    @Autowired
    private WaitlistStore store;

    @Autowired
    private LockingTaskExecutor locks;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void emptyListAtAKnownInstant() {
        WaitlistTables.clear();
        clock.set(NOW);
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void aRequestLeavesWhenItCompletesNinetyDaysAndNotOneMinuteBefore() {
        UUID younger = WaitlistTables.insert(jdbc, "younger@example.com", EXPIRED.plus(Duration.ofMinutes(1)));
        UUID exact = WaitlistTables.insert(jdbc, "exact@example.com", EXPIRED);
        UUID older = WaitlistTables.insert(jdbc, "older@example.com", EXPIRED.minus(Duration.ofMinutes(1)));

        WaitlistPurgeJob.Round round = job.runOnce();

        assertThat(round.succeeded()).isTrue();
        assertThat(round.deleted()).isEqualTo(2);
        assertThat(WaitlistTables.exists(jdbc, younger)).isTrue();
        assertThat(WaitlistTables.exists(jdbc, exact)).isFalse();
        assertThat(WaitlistTables.exists(jdbc, older)).isFalse();
    }

    /** The second batch fails: the 500 of the first stay deleted, and the next round takes the rest. */
    @Test
    void eachBatchIsItsOwnTransaction() {
        WaitlistTables.insertMany(jdbc, "batch", 1_200, EXPIRED);
        AtomicInteger calls = new AtomicInteger();
        WaitlistPurgeJob failing = jobWith(new WaitlistStore() {
            @Override
            public boolean save(InviteRequest request, Instant expiredAt) {
                return store.save(request, expiredAt);
            }

            @Override
            public int deleteExpired(Instant expiredAt, int limit) {
                if (calls.incrementAndGet() == 2) {
                    throw new WaitlistStorageException("57014");
                }
                return store.deleteExpired(expiredAt, limit);
            }
        });

        WaitlistPurgeJob.Round failed = failing.runOnce();

        assertThat(failed.succeeded()).isFalse();
        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(700);
        WaitlistPurgeJob.Round next = job.runOnce();
        assertThat(next.deleted()).isEqualTo(700);
        assertThat(next.batches()).isEqualTo(2);
        assertThat(WaitlistTables.requests(jdbc)).isZero();
    }

    @Test
    @SuppressWarnings("unchecked")
    void twoRoundsAtTheSameTimeDeleteEachRequestOnce() {
        WaitlistTables.insertMany(jdbc, "twice", 900, EXPIRED);
        Callable<WaitlistPurgeJob.Round> round = () -> jobWith(store).runOnce();

        List<Concurrently.Outcome<WaitlistPurgeJob.Round>> outcomes = Concurrently.run(round, round);

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(outcomes.stream()
                        .mapToLong(outcome -> outcome.value().deleted())
                        .filter(deleted -> deleted > 0))
                .containsExactly(900L);
        assertThat(WaitlistTables.requests(jdbc)).isZero();
    }

    /** PD-3: an administrator who is issuing the invite of an expired request does not make the purge wait. */
    @Test
    void aRequestHeldByAnotherTransactionIsSkippedAndTakenByTheNextRound() {
        UUID held = WaitlistTables.insert(jdbc, "held@example.com", EXPIRED);
        WaitlistTables.insert(jdbc, "free@example.com", EXPIRED);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.sql("select request_id from waitlist_request where request_id = :id for update")
                    .param("id", held)
                    .query(UUID.class)
                    .single();
            List<Concurrently.Outcome<WaitlistPurgeJob.Round>> outcome = Concurrently.run(job::runOnce);
            assertThat(outcome.getFirst().value().deleted()).isEqualTo(1);
        });

        assertThat(WaitlistTables.exists(jdbc, held)).isTrue();
        assertThat(job.runOnce().deleted()).isEqualTo(1);
    }

    /** RD-4: turning the route off never keeps a request beyond its term. */
    @Test
    void itPurgesWithTheRouteOnAndOff() {
        for (boolean enabled : new boolean[] {true, false}) {
            WaitlistTables.insert(jdbc, "switch@example.com", EXPIRED);

            WaitlistPurgeJob.Round round = jobWith(store, new WaitlistProperties(enabled, null, null, null, null))
                    .runOnce();

            assertThat(round.deleted()).as("route on: %s", enabled).isEqualTo(1);
        }
    }

    private WaitlistPurgeJob jobWith(WaitlistStore other) {
        return jobWith(other, WaitlistProperties.defaults());
    }

    private WaitlistPurgeJob jobWith(WaitlistStore other, WaitlistProperties properties) {
        return new WaitlistPurgeJob(
                other, locks, new WaitlistPurgeMetrics(new SimpleMeterRegistry(), clock), properties, clock);
    }
}
