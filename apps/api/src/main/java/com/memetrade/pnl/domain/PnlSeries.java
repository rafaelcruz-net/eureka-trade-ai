package com.memetrade.pnl.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 261211-canvas-charts U1 (entities.md PnlSeries, C1): the read view of the P&L PAPER series of one period, built from
 * the snapshots and never stored. Currency always US$; PAPER only, never summed with the REAL.
 *
 * @param firstSnapshotAt the hour of the first snapshot of the account; empty when it has none
 * @param hasPaperBot false only when the account never had a PAPER bot
 * @param points 24 (1D), 168 (7D) or 180 (30D) points in ascending order
 */
public record PnlSeries(
        Period period,
        Bucket bucket,
        Optional<Instant> firstSnapshotAt,
        boolean hasPaperBot,
        List<SeriesPoint> points) {

    public PnlSeries {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(bucket, "bucket");
        Objects.requireNonNull(firstSnapshotAt, "firstSnapshotAt");
        points = List.copyOf(points);
    }

    /** BR2.2: the three periods of the chart, with their exact wire values. */
    public enum Period {
        D1("1D", 24, Bucket.PT1H),
        D7("7D", 168, Bucket.PT1H),
        D30("30D", 180, Bucket.PT4H);

        private final String wire;
        private final int points;
        private final Bucket bucket;

        Period(String wire, int points, Bucket bucket) {
            this.wire = wire;
            this.points = points;
            this.bucket = bucket;
        }

        /** {@code 1D}, {@code 7D} or {@code 30D}. */
        public String wire() {
            return wire;
        }

        public int points() {
            return points;
        }

        public Bucket bucket() {
            return bucket;
        }

        /** The period of an exact wire value (case and spaces included); empty for anything else. */
        public static Optional<Period> parse(String raw) {
            for (Period period : values()) {
                if (period.wire.equals(raw)) {
                    return Optional.of(period);
                }
            }
            return Optional.empty();
        }
    }

    /** The size of a bucket: one hour (1D, 7D) or four hours (30D). */
    public enum Bucket {
        PT1H(Duration.ofHours(1)),
        PT4H(Duration.ofHours(4));

        private final Duration length;

        Bucket(Duration length) {
            this.length = length;
        }

        public Duration length() {
            return length;
        }
    }
}
