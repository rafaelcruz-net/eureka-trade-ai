package com.memetrade.ledger.infra;

import com.memetrade.ledger.api.PaperFirstOrder;
import com.memetrade.shared.config.ProcessRole;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Contract C10 of 261201-bot-delete-discovery U5 (BR4.4; NFR4.10, NFR11.2; reliability-design.md RD-4,
 * scalability-design.md SC-2): the first EXECUTED PAPER order of each bot, one SELECT through the existing index
 * {@code paper_order_bot_created_idx (bot_id, created_at DESC, order_id DESC)}. Read only (api process); the ledger is
 * never written here and REAL never exists in {@code paper_order}.
 */
@Repository
@ProcessRole(ProcessRole.Kind.API)
public class JdbcPaperFirstOrder implements PaperFirstOrder {

    /**
     * The read, shared with the plan test (EXPLAIN) so the measured query is the one that runs. The minimum of each bot
     * is its first executed order by {@code created_at}: one probe per bot ({@code bot_id = ids.bot_id}, the leading
     * column of the index, read backwards for the ascending order, {@code limit 1}) instead of {@code bot_id = any(...)}
     * with a {@code group by}, which the planner served through {@code paper_order_owner_status_idx} on a small table.
     */
    public static final String FIRST_ORDER_SQL = """
            select ids.bot_id, earliest.created_at as first_order_at
            from unnest(cast(:ids as uuid[])) as ids(bot_id)
            cross join lateral (
              select o.created_at from paper_order o
              where o.bot_id = ids.bot_id and o.status in ('FILLED', 'PARTIALLY_FILLED')
              order by o.created_at limit 1) earliest""";

    private final JdbcClient jdbc;

    public JdbcPaperFirstOrder(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<UUID, Instant> firstOrderAt(Collection<UUID> botIds) {
        Map<UUID, Instant> first = new HashMap<>();
        if (botIds.isEmpty()) {
            return first;
        }
        jdbc.sql(FIRST_ORDER_SQL).param("ids", botIds.toArray(UUID[]::new)).query(rs -> {
            first.put(
                    rs.getObject("bot_id", UUID.class),
                    rs.getTimestamp("first_order_at").toInstant());
        });
        return first;
    }
}
