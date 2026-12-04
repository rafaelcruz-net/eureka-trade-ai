package com.memetrade.bots.infra;

import com.memetrade.bots.domain.AcceptanceOrigin;
import com.memetrade.bots.domain.TenantScope;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The table {@code bot_real_discovery_acceptance} (261201-bot-delete-discovery U3; BR1.3, BR1.5; security-design.md
 * SD-4): one row per accepted write that leaves a REAL bot in discovery, append-only (the application login has only
 * SELECT and INSERT). Every method receives the {@link TenantScope} of the authentication context and filters by it
 * (NFR3.3); the rows are written in the transaction of the command ({@code MANDATORY}), so a rollback leaves none. The
 * acceptances leave only with their bot, by the cascade of the hard deletion of a draft.
 */
@Repository
public class JdbcRealDiscoveryAcceptanceRepository {

    private final JdbcClient jdbc;

    public JdbcRealDiscoveryAcceptanceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Records one acceptance of {@code botId} by {@code userId} (the person of the token); written only when the bot
     * belongs to the tenant of the scope. Returns true when a row was written.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean record(TenantScope scope, UUID botId, UUID userId, AcceptanceOrigin origin, Instant acceptedAt) {
        return jdbc.sql("""
                        insert into bot_real_discovery_acceptance (acceptance_id, bot_id, tenant_id, user_id,
                          accepted_at, origin)
                        select :id, :bot, :tenant, :user, :at, :origin
                        where exists (select 1 from bot where bot_id = :bot and tenant_id = :tenant)""")
                        .param("id", UUID.randomUUID())
                        .param("bot", botId)
                        .param("tenant", scope.tenantId())
                        .param("user", userId)
                        .param("at", Timestamp.from(acceptedAt))
                        .param("origin", origin.name())
                        .update()
                == 1;
    }

    /** BR1.9 (PD-2, NFR4.9): whether the bot of the tenant has at least one acceptance, by the index on the bot. */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean exists(TenantScope scope, UUID botId) {
        return Boolean.TRUE.equals(jdbc.sql("""
                        select exists (select 1 from bot_real_discovery_acceptance
                                       where bot_id = :bot and tenant_id = :tenant)""")
                .param("bot", botId)
                .param("tenant", scope.tenantId())
                .query(Boolean.class)
                .single());
    }

    /** How many acceptances the bot of the tenant has (support and tests). */
    public long count(TenantScope scope, UUID botId) {
        return jdbc.sql(
                        "select count(*) from bot_real_discovery_acceptance where bot_id = :bot and tenant_id = :tenant")
                .param("bot", botId)
                .param("tenant", scope.tenantId())
                .query(Long.class)
                .single();
    }
}
