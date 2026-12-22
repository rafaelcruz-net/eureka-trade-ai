package com.memetrade.waitlist;

import com.memetrade.testsupport.AbstractPostgresIT;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Rows of the two tables of the waitlist, for the integration tests (e-mails of example.com only). */
public final class WaitlistTables {

    private WaitlistTables() {}

    /** Empties both tables with the owner login: the application login can never delete a daily total. */
    public static void clear() {
        AbstractPostgresIT.connect(AbstractPostgresIT.OWNER)
                .sql("truncate waitlist_request, waitlist_daily_total")
                .update();
    }

    public static UUID insert(JdbcClient jdbc, String email, Instant requestedAt) {
        UUID id = UUID.randomUUID();
        jdbc.sql("insert into waitlist_request (request_id, email, requested_at) values (:id, :email, :at)")
                .param("id", id)
                .param("email", email)
                .param("at", Timestamp.from(requestedAt))
                .update();
        return id;
    }

    /** {@code count} rows of {@code <prefix>-<n>@example.com}, all with the same instant. */
    public static void insertMany(JdbcClient jdbc, String prefix, int count, Instant requestedAt) {
        jdbc.sql("""
                        insert into waitlist_request (request_id, email, requested_at)
                        select gen_random_uuid(), :prefix || '-' || n || '@example.com', :at
                        from generate_series(1, :count) as n
                        """)
                .param("prefix", prefix)
                .param("at", Timestamp.from(requestedAt))
                .param("count", count)
                .update();
    }

    public static long requests(JdbcClient jdbc) {
        return jdbc.sql("select count(*) from waitlist_request")
                .query(Long.class)
                .single();
    }

    public static boolean exists(JdbcClient jdbc, UUID requestId) {
        return jdbc.sql("select count(*) from waitlist_request where request_id = :id")
                        .param("id", requestId)
                        .query(Long.class)
                        .single()
                == 1;
    }

    /** The total of a UTC day; 0 when the day has no row. */
    public static int total(JdbcClient jdbc, LocalDate day) {
        return jdbc.sql("select new_requests from waitlist_daily_total where day = :day")
                .param("day", day)
                .query(Integer.class)
                .optional()
                .orElse(0);
    }
}
