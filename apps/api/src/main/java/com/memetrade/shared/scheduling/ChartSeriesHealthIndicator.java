package com.memetrade.shared.scheduling;

import com.memetrade.shared.config.ProcessRole;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * 261211-canvas-charts U1 (reliability-design.md "Saúde"): the health component {@code chartSeries} of the worker.
 * DOWN with {@code NO_PASS_COMPLETED} when a pass has not completed for more than 15 minutes (three rounds), UP
 * otherwise. INFORMATIONAL, for the operation panel: it stays out of the liveness and readiness groups of the worker
 * ({@code application-worker.yml}), so a stuck pass never restarts the worker. Details carry instants only.
 *
 * <p>The design named the {@code LedgerJobsHealth} for this; that indicator exists only in the api, while the pass
 * runs only in the worker, so the worker gets this indicator of its own, beside {@code botCycles}.
 */
@Component("chartSeriesHealthIndicator")
@ProcessRole(ProcessRole.Kind.WORKER)
public class ChartSeriesHealthIndicator implements HealthIndicator {

    static final Duration SILENCE = Duration.ofMinutes(15);

    private final ChartSeriesScheduler scheduler;
    private final Clock clock;

    public ChartSeriesHealthIndicator(ChartSeriesScheduler scheduler, Clock clock) {
        this.scheduler = scheduler;
        this.clock = clock;
    }

    @Override
    public Health health() {
        Instant now = clock.instant();
        Health.Builder health = Health.up();
        boolean silent = false;
        for (String pass : scheduler.passNames()) {
            Instant reference = scheduler.lastCompletedAt(pass).orElse(scheduler.startedAt());
            scheduler.lastCompletedAt(pass).ifPresent(at -> health.withDetail(pass + "LastCompletedAt", at.toString()));
            silent |= Duration.between(reference, now).compareTo(SILENCE) > 0;
        }
        if (silent) {
            health.down().withDetail("reason", "NO_PASS_COMPLETED");
        }
        return health.build();
    }
}
