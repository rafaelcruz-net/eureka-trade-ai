package com.memetrade.scanner.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.PriceChangeReason;
import com.memetrade.marketdata.api.TrendDirection;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U2, Step 9 (NFR8.1 to NFR8.3, NFR13.1): the three counters, their names and labels, only enums
 * (never a token, a mint nor an account).
 */
class ScannerMetricsTest {

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

    @Test
    void theReadsOfTheTrendAreCountedByResult() {
        ScannerMetrics.trendRead(meters, ScannerMetrics.TrendResult.OK);
        ScannerMetrics.trendRead(meters, ScannerMetrics.TrendResult.OK);
        ScannerMetrics.trendRead(meters, ScannerMetrics.TrendResult.RATE_LIMITED);
        ScannerMetrics.trendRead(meters, ScannerMetrics.TrendResult.INVALID);
        ScannerMetrics.trendRead(meters, ScannerMetrics.TrendResult.ERROR);

        assertThat(meters.counter("scanner.trend.reads", "result", "ok").count())
                .isEqualTo(2.0);
        assertThat(meters.counter("scanner.trend.reads", "result", "rate_limited")
                        .count())
                .isEqualTo(1.0);
        assertThat(meters.counter("scanner.trend.reads", "result", "invalid").count())
                .isEqualTo(1.0);
        assertThat(meters.counter("scanner.trend.reads", "result", "error").count())
                .isEqualTo(1.0);
    }

    @Test
    void eachChangeIsCountedByStatusAndReasonWithNoneForKnown() {
        ScannerMetrics.change24h(meters, new PriceChange.Known(new BigDecimal("0.1"), Instant.EPOCH));
        ScannerMetrics.change24h(meters, new PriceChange.Unknown(PriceChangeReason.NO_REFERENCE));
        ScannerMetrics.change24h(meters, new PriceChange.Unknown(PriceChangeReason.NO_REFERENCE));

        assertThat(meters.counter("scanner.change24h", "status", "KNOWN", "reason", "NONE")
                        .count())
                .isEqualTo(1.0);
        assertThat(meters.counter("scanner.change24h", "status", "UNKNOWN", "reason", "NO_REFERENCE")
                        .count())
                .isEqualTo(2.0);
    }

    @Test
    void eachTrendIsCountedByDirectionAndEveryLabelIsAnEnum() {
        for (TrendDirection direction : TrendDirection.values()) {
            ScannerMetrics.direction(meters, direction);
        }
        ScannerMetrics.trendRead(meters, ScannerMetrics.TrendResult.OK);
        ScannerMetrics.change24h(meters, new PriceChange.Unknown(PriceChangeReason.NO_CURRENT_PRICE));

        assertThat(meters.counter("scanner.trend.directions", "direction", "UP").count())
                .isEqualTo(1.0);
        Set<String> keys = meters.getMeters().stream()
                .map(Meter::getId)
                .flatMap(id -> id.getTags().stream())
                .map(tag -> tag.getKey())
                .collect(Collectors.toSet());
        assertThat(keys).containsExactlyInAnyOrder("result", "status", "reason", "direction");
    }
}
