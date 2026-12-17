package com.memetrade.pnl.domain;

import com.memetrade.pnl.domain.PnlSnapshotTotal.Reason;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 261216-web-canvas-fidelity U3 (C2; BR3.1, BR3.2; NFR8.18, NFR8.25; performance-design.md "Comparação com o período
 * anterior"): the pure calculator of the comparison with the previous period, without the database. Each end of a
 * window is the snapshot of the whole UTC hour at or before it (rounded down, the same in both windows); the total of a
 * window is snapshot(end) - snapshot(start), in exact decimal. The total is UNKNOWN, never a zero:
 *
 * <ul>
 *   <li>{@code BEFORE_HISTORY} when the start hour is inside the retention and before the first snapshot of the account
 *       (or the account has none);
 *   <li>{@code MISSING_SNAPSHOT} when an end has no snapshot: a gap of the hourly pass, or the start hour older than the
 *       retention, whose snapshot was purged;
 *   <li>{@code UNKNOWN_SNAPSHOT} when the snapshot of an end was written UNKNOWN.
 * </ul>
 *
 * PAPER only: the snapshots are those of the P&L PAPER of the account.
 */
public final class PeriodTotals {

    /** The retention of the snapshots (PAPER_HISTORY of the retention catalog, the purge of the hourly pass). */
    public static final Duration RETENTION = Duration.ofDays(31);

    private PeriodTotals() {}

    /** A window {@code [from, to]} of the comparison, in UTC. */
    public record Window(Instant from, Instant to) {

        public Window {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
        }
    }

    /** The whole UTC hour at or before {@code instant} (rounded down). */
    public static Instant hourOf(Instant instant) {
        return instant.truncatedTo(ChronoUnit.HOURS);
    }

    /** The hours of the snapshots the comparison reads: the four ends of the two windows, rounded down (at most 4). */
    public static Set<Instant> hours(Window current, Window previous) {
        return Set.copyOf(java.util.List.of(
                hourOf(current.from()), hourOf(current.to()), hourOf(previous.from()), hourOf(previous.to())));
    }

    /**
     * The total of one window.
     *
     * @param snapshots the snapshots of the account by their hour (at least the ends of the window, when they exist)
     * @param firstSnapshot the hour of the first snapshot of the account; empty when it has none
     * @param now the instant of the read (the retention is counted from it)
     */
    public static PnlSnapshotTotal total(
            Window window, Map<Instant, SeriesValue> snapshots, Optional<Instant> firstSnapshot, Instant now) {
        Instant start = hourOf(window.from());
        Instant end = hourOf(window.to());
        boolean retained = !start.isBefore(now.minus(RETENTION));
        if (retained && (firstSnapshot.isEmpty() || start.isBefore(firstSnapshot.get()))) {
            return new PnlSnapshotTotal.Unknown(Reason.BEFORE_HISTORY);
        }
        SeriesValue atStart = snapshots.get(start);
        SeriesValue atEnd = snapshots.get(end);
        if (atStart == null || atEnd == null) {
            return new PnlSnapshotTotal.Unknown(Reason.MISSING_SNAPSHOT);
        }
        if (atStart instanceof SeriesValue.Known first && atEnd instanceof SeriesValue.Known last) {
            return new PnlSnapshotTotal.Known(last.amount().subtract(first.amount()));
        }
        return new PnlSnapshotTotal.Unknown(Reason.UNKNOWN_SNAPSHOT);
    }

    /** The two totals, by the same rule. */
    public static PnlPeriodComparison compare(
            Window current,
            Window previous,
            Map<Instant, SeriesValue> snapshots,
            Optional<Instant> firstSnapshot,
            Instant now) {
        return new PnlPeriodComparison(
                total(current, snapshots, firstSnapshot, now), total(previous, snapshots, firstSnapshot, now));
    }

    /** The read of the snapshots failed: both totals unknown, never a zero. */
    public static PnlPeriodComparison unavailable() {
        PnlSnapshotTotal unknown = new PnlSnapshotTotal.Unknown(Reason.UNAVAILABLE);
        return new PnlPeriodComparison(unknown, unknown);
    }
}
