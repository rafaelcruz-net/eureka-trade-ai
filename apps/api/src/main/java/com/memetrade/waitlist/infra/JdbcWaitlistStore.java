package com.memetrade.waitlist.infra;

import com.memetrade.waitlist.domain.InviteRequest;
import com.memetrade.waitlist.domain.WaitlistStorageException;
import com.memetrade.waitlist.domain.WaitlistStore;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * {@link WaitlistStore} on {@code waitlist_request} and {@code waitlist_daily_total} (PD-1, PD-3). There is no read
 * before the write, so two simultaneous sends of one e-mail never become an error of the database. Each command has at
 * most {@value #TIMEOUT_SECONDS} s in the database.
 */
@Repository
public class JdbcWaitlistStore implements WaitlistStore {

    static final int TIMEOUT_SECONDS = 2;

    static final String INSERT_OR_REPLACE_EXPIRED = """
            insert into waitlist_request (request_id, email, requested_at)
            values (:id, :email, :requestedAt)
            on conflict (email) do update
              set request_id = excluded.request_id, requested_at = excluded.requested_at
              where waitlist_request.requested_at <= :expiredAt
            """;

    static final String EXPIRED_BATCH = """
            select request_id from waitlist_request
            where requested_at <= :expiredAt
            order by requested_at, request_id
            limit :limit
            for update skip locked
            """;

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    public JdbcWaitlistStore(JdbcClient jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setTimeout(TIMEOUT_SECONDS);
    }

    @Override
    public boolean save(InviteRequest request, Instant expiredAt) {
        return hidingThePerson(() -> transactions.execute(status -> {
            if (insertOrReplaceExpired(request, expiredAt) == 0) {
                return false;
            }
            addOneToTheDay(LocalDate.ofInstant(request.requestedAt(), ZoneOffset.UTC));
            return true;
        }));
    }

    private int insertOrReplaceExpired(InviteRequest request, Instant expiredAt) {
        return jdbc.sql(INSERT_OR_REPLACE_EXPIRED)
                .param("id", request.requestId())
                .param("email", request.email().value())
                .param("requestedAt", Timestamp.from(request.requestedAt()))
                .param("expiredAt", Timestamp.from(expiredAt))
                .update();
    }

    private void addOneToTheDay(LocalDate day) {
        jdbc.sql("""
                        insert into waitlist_daily_total (day, new_requests) values (:day, 1)
                        on conflict (day) do update set new_requests = waitlist_daily_total.new_requests + 1
                        """).param("day", day).update();
    }

    @Override
    public int deleteExpired(Instant expiredAt, int limit) {
        return hidingThePerson(() -> transactions.execute(
                status -> jdbc.sql("delete from waitlist_request where request_id in (" + EXPIRED_BATCH + ")")
                        .param("expiredAt", Timestamp.from(expiredAt))
                        .param("limit", limit)
                        .update()));
    }

    /** SD-5: a failure of the database leaves here only as its SQLState, with neither its message nor its cause. */
    private static <T> T hidingThePerson(Supplier<T> command) {
        try {
            return command.get();
        } catch (DataAccessException | TransactionException failure) {
            throw new WaitlistStorageException(sqlState(failure));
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
