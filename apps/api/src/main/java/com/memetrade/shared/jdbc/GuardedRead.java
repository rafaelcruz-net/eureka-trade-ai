package com.memetrade.shared.jdbc;

import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261216-web-canvas-fidelity U2 (performance-design.md "Última ordem na lista de bots" and "Patrimônio PAPER"; the
 * pattern of {@code RealEligibilityReader.forCreation}): one read of a module owner under a short statement timeout,
 * inside a SAVEPOINT of the caller's transaction ({@code PROPAGATION_NESTED}; a transaction of its own when the caller
 * has none). Before the read {@code set local statement_timeout} takes the budget and after it {@code to default}, both
 * inside the savepoint: a failure or the timeout (SQLSTATE 57014) rolls back only the savepoint, so the setting is back
 * as before and the caller's transaction stays usable for its next reads (never a 25P02).
 *
 * <p>The failure is never swallowed: {@link #run} throws {@link Failed} with the code ({@code TIMEOUT} or the simple name
 * of the exception), and the owner turns it into its own explicit result (and logs it).
 */
public final class GuardedRead {

    /** The code of a read cancelled by the statement timeout. */
    public static final String TIMEOUT = "TIMEOUT";

    private final JdbcClient jdbc;
    private final TransactionTemplate nested;
    private final long timeoutMillis;

    public GuardedRead(JdbcClient jdbc, PlatformTransactionManager transactions, long timeoutMillis) {
        if (timeoutMillis <= 0) {
            throw new IllegalArgumentException("the statement timeout must be positive");
        }
        this.jdbc = Objects.requireNonNull(jdbc);
        this.nested = new TransactionTemplate(Objects.requireNonNull(transactions));
        this.nested.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
        this.timeoutMillis = timeoutMillis;
    }

    /** Runs {@code read} under the timeout in a savepoint; a failure of the read becomes {@link Failed}. */
    public <T> T run(Supplier<T> read) {
        try {
            return nested.execute(status -> {
                jdbc.sql("set local statement_timeout = " + timeoutMillis).update();
                T result = read.get();
                jdbc.sql("set local statement_timeout to default").update();
                return result;
            });
        } catch (DataAccessException | TransactionException failure) {
            throw new Failed(codeOf(failure), failure);
        }
    }

    /** {@code TIMEOUT} when a cause carries SQLSTATE 57014, otherwise the simple name of the exception. */
    public static String codeOf(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && ReadDeadline.QUERY_CANCELED.equals(sql.getSQLState())) {
                return TIMEOUT;
            }
        }
        return failure.getClass().getSimpleName();
    }

    /** The guarded read failed; {@link #code()} says why, without SQL nor values. */
    public static final class Failed extends RuntimeException {

        private final String code;

        Failed(String code, Throwable cause) {
            super("guarded read failed: " + code, cause);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }
}
