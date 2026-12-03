package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.U5Bots;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261201-bot-delete-discovery U2, Step 14 (RD-1; NFR10.1, NFR10.6): the mark, the version of the bot, its audit event
 * and the answer stored under the key are written in ONE transaction. A failure injected right after the mark (the
 * write of the audit event fails: a trigger of the test on the outbox, created and dropped by the owner) leaves no mark,
 * no new version, no event and a free key: the same key then deletes the bot normally.
 */
class BotDeletionAtomicityIT extends AbstractU5IT {

    private static final String TRIGGER = "test_fail_bot_deleted_event";

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private com.memetrade.bots.infra.JdbcBotRepository bots;

    @Autowired
    private MeterRegistry meters;

    @AfterEach
    void dropTheTrigger() {
        JdbcClient owner = connect(OWNER);
        owner.sql("drop trigger if exists " + TRIGGER + " on audit_outbox").update();
        owner.sql("drop function if exists " + TRIGGER + "()").update();
    }

    @Test
    void aFailureAfterTheMarkLeavesNothingAndTheKeyFree() throws Exception {
        Principal person = newPerson();
        UUID botId = new U5Bots(commands, bots, CycleAuthContext::as).validated(person, newToken());
        long version = version(botId);
        failTheEventOf(botId);
        IdempotencyKey key = U5Bots.key();
        double deletedBefore = deleted();

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), key))
                .isInstanceOf(RuntimeException.class);

        assertThat(marks(botId)).isZero();
        assertThat(version(botId)).isEqualTo(version);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETED", "bot:" + botId)).isZero();
        assertThat(deleted()).isEqualTo(deletedBefore);

        dropTheTrigger();
        IdempotentResponse retried = deletions.delete(person, botId, Optional.empty(), key);
        assertThat(retried.replayed()).isFalse();
        assertThat(retried.body()).contains("MARKED");
        assertThat(marks(botId)).isEqualTo(1);
    }

    @Test
    void aFailureAfterTheUndoLeavesTheMarkInPlace() {
        Principal person = newPerson();
        UUID botId = new U5Bots(commands, bots, CycleAuthContext::as).validated(person, newToken());
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());
        long version = version(botId);
        failTheEventOf(botId);

        assertThatThrownBy(() -> deletions.undo(person, botId, U5Bots.key())).isInstanceOf(RuntimeException.class);

        assertThat(marks(botId)).isEqualTo(1);
        assertThat(version(botId)).isEqualTo(version);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETION_UNDONE", "bot:" + botId))
                .isZero();
    }

    /** The owner creates a trigger that refuses the outbox row of this bot: the failure comes after the mark. */
    private void failTheEventOf(UUID botId) {
        JdbcClient owner = connect(OWNER);
        owner.sql("""
                        create function %s() returns trigger language plpgsql as $$
                        begin
                          if new.payload->>'targetRef' = '%s' then
                            raise exception 'injected failure of the audit event';
                          end if;
                          return new;
                        end $$""".formatted(TRIGGER, "bot:" + botId)).update();
        owner.sql("create trigger %s before insert on audit_outbox for each row execute function %s()"
                        .formatted(TRIGGER, TRIGGER))
                .update();
    }

    private double deleted() {
        return meters.get(com.memetrade.bots.infra.BotDeletionMetrics.DELETIONS)
                .tag("outcome", "MARKED")
                .tag("market", "PAPER")
                .counter()
                .count();
    }

    private long marks(UUID botId) {
        return jdbc.sql("select count(*) from bot_deletion where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }

    private long version(UUID botId) {
        return jdbc.sql("select version from bot where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }
}
