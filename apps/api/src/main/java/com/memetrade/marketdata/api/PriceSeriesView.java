package com.memetrade.marketdata.api;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 261211-canvas-charts U3, C6 (entities.md PriceSeriesView; BR3.1, BR3.5, BR3.6): the price series of one token in one
 * window, built at the instant of the read and never stored. Exactly {@link PriceWindow#points()} points in ascending
 * order of {@code at}, without a hole between buckets; {@code firstPointAt} is the {@code at} of the first KNOWN point
 * and is empty without one; the direction comes from the one rule of the trend (U2).
 */
public record PriceSeriesView(
        PriceWindow window, Optional<Instant> firstPointAt, TrendDirection direction, List<PriceSeriesPoint> points) {

    public PriceSeriesView {
        Objects.requireNonNull(window, "window");
        Objects.requireNonNull(firstPointAt, "firstPointAt");
        Objects.requireNonNull(direction, "direction");
        points = List.copyOf(points);
        if (points.size() != window.points()) {
            throw new IllegalArgumentException(
                    "A series of the window " + window.wire() + " has " + window.points() + " points");
        }
    }

    /** The length of one bucket of the series: {@code PT5M} for 1h and 4h, {@code PT1H} for 1D. */
    public Duration bucket() {
        return window.bucket();
    }
}
