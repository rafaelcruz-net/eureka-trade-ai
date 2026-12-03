package com.memetrade.bots.infra;

import com.memetrade.bots.api.CreationFactErasure;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.decision.api.SelectionKind;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The table {@code bot_creation_fact} (261201-bot-delete-discovery U1, BR1.4): the selection kind of a bot when it
 * leaves the draft for the first time, with the instant of its creation, written once and erased with the account.
 * Every write on the path of a request receives the {@link TenantScope} (security-design.md SD-1).
 */
@Repository
public class JdbcBotCreationFacts implements CreationFactErasure {

    private final JdbcClient jdbc;

    public JdbcBotCreationFacts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Records the fact once; a second call for the same bot changes nothing. Returns true when it was written. */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean recordOnce(UUID botId, TenantScope scope, SelectionKind kind, Instant createdAt) {
        return jdbc.sql("""
                        insert into bot_creation_fact (bot_id, tenant_id, selection_kind_at_creation, created_at)
                        select :bot, :tenant, :kind, :at
                        where exists (select 1 from bot where bot_id = :bot and tenant_id = :tenant)
                        on conflict (bot_id) do nothing""")
                        .param("bot", botId)
                        .param("tenant", scope.tenantId())
                        .param("kind", kind.name())
                        .param("at", Timestamp.from(createdAt))
                        .update()
                == 1;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int eraseTenant(UUID tenantId) {
        return jdbc.sql("delete from bot_creation_fact where tenant_id = :tenant")
                .param("tenant", tenantId)
                .update();
    }
}
