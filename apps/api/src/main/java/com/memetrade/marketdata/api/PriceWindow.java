package com.memetrade.marketdata.api;

import java.time.Duration;
import java.util.Optional;

/**
 * 261211-canvas-charts U3, C4 and C6 (BR3.1, BR4.1): the window of the price series of the token detail. {@code 1h} and
 * {@code 4h} are 12 and 48 buckets of 5 minutes read from the samples; {@code 1D} is the 24 hours of the hourly price
 * table. The wire value is case-sensitive: {@code 1d} and {@code 5m} are no window.
 */
public enum PriceWindow {
    H1("1h", 12, Duration.ofMinutes(5)),
    H4("4h", 48, Duration.ofMinutes(5)),
    D1("1D", 24, Duration.ofHours(1));

    private final String wire;
    private final int points;
    private final Duration bucket;

    PriceWindow(String wire, int points, Duration bucket) {
        this.wire = wire;
        this.points = points;
        this.bucket = bucket;
    }

    /** The value of the query parameter and of the field {@code window} of C4: {@code 1h}, {@code 4h} or {@code 1D}. */
    public String wire() {
        return wire;
    }

    /** How many points the series always has: 12, 48 or 24 (BR3.1). */
    public int points() {
        return points;
    }

    /** The length of one bucket: 5 minutes ({@code PT5M}) or one hour ({@code PT1H}). */
    public Duration bucket() {
        return bucket;
    }

    /** The window of an exact wire value; empty for anything else, never a guess. */
    public static Optional<PriceWindow> parse(String wire) {
        if (wire == null) {
            return Optional.empty();
        }
        for (PriceWindow window : values()) {
            if (window.wire.equals(wire)) {
                return Optional.of(window);
            }
        }
        return Optional.empty();
    }
}
