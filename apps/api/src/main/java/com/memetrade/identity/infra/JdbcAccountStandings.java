package com.memetrade.identity.infra;

import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.StandingRule;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * {@link AccountStandings} on PostgreSQL (261229-cadastro-usuario U4, SD-1, RD-2). It reads only the switch of the
 * registration, never a key, so the worker has it too.
 */
@Component
public class JdbcAccountStandings implements AccountStandings {

    /** One row by the key of the account; both joins are by primary key (PD-1). */
    static final String READ = """
            select u.role, u.status = 'ACTIVE' as in_use, r.user_id is not null as registered, f.reason
            from app_user u
            left join user_registration r on r.user_id = u.user_id and r.tenant_id = u.tenant_id
            left join registration_refusal f on f.user_id = u.user_id and f.tenant_id = u.tenant_id
            where u.user_id = :user and u.tenant_id = :tenant
            """;

    static final String LOCK_SHARED = lockOfTheAccount("for share");

    private final JdbcClient jdbc;
    private final boolean registrationEnabled;
    private final AccountStandingFailures failures;

    @Autowired
    public JdbcAccountStandings(
            JdbcClient jdbc, RegistrationProperties registration, AccountStandingFailures failures) {
        this(jdbc, registration.enabled(), failures);
    }

    JdbcAccountStandings(JdbcClient jdbc, boolean registrationEnabled, AccountStandingFailures failures) {
        this.jdbc = jdbc;
        this.registrationEnabled = registrationEnabled;
        this.failures = failures;
    }

    @Override
    public AccountStanding standing(UUID tenantId, UUID userId) {
        return registrationEnabled ? read(tenantId, userId) : AccountStanding.ACTIVE;
    }

    @Override
    public AccountStanding standingLocked(UUID tenantId, UUID userId) {
        lockForBuyer(tenantId, userId);
        return standing(tenantId, userId);
    }

    @Override
    public void lockForBuyer(UUID tenantId, UUID userId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("The lock of an account requires an open transaction");
        }
        if (registrationEnabled) {
            counting("lock", () -> jdbc.sql(LOCK_SHARED)
                    .param("user", userId)
                    .param("tenant", tenantId)
                    .query((row, number) -> true)
                    .optional());
        }
    }

    private AccountStanding read(UUID tenantId, UUID userId) {
        return counting("read", () -> factsOf(jdbc, tenantId, userId))
                .map(StandingRule::of)
                .orElseThrow(() -> new AccountStandingUnavailable("The account does not exist"));
    }

    static Optional<AccountFacts> factsOf(JdbcClient jdbc, UUID tenantId, UUID userId) {
        return jdbc.sql(READ)
                .param("user", userId)
                .param("tenant", tenantId)
                .query((row, number) -> new AccountFacts(
                        Role.valueOf(row.getString("role")),
                        row.getBoolean("in_use"),
                        row.getBoolean("registered"),
                        Optional.ofNullable(row.getString("reason")).map(RegistrationRefusal::valueOf)))
                .optional();
    }

    /**
     * The lock of the row of the account, with the limit of the wait in the same trip (NFR8.6). A transaction that
     * already has a limit, as the ones of the cycle, keeps its own.
     */
    static String lockOfTheAccount(String clause) {
        return """
                select limits.applied
                from (select case when current_setting('lock_timeout') = '0'
                                  then set_config('lock_timeout', '2s', true) end as applied) limits
                cross join app_user u
                where u.user_id = :user and u.tenant_id = :tenant
                """ + clause + " of u";
    }

    private <T> T counting(String place, Supplier<T> statement) {
        try {
            return statement.get();
        } catch (DataAccessException failure) {
            failures.record(place, failure);
            throw new AccountStandingUnavailable("The standing of the account could not be read", failure);
        }
    }
}
