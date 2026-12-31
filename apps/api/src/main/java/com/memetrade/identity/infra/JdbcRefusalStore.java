package com.memetrade.identity.infra;

import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@link RefusalStore} on PostgreSQL. It exists with the registration on or off, because a deletion needs it. */
@Repository
public class JdbcRefusalStore implements RefusalStore {

    private final JdbcClient jdbc;

    public JdbcRefusalStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void save(UUID tenantId, UUID accountId, RegistrationRefusal reason, Instant now) {
        jdbc.sql("""
                        insert into registration_refusal (user_id, tenant_id, reason, refused_at)
                        values (:user, :tenant, :reason, :now)
                        on conflict (user_id) do update
                          set reason = excluded.reason, refused_at = excluded.refused_at
                        """)
                .param("user", accountId)
                .param("tenant", tenantId)
                .param("reason", reason.name())
                .param("now", Timestamp.from(now))
                .update();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void erase(UUID tenantId, UUID accountId) {
        jdbc.sql("delete from registration_refusal where user_id = :user and tenant_id = :tenant")
                .param("user", accountId)
                .param("tenant", tenantId)
                .update();
    }
}
