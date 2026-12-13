package com.memetrade.marketdata.infra;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 261211-canvas-charts U2 (NFR1.12, reliability-design.md): the settings of the price history reads of MarketData,
 * read from {@code application.yml}. A value out of its domain stops the process with a message naming the property;
 * the api also checks it in {@code RuntimeSettingsGuard} before the context starts.
 *
 * @param trendReadTimeout the {@code statement_timeout} of the trend query, 1 s to 5 s (2 s by default), above the p95
 *     of 1 s so only an abnormal query is cut
 */
@ConfigurationProperties("memetrade.marketdata")
public record PriceHistoryProperties(Duration trendReadTimeout) {

    public static final String TREND_READ_TIMEOUT_PROPERTY = "memetrade.marketdata.trend-read-timeout";
    public static final Duration DEFAULT_TREND_READ_TIMEOUT = Duration.ofSeconds(2);
    public static final Duration MIN_TREND_READ_TIMEOUT = Duration.ofSeconds(1);
    public static final Duration MAX_TREND_READ_TIMEOUT = Duration.ofSeconds(5);

    public PriceHistoryProperties {
        trendReadTimeout = trendReadTimeout == null ? DEFAULT_TREND_READ_TIMEOUT : trendReadTimeout;
        if (trendReadTimeout.compareTo(MIN_TREND_READ_TIMEOUT) < 0
                || trendReadTimeout.compareTo(MAX_TREND_READ_TIMEOUT) > 0) {
            throw new IllegalArgumentException(
                    TREND_READ_TIMEOUT_PROPERTY + " is out of range: expected a duration between 1s and 5s");
        }
    }

    public static PriceHistoryProperties defaults() {
        return new PriceHistoryProperties(null);
    }
}
