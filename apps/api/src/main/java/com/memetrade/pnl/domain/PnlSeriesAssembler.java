package com.memetrade.pnl.domain;

import com.memetrade.pnl.domain.PnlSeries.Bucket;
import com.memetrade.pnl.domain.PnlSeries.Period;
import com.memetrade.pnl.domain.SeriesValue.UnknownReason;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 261211-canvas-charts U1 (BR2.2 to BR2.6, BR2.8; ADR-007; NFR7.7, NFR7.9): builds the series of a period from the
 * snapshots of one account. Pure: the instant comes from the caller (the injectable clock), nothing is read here.
 *
 * <ul>
 *   <li>the last closed hour is the largest hh with hh + 20 min at or before now, so an hour read never changes;
 *   <li>1D and 7D have one point per hour; 30D one per block of 4 h aligned at 00, 04, 08, 12, 16 and 20 h UTC, ending
 *       at the block that holds the last closed hour (the current block is never empty);
 *   <li>an hour takes its snapshot; without one, BEFORE_HISTORY before the first snapshot of the account (or when it has
 *       none), NOT_RECORDED otherwise; nothing is filled in nor interpolated;
 *   <li>a block is KNOWN only when every closed hour of it is KNOWN, worth the last one; otherwise the reason of its
 *       first UNKNOWN hour.
 * </ul>
 */
public final class PnlSeriesAssembler {

    /** ADR-007: the hour hh is readable from hh:20 UTC. */
    public static final Duration READABLE_AFTER = Duration.ofMinutes(20);

    private static final Duration HOUR = Duration.ofHours(1);

    private PnlSeriesAssembler() {}

    /** The hours of snapshots a period reads: {@code from <= hour_start <= to}. */
    public record Range(Instant from, Instant to) {}

    /** BR2.3: the largest whole hour hh with hh + 20 min at or before {@code now}. */
    public static Instant lastClosedHour(Instant now) {
        return now.minus(READABLE_AFTER).truncatedTo(ChronoUnit.HOURS);
    }

    /** The range of hours the series of {@code period} at {@code now} reads. */
    public static Range range(Period period, Instant now) {
        Instant lastHour = lastClosedHour(now);
        Instant lastBucket = bucketStart(period.bucket(), lastHour);
        Instant firstBucket = lastBucket.minus(period.bucket().length().multipliedBy(period.points() - 1L));
        return new Range(firstBucket, lastHour);
    }

    /**
     * The series of {@code period} at {@code now}.
     *
     * @param snapshots the snapshots of the account (others, outside the range, are ignored)
     * @param firstSnapshotAt the hour of the first snapshot of the account, empty when it has none
     * @param hasPaperBot whether the account has or had a PAPER bot
     */
    public static PnlSeries assemble(
            Period period,
            Instant now,
            List<PnlSnapshot> snapshots,
            Optional<Instant> firstSnapshotAt,
            boolean hasPaperBot) {
        Instant lastHour = lastClosedHour(now);
        Range range = range(period, now);
        Map<Instant, SeriesValue> byHour = new HashMap<>();
        for (PnlSnapshot snapshot : snapshots) {
            byHour.put(snapshot.hourStart(), snapshot.value());
        }
        List<SeriesPoint> points = new ArrayList<>(period.points());
        Duration length = period.bucket().length();
        for (Instant bucket = range.from(); !bucket.isAfter(range.to()); bucket = bucket.plus(length)) {
            points.add(new SeriesPoint(bucket, bucketValue(bucket, length, lastHour, byHour, firstSnapshotAt)));
        }
        return new PnlSeries(period, period.bucket(), firstSnapshotAt, hasPaperBot, points);
    }

    /** BR2.6: the value of the bucket from its closed hours (one hour for PT1H). */
    private static SeriesValue bucketValue(
            Instant bucket,
            Duration length,
            Instant lastHour,
            Map<Instant, SeriesValue> byHour,
            Optional<Instant> firstSnapshotAt) {
        SeriesValue last = null;
        Instant end = bucket.plus(length);
        for (Instant hour = bucket; hour.isBefore(end) && !hour.isAfter(lastHour); hour = hour.plus(HOUR)) {
            SeriesValue value = hourValue(hour, byHour, firstSnapshotAt);
            if (value instanceof SeriesValue.Unknown) {
                return value;
            }
            last = value;
        }
        if (last == null) {
            throw new IllegalStateException("A bucket of the series always has a closed hour");
        }
        return last;
    }

    /** BR2.4, BR2.5: the snapshot of the hour, or why there is none. */
    private static SeriesValue hourValue(
            Instant hour, Map<Instant, SeriesValue> byHour, Optional<Instant> firstSnapshotAt) {
        SeriesValue value = byHour.get(hour);
        if (value != null) {
            return value;
        }
        boolean beforeHistory = firstSnapshotAt.map(hour::isBefore).orElse(true);
        return new SeriesValue.Unknown(beforeHistory ? UnknownReason.BEFORE_HISTORY : UnknownReason.NOT_RECORDED);
    }

    /** The start of the bucket that holds {@code hour}: the hour itself, or its block of 4 h aligned at 00 UTC. */
    private static Instant bucketStart(Bucket bucket, Instant hour) {
        if (bucket == Bucket.PT1H) {
            return hour;
        }
        Instant day = hour.truncatedTo(ChronoUnit.DAYS);
        long hours = Duration.between(day, hour).toHours();
        return day.plus(Duration.ofHours(hours - hours % 4));
    }
}
