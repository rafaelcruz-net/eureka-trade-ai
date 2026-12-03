package com.memetrade.bots.infra;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.DeletionFacts;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 261201-bot-delete-discovery U2 (ADR-002; SD-4, SD-5, PD-3): the persistence of the deletion mark,
 * {@code bot_deletion}, the only source of the mark. Every read and write carries the tenant (and the person, on
 * {@code bot}); every statement is by the primary key of the bot. The mark is inserted and deleted, never updated (the
 * application login has no UPDATE on it). The real deletion removes only the row of the draft that never operated (the
 * cascade takes what depends on it); no statement here touches a table of the ledger, of the REAL execution or of
 * identity: the existence of an order is only read.
 */
@Repository
public class JdbcBotDeletionRepository {

    private final JdbcClient jdbc;

    public JdbcBotDeletionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** One stored mark: its instants, the state of the bot when it was marked and the market. */
    public record StoredMark(Instant deletedAt, Instant undoDeadline, BotState stateBeforeDeletion, BotMarket market) {

        public DeletionFacts.ExistingMark existing() {
            return new DeletionFacts.ExistingMark(deletedAt, undoDeadline);
        }
    }

    /** The mark of the bot of the tenant, if it is marked. */
    public Optional<StoredMark> mark(UUID botId, UUID tenantId) {
        return jdbc.sql("""
                        select deleted_at, undo_deadline, state_before_deletion, market from bot_deletion
                        where bot_id = :bot and tenant_id = :tenant""")
                .param("bot", botId)
                .param("tenant", tenantId)
                .query((rs, row) -> new StoredMark(
                        rs.getTimestamp("deleted_at").toInstant(),
                        rs.getTimestamp("undo_deadline").toInstant(),
                        BotState.valueOf(rs.getString("state_before_deletion")),
                        BotMarket.valueOf(rs.getString("market"))))
                .optional();
    }

    /** Whether the bot of the tenant carries a mark (BR4.2, BR4.3, BR4.4). */
    public boolean isMarked(UUID botId, UUID tenantId) {
        return Boolean.TRUE.equals(
                jdbc.sql("select exists (select 1 from bot_deletion where bot_id = :bot and tenant_id = :tenant)")
                        .param("bot", botId)
                        .param("tenant", tenantId)
                        .query(Boolean.class)
                        .single());
    }

    /** BR2.1: the new mark of a bot locked by the caller. */
    public void insertMark(Bot bot, Instant deletedAt, Instant undoDeadline, UUID actorUserId) {
        jdbc.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                                                  market, actor_user_id)
                        values (:bot, :tenant, :deletedAt, :deadline, :state, :market, :actor)""")
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("deletedAt", Timestamp.from(deletedAt))
                .param("deadline", Timestamp.from(undoDeadline))
                .param("state", bot.status().state().name())
                .param("market", bot.market().name())
                .param("actor", actorUserId)
                .update();
    }

    /** BR3.2: removes the mark of the bot of the tenant; returns the rows removed. */
    public int deleteMark(UUID botId, UUID tenantId) {
        return jdbc.sql("delete from bot_deletion where bot_id = :bot and tenant_id = :tenant")
                .param("bot", botId)
                .param("tenant", tenantId)
                .update();
    }

    /**
     * BR1.3, SD-4: whether the bot has any PAPER or REAL order; read only, by the bot. A bot with an order is never
     * really deleted.
     */
    public boolean hasOrders(UUID botId) {
        return Boolean.TRUE.equals(
                jdbc.sql("""
                        select exists (select 1 from paper_order where bot_id = :bot)
                            or exists (select 1 from real_order where bot_id = :bot)""").param("bot", botId).query(Boolean.class).single());
    }

    /**
     * BR1.3: the real deletion of the draft that never operated, within the scope of its owner; the cascade takes its
     * mark, its creation fact and what else depends on it. Returns the rows removed.
     */
    public int deleteBot(Bot bot) {
        return jdbc.sql("delete from bot where bot_id = :bot and tenant_id = :tenant and owner_user_id = :owner")
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("owner", bot.scope().ownerUserId())
                .update();
    }

    /**
     * BR2.1, BR3.2: the version of the bot grows with its mark and with the undo, and so does its change mark (the list
     * and the live channel see it); nothing else of the bot changes.
     */
    public void touch(Bot bot) {
        jdbc.sql("""
                        update bot set version = version + 1, change_seq = nextval('bot_change_seq')
                        where bot_id = :bot and tenant_id = :tenant and owner_user_id = :owner""")
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("owner", bot.scope().ownerUserId())
                .update();
    }
}
