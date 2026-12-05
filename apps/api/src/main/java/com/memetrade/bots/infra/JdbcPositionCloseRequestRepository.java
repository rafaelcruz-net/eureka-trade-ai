package com.memetrade.bots.infra;

import com.memetrade.bots.domain.TenantScope;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 261201-bot-delete-discovery U4 (entities.md PositionCloseRequest; security-design.md SD-1; NFR3.3): the close requests
 * of the bots, append-only. Every public method receives the {@code TenantScope} of the authentication context and every
 * statement filters by the tenant and the owner; the items of a request belong to the REAL execution and are never read
 * here (ArchUnit: no module reads the table of another).
 */
@Repository
public class JdbcPositionCloseRequestRepository {

    private final JdbcClient jdbc;

    public JdbcPositionCloseRequestRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** BR1.3: the request of the bot of the person, in the transaction that also writes its items and the version. */
    public boolean insert(TenantScope scope, UUID botId, UUID requestId, Instant now) {
        return jdbc.sql("""
                        insert into bot_position_close_request (request_id, bot_id, tenant_id, user_id, requested_at)
                        select :request, b.bot_id, b.tenant_id, b.owner_user_id, :now
                          from bot b
                         where b.bot_id = :bot and b.tenant_id = :tenant and b.owner_user_id = :owner""")
                        .param("request", requestId)
                        .param("now", Timestamp.from(now))
                        .param("bot", botId)
                        .param("tenant", scope.tenantId())
                        .param("owner", scope.ownerUserId())
                        .update()
                == 1;
    }

    /** NFR3.2: the request {@code requestId} is of this bot of this person. */
    public boolean exists(TenantScope scope, UUID botId, UUID requestId) {
        return Boolean.TRUE.equals(jdbc.sql("""
                        select exists (select 1 from bot_position_close_request
                          where request_id = :request and bot_id = :bot and tenant_id = :tenant
                            and user_id = :owner)""")
                .param("request", requestId)
                .param("bot", botId)
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .query(Boolean.class)
                .single());
    }
}
