package com.memetrade.discovery.infra;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The settings of the automatic discovery (261201-bot-delete-discovery U1, nfr-design/performance-design.md PD-1, PD-2,
 * observability-design.md OD-2), read from {@code application.yml}. A value out of its domain stops the process with a
 * message naming the property.
 *
 * @param refreshInterval period of {@code MarketTokenResolvedRefresher} (60 s)
 * @param sweepInterval period of the full safety sweep of the resolved model (15 min)
 * @param starvationInterval period of {@code DiscoveryStarvationJob} (5 min)
 * @param selectionReadTimeout {@code statement_timeout} of the read before the cycle transaction (1 s)
 */
@ConfigurationProperties("memetrade.discovery")
public record DiscoveryProperties(
        Duration refreshInterval, Duration sweepInterval, Duration starvationInterval, Duration selectionReadTimeout) {

    public static final Duration DEFAULT_REFRESH_INTERVAL = Duration.ofSeconds(60);
    public static final Duration DEFAULT_SWEEP_INTERVAL = Duration.ofMinutes(15);
    public static final Duration DEFAULT_STARVATION_INTERVAL = Duration.ofMinutes(5);
    public static final Duration DEFAULT_SELECTION_READ_TIMEOUT = Duration.ofSeconds(1);

    public DiscoveryProperties {
        refreshInterval = refreshInterval == null ? DEFAULT_REFRESH_INTERVAL : refreshInterval;
        sweepInterval = sweepInterval == null ? DEFAULT_SWEEP_INTERVAL : sweepInterval;
        starvationInterval = starvationInterval == null ? DEFAULT_STARVATION_INTERVAL : starvationInterval;
        selectionReadTimeout = selectionReadTimeout == null ? DEFAULT_SELECTION_READ_TIMEOUT : selectionReadTimeout;
        require(between(refreshInterval, Duration.ofSeconds(10), Duration.ofMinutes(5)), "refresh-interval");
        require(between(sweepInterval, refreshInterval, Duration.ofHours(1)), "sweep-interval");
        require(between(starvationInterval, Duration.ofMinutes(1), Duration.ofMinutes(30)), "starvation-interval");
        require(between(selectionReadTimeout, Duration.ofMillis(100), Duration.ofSeconds(5)), "selection-read-timeout");
    }

    public static DiscoveryProperties defaults() {
        return new DiscoveryProperties(null, null, null, null);
    }

    private static boolean between(Duration value, Duration min, Duration max) {
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }

    private static void require(boolean condition, String property) {
        if (!condition) {
            throw new IllegalArgumentException("memetrade.discovery." + property + " is out of its domain");
        }
    }
}
