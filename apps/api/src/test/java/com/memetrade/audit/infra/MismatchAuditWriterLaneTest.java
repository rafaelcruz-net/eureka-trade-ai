package com.memetrade.audit.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.RateLimitedAuditPublisher;
import com.memetrade.audit.api.RateLimitedAuditPublisher.Lane;
import com.memetrade.audit.api.RateLimitedAuditPublisher.Outcome;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2, Step 8 (scalability-design.md NFR4.8): the lane {@code REFUSAL} of the bounded audit
 * holds at most one connection at a time and gives up with {@code DeadlinePassed} when it cannot enter before the
 * deadline; the lane {@code RECONCILIATION} (the 3-argument method) never waits behind it. The pool is a double whose
 * transaction blocks until the test lets it go; no database.
 */
class MismatchAuditWriterLaneTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");

    private final MismatchAuditDataSource pool = mock(MismatchAuditDataSource.class);
    private final TransactionTemplate template = mock(TransactionTemplate.class);
    private final CountDownLatch release = new CountDownLatch(1);
    private final CountDownLatch entered = new CountDownLatch(1);
    private final AtomicInteger inside = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();
    private MismatchAuditWriter writer;

    @BeforeEach
    void blockingPool() {
        when(pool.transactions()).thenReturn(template);
        when(template.execute(any())).thenAnswer(call -> {
            peak.accumulateAndGet(inside.incrementAndGet(), Math::max);
            entered.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
            } finally {
                inside.decrementAndGet();
            }
            return Outcome.WRITTEN;
        });
        writer = new MismatchAuditWriter(pool, Clock.fixed(NOW, ZoneOffset.UTC), new SimpleMeterRegistry());
    }

    @AfterEach
    void letGo() {
        release.countDown();
    }

    @Test
    void aSecondRefusalWaitsForTheLaneAndGivesUpAtItsDeadline() throws Exception {
        CompletableFuture<Outcome> first = CompletableFuture.supplyAsync(
                () -> writer.publishOncePerHour(command(), FP, NOW.plusSeconds(5), Lane.REFUSAL));
        assertThat(entered.await(2, TimeUnit.SECONDS)).isTrue();

        long start = System.nanoTime();
        assertThatThrownBy(() -> writer.publishOncePerHour(command(), FP, NOW.plusMillis(150), Lane.REFUSAL))
                .isInstanceOf(RateLimitedAuditPublisher.DeadlinePassed.class);
        long waitedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertThat(waitedMillis).isGreaterThanOrEqualTo(100);
        assertThat(peak).hasValue(1);
        release.countDown();
        assertThat(first.get(2, TimeUnit.SECONDS)).isEqualTo(Outcome.WRITTEN);
        assertThat(writer.freeRefusalPermits()).isEqualTo(1);
        assertThat(writer.peakRefusalWriters()).isEqualTo(1);
    }

    @Test
    void theReconciliationNeverWaitsBehindARefusal() throws Exception {
        CompletableFuture.runAsync(() -> writer.publishOncePerHour(command(), FP, NOW.plusSeconds(5), Lane.REFUSAL));
        assertThat(entered.await(2, TimeUnit.SECONDS)).isTrue();

        CompletableFuture<Outcome> reconciliation =
                CompletableFuture.supplyAsync(() -> writer.publishOncePerHour(command(), FP, NOW.plusMillis(150)));
        // The reconciliation enters the pool while the refusal still holds its lane: two writers inside at once.
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (inside.get() < 2 && System.nanoTime() < until) {
            Thread.onSpinWait();
        }
        assertThat(inside.get()).isEqualTo(2);
        release.countDown();
        assertThat(reconciliation.get(2, TimeUnit.SECONDS)).isEqualTo(Outcome.WRITTEN);
    }

    @Test
    void aDeadlineAlreadyPassedNeverTouchesThePool() {
        assertThatThrownBy(() -> writer.publishOncePerHour(command(), FP, NOW, Lane.REFUSAL))
                .isInstanceOf(RateLimitedAuditPublisher.DeadlinePassed.class);
        verify(template, never()).execute(any());
        assertThat(writer.freeRefusalPermits()).isEqualTo(1);
    }

    @Test
    void theLaneIsReleasedWhenTheWriteFails() {
        when(template.execute(any())).thenThrow(new IllegalStateException("database down"));

        assertThatThrownBy(() -> writer.publishOncePerHour(command(), FP, NOW.plusSeconds(1), Lane.REFUSAL))
                .isInstanceOf(IllegalStateException.class);

        assertThat(writer.freeRefusalPermits()).isEqualTo(1);
    }

    @Test
    void theThreeArgumentMethodIsTheReconciliationLaneAndTakesNoPermit() throws Exception {
        CompletableFuture<Outcome> write =
                CompletableFuture.supplyAsync(() -> writer.publishOncePerHour(command(), FP, NOW.plusSeconds(5)));
        assertThat(entered.await(2, TimeUnit.SECONDS)).isTrue();

        assertThat(writer.freeRefusalPermits()).isEqualTo(1);
        release.countDown();
        assertThat(write.get(2, TimeUnit.SECONDS)).isEqualTo(Outcome.WRITTEN);
    }

    private static final String FP = "a".repeat(64);

    private static AuditEventCommand command() {
        return AuditEventCommand.person(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "BOT_DELETE_REFUSED",
                "bot:" + UUID.randomUUID(),
                UUID.randomUUID().toString(),
                NOW,
                Map.of("reason", "STATE_ACTIVE", "fingerprint", FP));
    }
}
