package com.memetrade.bots.worker;

import static com.memetrade.testsupport.U5Cycles.flat;
import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.BotAdministration;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.OwnTestDatabase;
import com.memetrade.testsupport.U5Bots;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.test.context.ContextConfiguration;

/**
 * L12 and NFR10.4, NFR10.6 (Passo 10, written before the cycle): the cycle, the resume, the midnight and the kill switch
 * of the same bot at the same time, 50 times, end without a deadlock and without a lock timeout; the race between a
 * start and the kill switch always ends with the bot paused by the system or the start refused (L11).
 *
 * <p>Runs on a database of its own ({@link OwnTestDatabase}). The kill switch pauses and lifts EVERY active bot of the
 * database, and each changed bot writes one audit event: in the shared database L11 wrote {@code 2 x 50 x N} events,
 * N being the active bots left by the classes that ran before it. CI regression of 261216-web-canvas-fidelity U2: N
 * went from 366 (run of {@code d69a7e0}) and 907 (run of {@code 6d0ecfc}) to 1034 (run of {@code 9134460}), 103.400
 * events, above the 100.000 that {@code U5Outbox} relays after a test, and the test took 202 s to 356 s. On its own
 * database N is only the bots of this class, whatever ran before.
 */
@ContextConfiguration(initializers = LockOrderIT.OwnDatabase.class)
class LockOrderIT extends AbstractU5WorkerIT {

    private static final String PREFIX = "u5_lock_order_";

    private static final Instant SLOT = Instant.parse("2026-10-29T08:00:00Z");

    @Autowired
    private CycleRunner cycles;

    @Autowired
    private MidnightJob midnight;

    @Autowired
    private BotAdministration administration;

    /**
     * Points the worker pool at the database of this class. An initializer rather than a {@code @DynamicPropertySource}:
     * the shared database is a dynamic property of {@link AbstractU5WorkerIT}, which a subclass one cannot replace; the
     * initializer adds its source in front of the dynamic properties (the pattern of {@code AbstractU9MeasurementIT}).
     */
    static class OwnDatabase implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource(
                            "u5LockOrderDatabase", Map.of("spring.datasource.url", OwnTestDatabase.url(PREFIX))));
        }
    }

    /** Fails fast if the context ever falls back to the shared database (the isolation is the point of this class). */
    @BeforeEach
    void runsOnItsOwnDatabase() {
        String database =
                jdbc.sql("select current_database()").query(String.class).single();
        assertThat(database).startsWith(PREFIX);
    }

    @Test
    void l12CycleResumeAndMidnightOfTheSameBotInParallelNeverDeadlockFiftyTimes() {
        Principal person = newPerson();
        TokenId token = newToken();
        UUID botId = fixtures.active(person, token, U5Bots.wideLimits());
        BotRef ref = new BotRef(botId, TenantScope.of(person));
        for (int i = 0; i < 50; i++) {
            Instant slot = SLOT.plus(Duration.ofMinutes(5L * i));
            clock.set(slot.plusSeconds(60));
            flat(market, assessments, token, slot, "1.00", "100000000");
            fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));

            var outcomes = Concurrently.run(
                    () -> cycles.run(ref, slot),
                    () -> fixtures.as(person, () -> commands.resume(person, botId, U5Bots.key())),
                    () -> midnight.runOnce());

            assertThat(outcomes)
                    .as("iteration " + i)
                    .noneMatch(o -> o.failed()
                            && (o.failure() instanceof PessimisticLockingFailureException
                                    || !(o.failure() instanceof BotRuleViolation)));
            assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.ACTIVE);
        }
    }

    /** L11, NFR10.6: start and the kill switch in a race, 50 times: the bot ends SYSTEM-paused or the start refused. */
    @Test
    void l11TheRaceBetweenStartAndTheKillSwitchNeverLeavesAnActiveBotFiftyTimes() {
        try {
            for (int i = 0; i < 50; i++) {
                Principal person = newPerson();
                UUID botId = fixtures.validated(person, newToken());
                String correlation = "race-" + i;

                Concurrently.run(
                        () -> fixtures.as(person, () -> commands.start(person, botId, U5Bots.key())),
                        () -> administration.applySystemPause(correlation));
                administration.applySystemPause("race-repeat-" + i);

                var status = fixtures.bot(person, botId).status();
                assertThat(status.state()).as("iteration " + i).isIn(BotState.VALIDATED, BotState.PAUSED);
                if (status.state() == BotState.PAUSED) {
                    assertThat(status.has(com.memetrade.bots.api.PauseReason.SYSTEM))
                            .isTrue();
                }
                administration.liftSystemPause("race-off-" + i);
            }
        } finally {
            administration.liftSystemPause("race-cleanup");
        }
    }
}
