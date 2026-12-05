package com.memetrade.identity.infra;

import com.memetrade.identity.api.FirstLogin;
import com.memetrade.shared.config.ProcessRole;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Contract C10 of 261201-bot-delete-discovery U5 (BR4.1, BR4.5; security-design.md SD-5, SD-7): the first login of
 * every guest account, read ACROSS the tenants for the goals of the beta (api process only). Only BETA_USER users that
 * are not anonymized count; the ADMIN accounts never do. Only the tenant and an instant leave it, never a wallet.
 */
@Repository
@ProcessRole(ProcessRole.Kind.API)
public class JdbcFirstLogin implements FirstLogin {

    private final JdbcClient jdbc;

    public JdbcFirstLogin(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<GuestFirstLogin> guestFirstLogins() {
        return jdbc.sql("""
                        select tenant_id, min(created_at) as first_login_at from app_user
                        where role = 'BETA_USER' and status <> 'ANONYMIZED'
                        group by tenant_id
                        order by first_login_at, tenant_id""")
                .query((rs, row) -> new GuestFirstLogin(
                        rs.getObject("tenant_id", UUID.class),
                        rs.getTimestamp("first_login_at").toInstant()))
                .list();
    }
}
