package com.memetrade.pnl.infra;

import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 261211-canvas-charts U1 (BR1.4, BR2.4, BR3.1; NFR1.4, NFR5.2, NFR7.4): the table {@code pnl_snapshot} of the pnl
 * module. Every read filters by tenant and person and reads a range of the primary key; the write never replaces a
 * snapshot ({@code ON CONFLICT DO NOTHING}); the purge deletes one batch of the hours older than a cutoff. It takes part
 * in the transaction of the caller.
 */
@Repository
public class JdbcPnlSnapshotStore {

    private final JdbcClient jdbc;

    public JdbcPnlSnapshotStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Writes the snapshot unless the hour of the account already has one.
     *
     * @return true when written; false when the hour already had a snapshot (counted as already written, no error)
     */
    public boolean write(PnlSnapshot snapshot) {
        BigDecimal amount = null;
        String reason = null;
        String status;
        switch (snapshot.value()) {
            case SeriesValue.Known known -> {
                status = "KNOWN";
                amount = known.amount();
            }
            case SeriesValue.Unknown unknown -> {
                status = "UNKNOWN";
                reason = unknown.reason().name();
            }
        }
        int written = jdbc.sql("""
                        insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason,
                          recorded_at)
                        values (:tenant, :user, :hour, 'PAPER', :status, :amount, :reason, :recorded)
                        on conflict (tenant_id, user_id, hour_start) do nothing""")
                .param("tenant", snapshot.tenantId())
                .param("user", snapshot.userId())
                .param("hour", Timestamp.from(snapshot.hourStart()))
                .param("status", status)
                .param("amount", amount)
                .param("reason", reason)
                .param("recorded", Timestamp.from(snapshot.recordedAt()))
                .update();
        return written == 1;
    }

    /** Whether the hour of the account already has a snapshot (by the primary key). */
    public boolean hasSnapshot(UUID tenantId, UUID userId, Instant hourStart) {
        return Boolean.TRUE.equals(jdbc.sql("""
                        select exists (select 1 from pnl_snapshot
                                       where tenant_id = :tenant and user_id = :user and hour_start = :hour)""")
                .param("tenant", tenantId)
                .param("user", userId)
                .param("hour", Timestamp.from(hourStart))
                .query(Boolean.class)
                .single());
    }

    /** The snapshots of the account with {@code from <= hour_start <= to}, in ascending order; at most 744 rows. */
    public List<PnlSnapshot> range(UUID tenantId, UUID userId, Instant from, Instant to) {
        return jdbc.sql("""
                        select tenant_id, user_id, hour_start, status, amount, unknown_reason, recorded_at
                        from pnl_snapshot
                        where tenant_id = :tenant and user_id = :user and hour_start between :from and :to
                        order by hour_start""")
                .param("tenant", tenantId)
                .param("user", userId)
                .param("from", Timestamp.from(from))
                .param("to", Timestamp.from(to))
                .query((rs, row) -> snapshot(rs))
                .list();
    }

    /**
     * 261216-web-canvas-fidelity U3 (C2; NFR8.18): only the snapshots of the given whole hours of the account (the ends
     * of the two windows of the comparison, at most 4), by the primary key; an hour without a snapshot is absent.
     */
    public java.util.Map<Instant, PnlSnapshot> pointsAt(UUID tenantId, UUID userId, java.util.Set<Instant> hours) {
        java.util.Map<Instant, PnlSnapshot> points = new java.util.HashMap<>();
        if (hours.isEmpty()) {
            return points;
        }
        jdbc.sql("""
                        select tenant_id, user_id, hour_start, status, amount, unknown_reason, recorded_at
                        from pnl_snapshot
                        where tenant_id = :tenant and user_id = :user
                          and hour_start = any(cast(:hours as timestamptz[]))""")
                .param("tenant", tenantId)
                .param("user", userId)
                // ISO 8601 instants with their Z offset: the cast never depends on the zone of the session.
                .param("hours", hours.stream().map(Instant::toString).toArray(String[]::new))
                .query((rs, row) -> snapshot(rs))
                .list()
                .forEach(point -> points.put(point.hourStart(), point));
        return points;
    }

    /** The hour of the first snapshot of the account; empty when it has none. */
    public Optional<Instant> firstSnapshotAt(UUID tenantId, UUID userId) {
        return jdbc.sql("""
                        select hour_start from pnl_snapshot where tenant_id = :tenant and user_id = :user
                        order by hour_start limit 1""")
                .param("tenant", tenantId)
                .param("user", userId)
                .query(Timestamp.class)
                .optional()
                .map(Timestamp::toInstant);
    }

    /**
     * BR3.1: deletes at most {@code batch} snapshots with {@code hour_start < cutoff}, of every account (the purge of
     * the retention, no tenant input, no row returned).
     *
     * @return the rows deleted
     */
    public int purgeBefore(Instant cutoff, int batch) {
        return jdbc.sql("""
                        delete from pnl_snapshot where ctid in (
                          select ctid from pnl_snapshot where hour_start < :cutoff limit :batch)""")
                .param("cutoff", Timestamp.from(cutoff))
                .param("batch", batch)
                .update();
    }

    /** Limits a statement of the current transaction to wait at most 1 s for a lock (NFR7.3). */
    public void lockTimeoutOfOneSecond() {
        jdbc.sql("set local lock_timeout = '1s'").update();
    }

    private static PnlSnapshot snapshot(ResultSet rs) throws SQLException {
        SeriesValue value = "KNOWN".equals(rs.getString("status"))
                ? new SeriesValue.Known(rs.getBigDecimal("amount"))
                : new SeriesValue.Unknown(SeriesValue.UnknownReason.valueOf(rs.getString("unknown_reason")));
        return new PnlSnapshot(
                rs.getObject("tenant_id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getTimestamp("hour_start").toInstant(),
                value,
                rs.getTimestamp("recorded_at").toInstant());
    }
}
