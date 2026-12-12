package com.memetrade.pnl.domain;

import java.time.Instant;
import java.util.Objects;

/** 261211-canvas-charts U1 (entities.md SeriesPoint): one bucket of the series, its UTC start and its value. */
public record SeriesPoint(Instant at, SeriesValue value) {

    public SeriesPoint {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(value, "value");
    }
}
