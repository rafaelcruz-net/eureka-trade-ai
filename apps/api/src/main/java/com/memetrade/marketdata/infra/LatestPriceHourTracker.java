package com.memetrade.marketdata.infra;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

/**
 * 261211-canvas-charts U3 (NFR8.5; observability-design.md "Medidor da idade da hora mais recente"): the gauge
 * {@code charts_price_latest_hour_age_seconds}, {@code now - (L + 1 h)} in seconds with the injectable clock, computed
 * when the gauge is read, so the age grows even with the pass stopped. {@link HourlyPricePass} updates {@code L} at the
 * end of every pass, the skipped ones included; the gauge is registered only after the first known {@code L}, so an empty
 * table publishes no value (the alarm of a pass without runs covers it). The pass runs only in the worker, so only the
 * worker ever registers it. No label.
 */
@Component
public class LatestPriceHourTracker {

    /** The Micrometer name; exported as {@code charts_price_latest_hour_age_seconds}. */
    public static final String GAUGE = "charts.price.latest.hour.age";

    private static final Duration HOUR = Duration.ofHours(1);

    private final MeterRegistry meters;
    private final Clock clock;
    private final AtomicReference<Instant> latest = new AtomicReference<>();

    public LatestPriceHourTracker(MeterRegistry meters, Clock clock) {
        this.meters = meters;
        this.clock = clock;
    }

    /** Remembers {@code L}; the first known one registers the gauge. An empty table keeps what was known. */
    public void update(Optional<Instant> latestHour) {
        latestHour.ifPresent(hour -> {
            if (latest.getAndSet(hour) == null) {
                Gauge.builder(GAUGE, this, LatestPriceHourTracker::ageSeconds)
                        .baseUnit("seconds")
                        .description("Age of the latest hour of the hourly token price table")
                        .register(meters);
            }
        });
    }

    /** The last {@code L} known; empty before the first. */
    public Optional<Instant> latestHour() {
        return Optional.ofNullable(latest.get());
    }

    /** {@code now - (L + 1 h)} in whole seconds; 0 before the first {@code L}. */
    long ageSeconds() {
        Instant hour = latest.get();
        return hour == null
                ? 0
                : Duration.between(hour.plus(HOUR), clock.instant()).getSeconds();
    }
}
