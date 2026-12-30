package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.invite.InviteStorageException;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.testsupport.InMemoryLockProvider;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 261229-cadastro-usuario U2, Step 6, written before the code (BR3.2; NFR7.2, NFR8.3, NFR10.1 to NFR10.4; RD-2, OD-1,
 * OD-3): the round of the purge of the e-mails, its failures, its metrics and its settings, without a database.
 */
class InviteEmailPurgeJobTest {

    private static final Instant START = Instant.parse("2027-01-10T12:00:00.123456789Z");

    private final MutableClock clock = startingClock();
    private final InMemoryLockProvider locks = new InMemoryLockProvider();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final Deque<Integer> batches = new ArrayDeque<>();
    private final List<Integer> limits = new ArrayList<>();
    private final List<Instant> instants = new ArrayList<>();
    private int failAt;
    private int calls;
    private final InviteEmailPurgeJob job = new InviteEmailPurgeJob(
            batchRepository(),
            new DefaultLockingTaskExecutor(locks),
            new InviteEmailPurgeMetrics(registry, clock),
            clock);

    @Test
    void fullBatchesGoOnAndAShortOneEndsTheRoundWithTheInstantReadAtItsStart() {
        batches.addAll(List.of(500, 500, 12));

        InviteEmailPurgeJob.Round round = job.runOnce();

        assertThat(round.ran()).isTrue();
        assertThat(round.succeeded()).isTrue();
        assertThat(round.erased()).isEqualTo(1012);
        assertThat(round.batches()).isEqualTo(3);
        assertThat(limits).containsExactly(500, 500, 500);
        // The clock advances one minute per batch here; the instant of the round does not, at the database precision.
        assertThat(instants).containsOnly(Instant.parse("2027-01-10T12:00:00.123456Z"));
    }

    @Test
    void aFailureInTheSecondBatchEndsTheRoundKeepsTheFirstAndTheNextRoundGoesOn() {
        batches.add(500);
        failAt = 2;

        InviteEmailPurgeJob.Round failed = job.runOnce();

        assertThat(failed.succeeded()).isFalse();
        assertThat(failed.erased()).isEqualTo(500);
        failAt = 0;
        batches.add(7);
        assertThat(job.runOnce().erased()).isEqualTo(7);
        assertThat(registry.get("invite_email_purged_total").counter().count()).isEqualTo(507);
        assertThat(runs("failure")).isEqualTo(1);
        assertThat(runs("success")).isEqualTo(1);
    }

    @Test
    void aRoundHeldByAnotherInstanceErasesNothingAndCountsNothing() {
        locks.hold("inviteEmailPurge");
        batches.add(3);

        InviteEmailPurgeJob.Round round = job.runOnce();

        assertThat(round.ran()).isFalse();
        assertThat(limits).isEmpty();
        assertThat(runs("success")).isZero();
        assertThat(runs("failure")).isZero();
    }

    @Test
    void theLastSuccessStartsAtTheStartOfTheProcessAndMovesOnlyOnSuccess() {
        assertThat(lastSuccess()).isEqualTo(START.getEpochSecond());

        clock.set(START.plus(Duration.ofHours(1)));
        failAt = 1;
        job.runOnce();
        assertThat(lastSuccess()).isEqualTo(START.getEpochSecond());

        failAt = 0;
        clock.set(START.plus(Duration.ofHours(2)));
        job.runOnce();
        assertThat(lastSuccess())
                .isGreaterThanOrEqualTo(START.plus(Duration.ofHours(2)).getEpochSecond());
    }

    @Test
    void theRoundWritesOneLineWithCountsAndOnFailureTheStateOfTheDatabase() {
        Logger logger = (Logger) LoggerFactory.getLogger(InviteEmailPurgeJob.class);
        ListAppender<ILoggingEvent> lines = new ListAppender<>();
        lines.start();
        logger.addAppender(lines);
        try {
            batches.add(3);
            job.runOnce();
            failAt = calls + 1;
            job.runOnce();
        } finally {
            logger.detachAppender(lines);
        }

        assertThat(lines.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .satisfiesExactly(
                        success -> assertThat(success)
                                .startsWith("Invite e-mail purge finished: erased=3, batches=1, durationMs="),
                        failure -> assertThat(failure)
                                .startsWith(
                                        "Invite e-mail purge failed: sqlState=57014, erasedBeforeFailure=0, batches=0, durationMs="));
        assertThat(lines.list).allMatch(line -> line.getThrowableProxy() == null);
    }

    @Test
    void itRunsOnlyInTheApiThirtySecondsAfterTheStartAndAtTheIntervalOfTheSettings() throws Exception {
        Scheduled schedule = InviteEmailPurgeJob.class.getMethod("scheduled").getAnnotation(Scheduled.class);

        assertThat(schedule).isNotNull();
        assertThat(InviteEmailPurgeJob.class.getAnnotation(ProcessRole.class).value())
                .isEqualTo(ProcessRole.Kind.API);
        assertThat(schedule.initialDelayString()).isEqualTo("PT30S");
        assertThat(schedule.fixedRateString()).isEqualTo("${memetrade.identity.purge.invite-email-interval}");
    }

    @Test
    void theSettingsTakeTheCeilingsByDefaultAndRefuseAnythingAboveThemNamingTheProperty() {
        IdentityPurgeProperties defaults = IdentityPurgeProperties.defaults();

        assertThat(defaults.inviteEmailRetention()).isEqualTo(Duration.ofHours(24));
        assertThat(defaults.inviteEmailInterval()).isEqualTo(Duration.ofHours(1));
        for (Duration refused : List.of(Duration.ofHours(25), Duration.ZERO, Duration.ofHours(-1))) {
            assertThatThrownBy(() -> settings(refused, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("memetrade.identity.purge.invite-email-retention");
        }
        for (Duration refused : List.of(Duration.ofMinutes(61), Duration.ZERO, Duration.ofMinutes(-1))) {
            assertThatThrownBy(() -> settings(null, refused))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("memetrade.identity.purge.invite-email-interval");
        }
    }

    // ----- helpers -----

    private static IdentityPurgeProperties settings(Duration retention, Duration interval) {
        return new IdentityPurgeProperties(null, null, null, null, 0, null, null, null, null, retention, interval);
    }

    private double runs(String result) {
        return registry.get("invite_email_purge_runs_total")
                .tag("result", result)
                .counter()
                .count();
    }

    private double lastSuccess() {
        return registry.get("invite_email_purge_last_success_seconds").gauge().value();
    }

    private static MutableClock startingClock() {
        MutableClock clock = new MutableClock();
        clock.set(START);
        return clock;
    }

    /** Answers the sizes of {@link #batches} in order, then 0; the clock moves one minute per batch. */
    private InviteRepository batchRepository() {
        InviteRepository repository = Mockito.mock(InviteRepository.class);
        Mockito.when(repository.eraseEmailOfClosedInvites(Mockito.any(), Mockito.anyInt()))
                .thenAnswer(call -> {
                    calls++;
                    if (failAt != 0 && calls == failAt) {
                        throw new InviteStorageException("57014");
                    }
                    instants.add(call.getArgument(0));
                    limits.add(call.getArgument(1));
                    clock.advance(Duration.ofMinutes(1));
                    Integer size = batches.poll();
                    return size == null ? 0 : size;
                });
        return repository;
    }
}
