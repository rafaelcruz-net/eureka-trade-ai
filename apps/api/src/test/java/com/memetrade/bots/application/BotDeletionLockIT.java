package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261201-bot-delete-discovery U2, Step 14 (PD-3; NFR4.4; BR2.2): the deletion and the undo never wait for the lock of the
 * bot: with another connection holding it (a cycle or a command), both answer {@code 409 BOT_CONFLICT} in less than
 * 500 ms, far from the {@code lock_timeout} of 2 s, and write nothing.
 */
class BotDeletionLockIT extends AbstractU5IT {

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private com.memetrade.bots.infra.JdbcBotRepository bots;

    @Test
    void theDeletionOfALockedBotIs409InLessThan500Milliseconds() throws Exception {
        Principal person = newPerson();
        UUID botId = new U5Bots(commands, bots, CycleAuthContext::as).validated(person, newToken());

        try (Connection holder = holdTheLockOf(botId)) {
            long start = System.nanoTime();
            assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                    .isInstanceOf(BotRuleViolation.class)
                    .extracting(failure -> ((BotRuleViolation) failure).code())
                    .isEqualTo(BotRuleViolation.Code.CONFLICT);
            long tookMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

            assertThat(tookMillis).isLessThan(500);
            holder.rollback();
        }
        assertThat(marks(botId)).isZero();
    }

    @Test
    void theUndoOfALockedBotIs409InLessThan500Milliseconds() throws Exception {
        Principal person = newPerson();
        UUID botId = new U5Bots(commands, bots, CycleAuthContext::as).validated(person, newToken());
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());

        try (Connection holder = holdTheLockOf(botId)) {
            long start = System.nanoTime();
            assertThatThrownBy(() -> deletions.undo(person, botId, U5Bots.key()))
                    .isInstanceOf(BotRuleViolation.class);
            assertThat(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)).isLessThan(500);
            holder.rollback();
        }
        assertThat(marks(botId)).isEqualTo(1);
    }

    /** Another connection, in a transaction of its own, holding the row lock of the bot like a cycle does. */
    private static Connection holdTheLockOf(UUID botId) throws Exception {
        Connection holder = DriverManager.getConnection(POSTGRES.getJdbcUrl(), APP.user(), APP.password());
        holder.setAutoCommit(false);
        try (PreparedStatement lock = holder.prepareStatement("select 1 from bot where bot_id = ? for update")) {
            lock.setObject(1, botId);
            lock.executeQuery().close();
        }
        return holder;
    }

    private long marks(UUID botId) {
        return jdbc.sql("select count(*) from bot_deletion where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }
}
