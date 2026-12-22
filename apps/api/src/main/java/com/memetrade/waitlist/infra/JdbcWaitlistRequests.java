package com.memetrade.waitlist.infra;

import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.web.KeysetCursor;
import com.memetrade.waitlist.api.WaitlistPageView;
import com.memetrade.waitlist.api.WaitlistRequestView;
import com.memetrade.waitlist.api.WaitlistRequests;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link WaitlistRequests} on {@code waitlist_request} (PD-2, SD-7): keyset pages over the index of the instant and the
 * identifier, reading one row beyond the limit to know whether there is a next page (at most 101). The term is the one
 * of the settings, so what the purge is about to delete is already invisible here.
 */
@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class JdbcWaitlistRequests implements WaitlistRequests {

    static final int MAX_LIMIT = 100;

    static final String FIRST_PAGE = """
            select request_id, email, requested_at from waitlist_request
            where requested_at > :expiredAt
            order by requested_at, request_id
            limit :rows
            """;

    static final String NEXT_PAGE = """
            select request_id, email, requested_at from waitlist_request
            where requested_at > :expiredAt and (requested_at, request_id) > (:at, :id)
            order by requested_at, request_id
            limit :rows
            """;

    private static final String CURSOR_SCOPE = "waitlist-requests";

    private final JdbcClient jdbc;
    private final Duration retention;
    private final Clock clock;

    public JdbcWaitlistRequests(JdbcClient jdbc, WaitlistProperties properties, Clock clock) {
        this.jdbc = jdbc;
        this.retention = properties.retention();
        this.clock = clock;
    }

    @Override
    public WaitlistPageView list(Optional<String> cursor, int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw ApiException.validation("limit", "Must be between 1 and " + MAX_LIMIT + ".");
        }
        Optional<KeysetCursor> after = cursor.map(text -> KeysetCursor.decode(text, CURSOR_SCOPE));
        JdbcClient.StatementSpec query = jdbc.sql(after.isPresent() ? NEXT_PAGE : FIRST_PAGE)
                .param("expiredAt", expiredAt())
                .param("rows", limit + 1);
        if (after.isPresent()) {
            query = query.param("at", Timestamp.from(after.get().at()))
                    .param("id", after.get().id());
        }
        List<WaitlistRequestView> rows = query.query(JdbcWaitlistRequests::view).list();
        if (rows.size() <= limit) {
            return new WaitlistPageView(rows, Optional.empty());
        }
        WaitlistRequestView last = rows.get(limit - 1);
        return new WaitlistPageView(
                rows.subList(0, limit),
                Optional.of(new KeysetCursor(last.requestedAt(), last.requestId()).encode(CURSOR_SCOPE)));
    }

    @Override
    public Optional<WaitlistRequestView> find(UUID requestId) {
        return jdbc.sql("""
                        select request_id, email, requested_at from waitlist_request
                        where request_id = :id and requested_at > :expiredAt
                        """)
                .param("id", requestId)
                .param("expiredAt", expiredAt())
                .query(JdbcWaitlistRequests::view)
                .optional();
    }

    @Override
    public boolean delete(UUID requestId) {
        return jdbc.sql("delete from waitlist_request where request_id = :id")
                        .param("id", requestId)
                        .update()
                == 1;
    }

    private Timestamp expiredAt() {
        return Timestamp.from(clock.instant().minus(retention));
    }

    private static WaitlistRequestView view(ResultSet row, int number) throws SQLException {
        Instant requestedAt = row.getTimestamp("requested_at").toInstant();
        return new WaitlistRequestView(row.getObject("request_id", UUID.class), row.getString("email"), requestedAt);
    }
}
