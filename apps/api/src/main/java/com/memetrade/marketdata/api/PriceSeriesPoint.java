package com.memetrade.marketdata.api;

import java.time.Instant;
import java.util.Objects;

/**
 * 261211-canvas-charts U3, C6 (entities.md PriceSeriesPoint): one bucket of the price series; {@code at} is the start of
 * the bucket (5 minutes or one hour), never the instant of the chosen sample, so the series has a fixed step.
 */
public record PriceSeriesPoint(Instant at, PriceSeriesValue value) {

    public PriceSeriesPoint {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(value, "value");
    }
}
