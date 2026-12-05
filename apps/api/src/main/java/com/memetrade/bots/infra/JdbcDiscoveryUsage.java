package com.memetrade.bots.infra;

import com.memetrade.bots.api.DiscoveryUsage;
import com.memetrade.shared.config.ProcessRole;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Contract C8 of 261201-bot-delete-discovery U5 (BR2.2, BR4.2, BR4.6; performance-design.md PD-2): two reads ACROSS the
 * tenants for the administrative routes only (api process; ArchUnit keeps every other caller out, SD-7). Only counts,
 * ids, modes, kinds and instants leave them.
 *
 * <p>The kind of a selection is derived on read exactly like the starvation read of the U1 ({@code token_selection}
 * without a kind is DISCOVERY when it has neither tokens nor rules, BR4.4 of the U1), and a bot is deleted when it has a
 * row in {@code bot_deletion} (ADR-002 of the U2).
 */
@Repository
@ProcessRole(ProcessRole.Kind.API)
public class JdbcDiscoveryUsage implements DiscoveryUsage {

    /** The kind of the selection of a bot, as the cycle reads it. */
    static final String SELECTION_KIND = """
            coalesce(b.token_selection->>'kind',
              case when jsonb_array_length(coalesce(b.token_selection->'tokens', '[]'::jsonb)) > 0 then 'TOKENS'
                   when jsonb_array_length(coalesce(b.token_selection->'rules', '[]'::jsonb)) > 0 then 'CUSTOM_RULES'
                   else 'DISCOVERY' end)""";

    private final JdbcClient jdbc;

    public JdbcDiscoveryUsage(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** One aggregate query, no row loaded; PAPER and REAL in two columns and never added. */
    @Override
    public AffectedBots countUsingDefaultFilter() {
        return jdbc.sql("select count(*) filter (where b.market = 'PAPER') as paper,"
                        + " count(*) filter (where b.market = 'REAL') as real_bots"
                        + " from bot b where " + SELECTION_KIND + " = 'DISCOVERY'"
                        + JdbcBotRepository.NOT_DELETED)
                .query((rs, row) -> new AffectedBots(rs.getInt("paper"), rs.getInt("real_bots")))
                .single();
    }

    /**
     * The facts of the tenants of the window, with the mode of the bot. The goals cover up to 200 guests and 2,000 bots
     * (scalability-design.md SC-1, NFR4.9): the read is not paginated.
     */
    @Override
    public List<CreationFact> creationFacts(Collection<UUID> tenants, Instant from, Instant to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (tenants.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                        select f.bot_id, f.tenant_id, b.market, f.selection_kind_at_creation, f.created_at
                        from bot_creation_fact f join bot b on b.bot_id = f.bot_id
                        where f.tenant_id = any(:tenants) and f.created_at >= :from and f.created_at <= :to
                        order by f.created_at, f.bot_id""")
                .param("tenants", tenants.toArray(UUID[]::new))
                .param("from", Timestamp.from(from))
                .param("to", Timestamp.from(to))
                .query((rs, row) -> new CreationFact(
                        rs.getObject("bot_id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        Market.valueOf(rs.getString("market")),
                        SelectionKindAtCreation.valueOf(rs.getString("selection_kind_at_creation")),
                        rs.getTimestamp("created_at").toInstant()))
                .list();
    }
}
