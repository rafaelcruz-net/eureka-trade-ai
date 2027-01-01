package com.memetrade.identity.infra;

import com.memetrade.identity.api.AccountBlocksUnavailable;
import com.memetrade.identity.domain.standing.AccountBlockStore;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** {@link AccountBlockStore} on PostgreSQL. It exists with the registration on or off. */
@Repository
public class JdbcAccountBlockStore implements AccountBlockStore {

    private final JdbcClient jdbc;
    private final TransactionTemplate savepoint;

    public JdbcAccountBlockStore(JdbcClient jdbc, PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.savepoint = new TransactionTemplate(transactions);
        this.savepoint.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
    }

    @Override
    public Optional<UUID> tenantOf(UUID accountId) {
        return jdbc.sql("select tenant_id from app_user where user_id = :user")
                .param("user", accountId)
                .query(UUID.class)
                .optional();
    }

    /** Inside a savepoint, so that no later failure of the transaction has the row, with the reason, as its cause. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void insert(UUID tenantId, UUID accountId, String reason, UUID adminId, Instant now) {
        try {
            savepoint.executeWithoutResult(status -> jdbc.sql("""
                            insert into account_block (user_id, tenant_id, reason, admin_id, blocked_at)
                            values (:user, :tenant, :reason, :admin, :now)
                            """)
                    .param("user", accountId)
                    .param("tenant", tenantId)
                    .param("reason", reason)
                    .param("admin", adminId)
                    .param("now", Timestamp.from(now))
                    .update());
        } catch (DataAccessException failure) {
            throw new AccountBlocksUnavailable(sqlState(failure));
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void erase(UUID tenantId, UUID accountId) {
        jdbc.sql("delete from account_block where user_id = :user and tenant_id = :tenant")
                .param("user", accountId)
                .param("tenant", tenantId)
                .update();
    }

    private static String sqlState(DataAccessException failure) {
        return failure.getMostSpecificCause() instanceof SQLException sql ? sql.getSQLState() : null;
    }
}
