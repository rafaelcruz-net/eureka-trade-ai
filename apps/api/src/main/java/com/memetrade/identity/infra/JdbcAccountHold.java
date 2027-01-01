package com.memetrade.identity.infra;

import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.AccountHold;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@link AccountHold} on PostgreSQL: the lock and the read are two statements, in this order (RD-2). */
@Repository
public class JdbcAccountHold implements AccountHold {

    static final String LOCK_EXCLUSIVE = JdbcAccountStandings.lockOfTheAccount("for no key update");

    private final JdbcClient jdbc;
    private final boolean registrationEnabled;

    public JdbcAccountHold(JdbcClient jdbc, RegistrationProperties registration) {
        this.jdbc = jdbc;
        this.registrationEnabled = registration.enabled();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<AccountFacts> holdExclusively(UUID tenantId, UUID accountId) {
        jdbc.sql(LOCK_EXCLUSIVE)
                .param("user", accountId)
                .param("tenant", tenantId)
                .query((row, number) -> true)
                .optional();
        return JdbcAccountStandings.factsOf(jdbc, registrationEnabled, tenantId, accountId);
    }
}
