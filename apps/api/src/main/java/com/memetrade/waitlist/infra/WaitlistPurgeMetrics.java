package com.memetrade.waitlist.infra;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Metrics of the purge (OD-3): {@code waitlist_purge_runs_total{result}}, {@code waitlist_purged_total} and
 * {@code waitlist_purge_last_success_seconds}, the instant of the last success or, before the first one, of the start.
 * No label carries anything of a person.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistPurgeMetrics {

    private final Counter successes;
    private final Counter failures;
    private final Counter purged;
    private final AtomicLong lastSuccess;
    private final Clock clock;

    public WaitlistPurgeMetrics(MeterRegistry registry, Clock clock) {
        this.clock = clock;
        this.successes = runs(registry, "success");
        this.failures = runs(registry, "failure");
        this.purged = Counter.builder("waitlist_purged_total")
                .description("Requests for an invite deleted by the purge")
                .register(registry);
        this.lastSuccess = new AtomicLong(clock.instant().getEpochSecond());
        Gauge.builder("waitlist_purge_last_success_seconds", lastSuccess, AtomicLong::doubleValue)
                .description("Instant of the last successful round of the purge of the waitlist")
                .register(registry);
    }

    private static Counter runs(MeterRegistry registry, String result) {
        return Counter.builder("waitlist_purge_runs_total")
                .description("Rounds of the purge of the waitlist by result")
                .tag("result", result)
                .register(registry);
    }

    void batchDeleted(int count) {
        purged.increment(count);
    }

    void succeeded() {
        successes.increment();
        lastSuccess.set(clock.instant().getEpochSecond());
    }

    void failed() {
        failures.increment();
    }
}
