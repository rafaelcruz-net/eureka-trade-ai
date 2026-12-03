package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.RateLimitedAuditPublisher;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

/**
 * 261201-bot-delete-discovery U2, Step 9 (security-design.md SD-3; NFR3.7, NFR3.8, NFR3.9): the limited audit of the
 * refusals of the deletion runs out of the request thread, in the lane {@code REFUSAL}; a full queue, a task that waited
 * more than 1 s and a failed write lose the event and are counted, never thrown at the caller; the MDC of the request
 * travels to the task; the details carry only ids, market, state, reason, path and fingerprint.
 */
class DeletionAuditExecutorTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final Principal PERSON = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final BotDeletionMetrics metrics = new BotDeletionMetrics(meters);
    private final List<AuditEventCommand> written = new CopyOnWriteArrayList<>();
    private final List<RateLimitedAuditPublisher.Lane> lanes = new CopyOnWriteArrayList<>();
    private final List<String> correlations = new CopyOnWriteArrayList<>();
    private DeletionAuditExecutor executor;

    @AfterEach
    void stop() {
        MDC.clear();
        if (executor != null) {
            executor.destroy();
        }
    }

    private RateLimitedAuditPublisher recording() {
        return new RateLimitedAuditPublisher() {
            @Override
            public Outcome publishOncePerHour(AuditEventCommand command, String fingerprint, Instant deadline) {
                throw new AssertionError("the deletion audit always names its lane");
            }

            @Override
            public Outcome publishOncePerHour(
                    AuditEventCommand command, String fingerprint, Instant deadline, Lane lane) {
                written.add(command);
                lanes.add(lane);
                correlations.add(String.valueOf(MDC.get("correlationId")));
                return Outcome.WRITTEN;
            }
        };
    }

    private DeletionAuditExecutor executor(RateLimitedAuditPublisher publisher, AtomicLong nanos) {
        return new DeletionAuditExecutor(publisher, Clock.fixed(NOW, ZoneOffset.UTC), metrics, nanos::get);
    }

    @Test
    void aRefusalIsWrittenInTheRefusalLaneWithIdsAndReasonOnly() {
        executor = executor(recording(), new AtomicLong());
        UUID bot = UUID.randomUUID();

        executor.refused(PERSON, bot, DeletionAuditExecutor.RefusedOperation.DELETE, "STATE_ACTIVE", "PAPER", "ACTIVE");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(written).hasSize(1);
        AuditEventCommand command = written.getFirst();
        assertThat(command.action()).isEqualTo("BOT_DELETE_REFUSED");
        assertThat(command.targetRef()).isEqualTo("bot:" + bot);
        assertThat(command.details())
                .containsOnlyKeys("market", "state", "reason", "fingerprint")
                .containsEntry("reason", "STATE_ACTIVE");
        assertThat(command.details().get("fingerprint"))
                .isEqualTo(DeletionAuditExecutor.sha256("BOT_DELETE_REFUSED|" + bot + "|STATE_ACTIVE"));
        assertThat(lanes).containsExactly(RateLimitedAuditPublisher.Lane.REFUSAL);
    }

    @Test
    void theTenantMismatchCarriesItsPathAndAFingerprintOfItsOwn() {
        executor = executor(recording(), new AtomicLong());
        UUID bot = UUID.randomUUID();

        executor.tenantMismatch(PERSON, bot, DeletionAuditExecutor.NotFoundPath.BOT_UNDO);

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        AuditEventCommand command = written.getFirst();
        assertThat(command.action()).isEqualTo("TENANT_MISMATCH");
        assertThat(command.details()).containsOnlyKeys("path", "fingerprint").containsEntry("path", "BOT_UNDO");
        assertThat(command.details().get("fingerprint"))
                .isEqualTo(DeletionAuditExecutor.sha256("TENANT_MISMATCH|BOT_UNDO|" + bot));
    }

    @Test
    void theMdcOfTheRequestTravelsToTheTask() {
        executor = executor(recording(), new AtomicLong());
        MDC.put("correlationId", "corr-deletion-1");

        executor.refused(
                PERSON,
                UUID.randomUUID(),
                DeletionAuditExecutor.RefusedOperation.UNDO,
                "UNDO_WINDOW_EXPIRED",
                "PAPER",
                "STOPPED");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(correlations).containsExactly("corr-deletion-1");
    }

    @Test
    void aTaskThatWaitedMoreThanOneSecondIsDroppedAndCounted() throws Exception {
        AtomicLong nanos = new AtomicLong();
        CountDownLatch blocking = new CountDownLatch(1);
        CountDownLatch first = new CountDownLatch(1);
        executor = executor(
                new RateLimitedAuditPublisher() {
                    @Override
                    public Outcome publishOncePerHour(AuditEventCommand command, String fingerprint, Instant deadline) {
                        throw new AssertionError("never");
                    }

                    @Override
                    public Outcome publishOncePerHour(
                            AuditEventCommand command, String fingerprint, Instant deadline, Lane lane) {
                        first.countDown();
                        try {
                            blocking.await(5, TimeUnit.SECONDS);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                        }
                        written.add(command);
                        return Outcome.WRITTEN;
                    }
                },
                nanos);
        executor.refused(
                PERSON,
                UUID.randomUUID(),
                DeletionAuditExecutor.RefusedOperation.DELETE,
                "STATE_ACTIVE",
                "PAPER",
                "ACTIVE");
        assertThat(first.await(2, TimeUnit.SECONDS)).isTrue();
        executor.refused(
                PERSON,
                UUID.randomUUID(),
                DeletionAuditExecutor.RefusedOperation.DELETE,
                "STATE_PAUSED",
                "PAPER",
                "PAUSED");

        nanos.addAndGet(Duration.ofMillis(1001).toNanos());
        blocking.countDown();

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(written).hasSize(1);
        assertThat(failures("DEADLINE")).isEqualTo(1.0);
    }

    @Test
    void aFullQueueLosesTheEventCountsItAndNeverThrows() throws Exception {
        CountDownLatch blocking = new CountDownLatch(1);
        CountDownLatch first = new CountDownLatch(1);
        executor = executor(
                new RateLimitedAuditPublisher() {
                    @Override
                    public Outcome publishOncePerHour(AuditEventCommand command, String fingerprint, Instant deadline) {
                        throw new AssertionError("never");
                    }

                    @Override
                    public Outcome publishOncePerHour(
                            AuditEventCommand command, String fingerprint, Instant deadline, Lane lane) {
                        first.countDown();
                        try {
                            blocking.await(5, TimeUnit.SECONDS);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                        }
                        return Outcome.WRITTEN;
                    }
                },
                new AtomicLong());
        executor.tenantMismatch(PERSON, UUID.randomUUID(), DeletionAuditExecutor.NotFoundPath.BOT_DELETE);
        assertThat(first.await(2, TimeUnit.SECONDS)).isTrue();

        for (int i = 0; i < DeletionAuditExecutor.QUEUE + 3; i++) {
            executor.tenantMismatch(PERSON, UUID.randomUUID(), DeletionAuditExecutor.NotFoundPath.BOT_DELETE);
        }

        assertThat(failures("QUEUE_FULL")).isEqualTo(3.0);
        blocking.countDown();
        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
    }

    @Test
    void aFailedWriteIsCountedByItsCauseAndNeverThrown() {
        executor = executor(
                new RateLimitedAuditPublisher() {
                    @Override
                    public Outcome publishOncePerHour(AuditEventCommand command, String fingerprint, Instant deadline) {
                        throw new AssertionError("never");
                    }

                    @Override
                    public Outcome publishOncePerHour(
                            AuditEventCommand command, String fingerprint, Instant deadline, Lane lane) {
                        if (command.details().get("reason").equals("STATE_ACTIVE")) {
                            throw new RateLimitedAuditPublisher.DeadlinePassed();
                        }
                        throw new IllegalStateException("database down");
                    }
                },
                new AtomicLong());

        executor.refused(
                PERSON,
                UUID.randomUUID(),
                DeletionAuditExecutor.RefusedOperation.DELETE,
                "STATE_ACTIVE",
                "PAPER",
                "ACTIVE");
        executor.refused(
                PERSON,
                UUID.randomUUID(),
                DeletionAuditExecutor.RefusedOperation.DELETE,
                "OPEN_POSITION",
                "PAPER",
                "STOPPED");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(failures("DEADLINE")).isEqualTo(1.0);
        assertThat(failures("ERROR")).isEqualTo(1.0);
    }

    @Test
    void theCategoryOfAFailureFollowsItsChainOfCauses() {
        assertThat(DeletionAuditExecutor.category(new RateLimitedAuditPublisher.DeadlinePassed()))
                .isEqualTo("DEADLINE");
        assertThat(DeletionAuditExecutor.category(new RuntimeException(
                        new org.springframework.jdbc.CannotGetJdbcConnectionException("no connection"))))
                .isEqualTo("CONNECTION_TIMEOUT");
        assertThat(DeletionAuditExecutor.category(new IllegalStateException("x")))
                .isEqualTo("ERROR");
    }

    private double failures(String cause) {
        return meters.get(BotDeletionMetrics.AUDIT_FAILURES)
                .tag("cause", cause)
                .counter()
                .count();
    }
}
