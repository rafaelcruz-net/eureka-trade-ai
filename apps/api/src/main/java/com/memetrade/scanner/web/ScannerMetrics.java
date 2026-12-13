package com.memetrade.scanner.web;

import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.TrendDirection;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * 261211-canvas-charts U2 (NFR8.1 to NFR8.3, observability-design.md): the counters of the 24 h change and of the trend,
 * in the pattern of {@code charts.series.reads} of the U1 (dotted names, exported as {@code scanner_trend_reads_total},
 * {@code scanner_change24h_total} and {@code scanner_trend_directions_total}). Labels are only enums: never the token,
 * the mint, the list asked nor the account.
 */
final class ScannerMetrics {

    static final String TREND_READS = "scanner.trend.reads";
    static final String CHANGE_24H = "scanner.change24h";
    static final String TREND_DIRECTIONS = "scanner.trend.directions";

    /** The closed list of results of a read of the trend. */
    enum TrendResult {
        OK,
        RATE_LIMITED,
        INVALID,
        ERROR;

        String label() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private ScannerMetrics() {}

    static void trendRead(MeterRegistry meters, TrendResult result) {
        meters.counter(TREND_READS, "result", result.label()).increment();
    }

    /** One unit per change delivered on a line; {@code reason="NONE"} for a KNOWN change. */
    static void change24h(MeterRegistry meters, PriceChange change) {
        switch (change) {
            case PriceChange.Known ignored ->
                meters.counter(CHANGE_24H, "status", "KNOWN", "reason", "NONE").increment();
            case PriceChange.Unknown unknown ->
                meters.counter(
                                CHANGE_24H,
                                "status",
                                "UNKNOWN",
                                "reason",
                                unknown.reason().name())
                        .increment();
        }
    }

    /** One unit per trend delivered. */
    static void direction(MeterRegistry meters, TrendDirection direction) {
        meters.counter(TREND_DIRECTIONS, "direction", direction.name()).increment();
    }
}
