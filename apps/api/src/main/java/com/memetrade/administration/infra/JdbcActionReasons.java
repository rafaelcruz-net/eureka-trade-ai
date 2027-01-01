package com.memetrade.administration.infra;

import com.memetrade.administration.api.AdminActionReasons;
import com.memetrade.administration.domain.ActionReasonStorageException;
import com.memetrade.administration.domain.ActionReasonStore;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** The table {@code admin_action_reason}: written with the action, read by nobody and erased with the account. */
@Repository
public class JdbcActionReasons implements ActionReasonStore, AdminActionReasons {

    private final JdbcClient jdbc;
    private final TransactionTemplate savepoint;

    public JdbcActionReasons(JdbcClient jdbc, PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.savepoint = new TransactionTemplate(transactions);
        this.savepoint.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
    }

    /**
     * The command is inside a savepoint: in an aborted transaction the driver gives the first failure, with the whole
     * row, as the cause of the failure of the next command, and the caller still has one, the release of its key.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(ActionReason reason) {
        try {
            savepoint.executeWithoutResult(status -> jdbc.sql("""
                            insert into admin_action_reason (reason_id, tenant_id, user_id, action, reason, admin_id,
                                                             created_at)
                            values (:id, :tenant, :user, :action, :reason, :admin, :at)
                            """)
                    .param("id", UUID.randomUUID())
                    .param("tenant", reason.tenantId())
                    .param("user", reason.accountId())
                    .param("action", reason.action().name())
                    .param("reason", reason.reason().text())
                    .param("admin", reason.adminId())
                    .param("at", Timestamp.from(reason.recordedAt()))
                    .update());
        } catch (DataAccessException failure) {
            throw new ActionReasonStorageException(sqlState(failure));
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void erase(UUID tenantId, UUID userId) {
        jdbc.sql("delete from admin_action_reason where tenant_id = :tenant and user_id = :user")
                .param("tenant", tenantId)
                .param("user", userId)
                .update();
    }

    private static String sqlState(DataAccessException failure) {
        return failure.getMostSpecificCause() instanceof SQLException sql ? sql.getSQLState() : null;
    }
}
