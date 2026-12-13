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

    /** 261211-canvas-charts U3 (NFR8.6): the reads of the price series, exported as {@code charts_price_reads_total}. */
    static final String PRICE_READS = "charts.price.reads";

    /** The label {@code window} when the window did not arrive valid. */
    static final String NO_WINDOW = "none";

    /** The closed list of results of a read of the price series. */
    enum PriceResult {
        OK,
        NOT_FOUND,
        INVALID,
        RATE_LIMITED,
        ERROR;

        String label() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private ScannerMetrics() {}

    /**
     * 261211-canvas-charts U3 (NFR8.6, NFR13.2): one read of the price series; {@code window} is already a label, one
     * of {@code 1h}, {@code 4h}, {@code 1D} or {@code none}, never the value received.
     */
    static void priceRead(MeterRegistry meters, PriceResult result, String window) {
        meters.counter(PRICE_READS, "result", result.label(), "window", window).increment();
    }

    /**
     * The label of the raw values of {@code window}: the value when there is exactly one and it is exactly {@code 1h},
     * {@code 4h} or {@code 1D}; {@code none} for an absent, empty, repeated or any other value.
     */
    static String windowLabel(String[] values) {
        if (values == null || values.length != 1) {
            return NO_WINDOW;
        }
        return com.memetrade.marketdata.api.PriceWindow.parse(values[0])
                .map(com.memetrade.marketdata.api.PriceWindow::wire)
                .orElse(NO_WINDOW);
    }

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
