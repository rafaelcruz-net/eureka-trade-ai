package com.memetrade.marketdata.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * 261211-canvas-charts U2, C6 (BR2.1): one point of a trend, the last valid sample of one UTC hour; {@code at} is the
 * observation time of that sample (not the start of the hour) and {@code price} its exact value.
 */
public record TrendPoint(Instant at, BigDecimal price) {

    public TrendPoint {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(price, "price");
    }
}
