package com.memetrade.sitevisits.infra;

import com.memetrade.sitevisits.domain.SiteVisitStorageException;
import com.memetrade.sitevisits.domain.SiteVisitStore;
import java.sql.SQLException;
import java.time.LocalDate;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * {@link SiteVisitStore} on {@code site_visit_day} (PD-1): one command, so the database itself resolves simultaneous
 * visits, the first of the day included. It has at most {@value #TIMEOUT_SECONDS} s in the database.
 */
@Repository
public class JdbcSiteVisitStore implements SiteVisitStore {

    static final int TIMEOUT_SECONDS = 2;

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    public JdbcSiteVisitStore(JdbcClient jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setTimeout(TIMEOUT_SECONDS);
    }

    @Override
    public void addOne(LocalDate utcDay) {
        try {
            transactions.executeWithoutResult(
                    status -> jdbc.sql("""
                            insert into site_visit_day (day, visits) values (:day, 1)
                            on conflict (day) do update set visits = site_visit_day.visits + 1
                            """).param("day", utcDay).update());
        } catch (DataAccessException | TransactionException failure) {
            throw new SiteVisitStorageException(sqlState(failure));
        }
    }

    private static String sqlState(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException database && database.getSQLState() != null) {
                return database.getSQLState();
            }
        }
        return null;
    }
}
