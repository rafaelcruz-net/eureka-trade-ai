package com.memetrade.identity.infra;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Metrics of the purge of the e-mails of the invitations (261229-cadastro-usuario U2 OD-1):
 * {@code invite_email_purge_runs_total{result}}, {@code invite_email_purged_total} and
 * {@code invite_email_purge_last_success_seconds}, the instant of the last success or, before the first one, of the
 * start. No label carries anything of a person.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class InviteEmailPurgeMetrics {

    private final Counter successes;
    private final Counter failures;
    private final Counter purged;
    private final AtomicLong lastSuccess;
    private final Clock clock;

    public InviteEmailPurgeMetrics(MeterRegistry registry, Clock clock) {
        this.clock = clock;
        this.successes = runs(registry, "success");
        this.failures = runs(registry, "failure");
        this.purged = Counter.builder("invite_email_purged_total")
                .description("E-mails of ended invitations erased by the purge")
                .register(registry);
        this.lastSuccess = new AtomicLong(clock.instant().getEpochSecond());
        Gauge.builder("invite_email_purge_last_success_seconds", lastSuccess, AtomicLong::doubleValue)
                .description("Instant of the last successful round of the purge of the e-mails of the invitations")
                .register(registry);
    }

    private static Counter runs(MeterRegistry registry, String result) {
        return Counter.builder("invite_email_purge_runs_total")
                .description("Rounds of the purge of the e-mails of the invitations by result")
                .tag("result", result)
                .register(registry);
    }

    void batchErased(int count) {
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
