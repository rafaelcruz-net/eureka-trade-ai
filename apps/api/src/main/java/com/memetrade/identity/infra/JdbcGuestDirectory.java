package com.memetrade.identity.infra;

import com.memetrade.identity.domain.standing.GuestDirectory;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** {@link GuestDirectory} on PostgreSQL. */
@Repository
public class JdbcGuestDirectory implements GuestDirectory {

    private final JdbcClient jdbc;

    public JdbcGuestDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<UUID> tenantOf(UUID accountId) {
        return jdbc.sql("""
                        select tenant_id from app_user
                        where user_id = :user and role = 'BETA_USER' and status = 'ACTIVE'
                        """).param("user", accountId).query(UUID.class).optional();
    }
}
