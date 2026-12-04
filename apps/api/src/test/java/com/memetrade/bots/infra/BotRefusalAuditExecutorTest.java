package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.RateLimitedAuditPublisher;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import io.micrometer.core.instrument.Counter;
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
 * 261201-bot-delete-discovery U2, Step 9 (security-design.md SD-3; NFR3.7, NFR3.8, NFR3.9), renamed with the executor by
 * the U3, Step 8 (security-design.md SD-2; NFR3.7, NFR3.8; Q1 of the NFR Design): the limited audit of the refusals of
 * the commands of a bot runs out of the request thread, in the lane {@code REFUSAL}, on the thread
 * {@code bot-refusal-audit-1}; a full queue, a task that waited more than 1 s and a failed write lose the event and are
 * counted with their operation, never thrown at the caller; the MDC of the request travels to the task; the details
 * carry only ids, market, state, reason, route, path and fingerprint.
 */
class BotRefusalAuditExecutorTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final Principal PERSON = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final BotDeletionMetrics metrics = new BotDeletionMetrics(meters);
    private final List<AuditEventCommand> written = new CopyOnWriteArrayList<>();
    private final List<RateLimitedAuditPublisher.Lane> lanes = new CopyOnWriteArrayList<>();
    private final List<String> correlations = new CopyOnWriteArrayList<>();
    private final List<String> threads = new CopyOnWriteArrayList<>();
    private BotRefusalAuditExecutor executor;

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
                throw new AssertionError("the refusal audit always names its lane");
            }

            @Override
            public Outcome publishOncePerHour(
                    AuditEventCommand command, String fingerprint, Instant deadline, Lane lane) {
                written.add(command);
                lanes.add(lane);
                correlations.add(String.valueOf(MDC.get("correlationId")));
                threads.add(Thread.currentThread().getName());
                return Outcome.WRITTEN;
            }
        };
    }

    private BotRefusalAuditExecutor executor(RateLimitedAuditPublisher publisher, AtomicLong nanos) {
        return new BotRefusalAuditExecutor(publisher, Clock.fixed(NOW, ZoneOffset.UTC), metrics, nanos::get);
    }

    @Test
    void aRefusalIsWrittenInTheRefusalLaneWithIdsAndReasonOnly() {
        executor = executor(recording(), new AtomicLong());
        UUID bot = UUID.randomUUID();

        executor.refused(
                PERSON, bot, BotRefusalAuditExecutor.RefusedOperation.DELETE, "STATE_ACTIVE", "PAPER", "ACTIVE");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(written).hasSize(1);
        AuditEventCommand command = written.getFirst();
        assertThat(command.action()).isEqualTo("BOT_DELETE_REFUSED");
        assertThat(command.targetRef()).isEqualTo("bot:" + bot);
        assertThat(command.details())
                .containsOnlyKeys("market", "state", "reason", "fingerprint")
                .containsEntry("reason", "STATE_ACTIVE");
        assertThat(command.details().get("fingerprint"))
                .isEqualTo(BotRefusalAuditExecutor.sha256("BOT_DELETE_REFUSED|" + bot + "|STATE_ACTIVE"));
        assertThat(lanes).containsExactly(RateLimitedAuditPublisher.Lane.REFUSAL);
        assertThat(threads).containsExactly("bot-refusal-audit-1");
    }

    /** U3 (BR1.8, SD-2): the refusal of the acceptance carries its route and the fingerprint of its route and bot. */
    @Test
    void theMissingAcceptanceCarriesItsRouteAndAFingerprintOfRouteAndBot() {
        executor = executor(recording(), new AtomicLong());
        UUID bot = UUID.randomUUID();

        executor.acceptanceMissing(PERSON, bot, "SELECTION");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        AuditEventCommand command = written.getFirst();
        assertThat(command.action()).isEqualTo("REAL_DISCOVERY_ACCEPTANCE_MISSING");
        assertThat(command.targetRef()).isEqualTo("bot:" + bot);
        assertThat(command.details()).containsOnlyKeys("route", "fingerprint").containsEntry("route", "SELECTION");
        assertThat(command.details().get("fingerprint"))
                .isEqualTo(BotRefusalAuditExecutor.sha256("REAL_DISCOVERY_ACCEPTANCE_MISSING|SELECTION|" + bot));
        assertThat(lanes).containsExactly(RateLimitedAuditPublisher.Lane.REFUSAL);
    }

    /** NFR3.7: the same person, bot and route give the same fingerprint; another route or bot gives another one. */
    @Test
    void anotherRouteOrBotGivesAnotherFingerprint() {
        executor = executor(recording(), new AtomicLong());
        UUID bot = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        executor.acceptanceMissing(PERSON, bot, "SELECTION");
        executor.acceptanceMissing(PERSON, bot, "SELECTION");
        executor.acceptanceMissing(PERSON, bot, "DRAFT_VALIDATE");
        executor.acceptanceMissing(PERSON, other, "SELECTION");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        List<String> prints = written.stream()
                .map(command -> command.details().get("fingerprint"))
                .toList();
        assertThat(prints.get(0)).isEqualTo(prints.get(1));
        assertThat(prints.subList(1, 4)).doesNotHaveDuplicates();
    }

    @Test
    void theTenantMismatchCarriesItsPathAndAFingerprintOfItsOwn() {
        executor = executor(recording(), new AtomicLong());
        UUID bot = UUID.randomUUID();

        executor.tenantMismatch(PERSON, bot, BotRefusalAuditExecutor.NotFoundPath.BOT_UNDO);

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        AuditEventCommand command = written.getFirst();
        assertThat(command.action()).isEqualTo("TENANT_MISMATCH");
        assertThat(command.details()).containsOnlyKeys("path", "fingerprint").containsEntry("path", "BOT_UNDO");
        assertThat(command.details().get("fingerprint"))
                .isEqualTo(BotRefusalAuditExecutor.sha256("TENANT_MISMATCH|BOT_UNDO|" + bot));
    }

    @Test
    void theMdcOfTheRequestTravelsToTheTask() {
        executor = executor(recording(), new AtomicLong());
        MDC.put("correlationId", "corr-deletion-1");

        executor.refused(
                PERSON,
                UUID.randomUUID(),
                BotRefusalAuditExecutor.RefusedOperation.UNDO,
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
        executor = executor(blockingPublisher(first, blocking, true), nanos);
        executor.refused(
                PERSON,
                UUID.randomUUID(),
                BotRefusalAuditExecutor.RefusedOperation.DELETE,
                "STATE_ACTIVE",
                "PAPER",
                "ACTIVE");
        assertThat(first.await(2, TimeUnit.SECONDS)).isTrue();
        executor.acceptanceMissing(PERSON, UUID.randomUUID(), "START");

        nanos.addAndGet(Duration.ofMillis(1001).toNanos());
        blocking.countDown();

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(written).hasSize(1);
        assertThat(failures("DEADLINE", "REAL_DISCOVERY_ACCEPTANCE")).isEqualTo(1.0);
        assertThat(failures("DEADLINE", "DELETE")).isZero();
    }

    /** U3 (Q1, NFR3.7): a full queue loses the refusals of the acceptance too, counts them and never throws. */
    @Test
    void aFullQueueLosesTheEventCountsItWithItsOperationAndNeverThrows() throws Exception {
        CountDownLatch blocking = new CountDownLatch(1);
        CountDownLatch first = new CountDownLatch(1);
        executor = executor(blockingPublisher(first, blocking, false), new AtomicLong());
        executor.tenantMismatch(PERSON, UUID.randomUUID(), BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        assertThat(first.await(2, TimeUnit.SECONDS)).isTrue();

        for (int i = 0; i < BotRefusalAuditExecutor.QUEUE; i++) {
            executor.tenantMismatch(PERSON, UUID.randomUUID(), BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        }
        for (int i = 0; i < 3; i++) {
            executor.acceptanceMissing(PERSON, UUID.randomUUID(), "SELECTION");
        }

        assertThat(failures("QUEUE_FULL", "REAL_DISCOVERY_ACCEPTANCE")).isEqualTo(3.0);
        assertThat(failures("QUEUE_FULL", "DELETE")).isZero();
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
                        if ("STATE_ACTIVE".equals(command.details().get("reason"))) {
                            throw new RateLimitedAuditPublisher.DeadlinePassed();
                        }
                        throw new IllegalStateException("database down");
                    }
                },
                new AtomicLong());

        executor.refused(
                PERSON,
                UUID.randomUUID(),
                BotRefusalAuditExecutor.RefusedOperation.DELETE,
                "STATE_ACTIVE",
                "PAPER",
                "ACTIVE");
        executor.refused(
                PERSON,
                UUID.randomUUID(),
                BotRefusalAuditExecutor.RefusedOperation.UNDO,
                "OPEN_POSITION",
                "PAPER",
                "STOPPED");
        executor.acceptanceMissing(PERSON, UUID.randomUUID(), "DRAFT_VALIDATE");

        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
        assertThat(failures("DEADLINE", "DELETE")).isEqualTo(1.0);
        assertThat(failures("ERROR", "UNDO")).isEqualTo(1.0);
        assertThat(failures("ERROR", "REAL_DISCOVERY_ACCEPTANCE")).isEqualTo(1.0);
    }

    @Test
    void theCategoryOfAFailureFollowsItsChainOfCauses() {
        assertThat(BotRefusalAuditExecutor.category(new RateLimitedAuditPublisher.DeadlinePassed()))
                .isEqualTo("DEADLINE");
        assertThat(BotRefusalAuditExecutor.category(new RuntimeException(
                        new org.springframework.jdbc.CannotGetJdbcConnectionException("no connection"))))
                .isEqualTo("CONNECTION_TIMEOUT");
        assertThat(BotRefusalAuditExecutor.category(new IllegalStateException("x")))
                .isEqualTo("ERROR");
    }

    private RateLimitedAuditPublisher blockingPublisher(CountDownLatch first, CountDownLatch blocking, boolean record) {
        return new RateLimitedAuditPublisher() {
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
                if (record) {
                    written.add(command);
                }
                return Outcome.WRITTEN;
            }
        };
    }

    private double failures(String cause, String operation) {
        Counter counter = meters.get(BotDeletionMetrics.AUDIT_FAILURES)
                .tag("cause", cause)
                .tag("operation", operation)
                .counter();
        return counter.count();
    }
}
