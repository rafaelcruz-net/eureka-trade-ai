package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.bots.application.BotCommandService;
import com.memetrade.bots.application.BotDeletionRefused;
import com.memetrade.bots.application.BotDeletionService;
import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.application.ReadRefusalAudit;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261201-bot-delete-discovery U2, Step 9 (SD-3; NFR3.7, NFR3.8): the refusals of the deletion are audited at most once
 * per hour for the same person, bot and reason, through the bounded writer of the trail and the injectable clock: ten
 * attempts against one bot write one event, two bots write two, a refused read of the P&L in the same hour never hides
 * the event of the deletion, and after one hour a new event is written.
 */
class BotDeletionAuditLimitIT extends AbstractU5IT {

    @Autowired
    private BotRefusalAuditExecutor executor;

    @Autowired
    private ReadRefusalAudit pnlRefusals;

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private JdbcBotRepository bots;

    @Autowired
    private MeterRegistry meters;

    @Test
    void tenAttemptsAgainstOneBotWriteOneEventAndAfterAnHourAnother() {
        Principal person = newPerson();
        UUID bot = UUID.randomUUID();

        for (int i = 0; i < 10; i++) {
            executor.tenantMismatch(person, bot, BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
            idle();
        }
        assertThat(mismatches(person, bot)).isEqualTo(1);

        clock.advance(Duration.ofHours(1).plusSeconds(1));
        executor.tenantMismatch(person, bot, BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        idle();
        assertThat(mismatches(person, bot)).isEqualTo(2);
    }

    @Test
    void twoBotsWriteTwoEvents() {
        Principal person = newPerson();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        executor.tenantMismatch(person, first, BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        idle();
        executor.tenantMismatch(person, second, BotRefusalAuditExecutor.NotFoundPath.BOT_UNDO);
        idle();

        assertThat(mismatches(person, first)).isEqualTo(1);
        assertThat(mismatches(person, second)).isEqualTo(1);
    }

    @Test
    void aRefusedReadOfThePnlInTheSameHourNeverHidesTheEventOfTheDeletion() {
        Principal person = newPerson();
        UUID bot = UUID.randomUUID();

        pnlRefusals.tenantMismatch(person, "LINES", "NONE", List.of(bot));
        eventually(() -> count(person, "TENANT_MISMATCH") >= 1);
        executor.tenantMismatch(person, bot, BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        idle();

        assertThat(mismatches(person, bot)).isEqualTo(1);
        assertThat(count(person, "TENANT_MISMATCH")).isEqualTo(2);
    }

    @Test
    void fiveEqualRefusalsOfTheDeletionWriteOneEventAndCountFive() {
        Principal person = newPerson();
        U5Bots fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
        UUID botId = fixtures.active(person, newToken());
        double before = refusals("STATE_ACTIVE", "DELETE");

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                    .isInstanceOf(BotDeletionRefused.class);
            idle();
        }

        assertThat(count(person, "BOT_DELETE_REFUSED")).isEqualTo(1);
        assertThat(refusals("STATE_ACTIVE", "DELETE") - before).isEqualTo(5.0);
    }

    private void idle() {
        assertThat(executor.awaitIdle(Duration.ofSeconds(5))).isTrue();
    }

    private long mismatches(Principal person, UUID bot) {
        return jdbc.sql("""
                        select count(*) from audit_outbox
                        where payload->>'action' = 'TENANT_MISMATCH' and payload->>'actor' = :actor
                          and payload->>'targetRef' = :target""")
                .param("actor", person.userId().toString())
                .param("target", "bot:" + bot)
                .query(Long.class)
                .single();
    }

    private long count(Principal person, String action) {
        return jdbc.sql("select count(*) from audit_outbox where payload->>'action' = :action"
                        + " and payload->>'actor' = :actor")
                .param("action", action)
                .param("actor", person.userId().toString())
                .query(Long.class)
                .single();
    }

    private double refusals(String reason, String operation) {
        return meters.get(BotDeletionMetrics.REFUSALS)
                .tag("reason", reason)
                .tag("operation", operation)
                .counter()
                .count();
    }

    private static void eventually(java.util.function.BooleanSupplier condition) {
        long until = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > until) {
                throw new AssertionError("The condition did not hold within 10 s");
            }
            Thread.onSpinWait();
        }
    }
}
