package com.memetrade.waitlist.web;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * {@code waitlist_requests_total{outcome}} (OD-1, BR2.8): every call that passed the switch, once. Every label exists
 * with zero from the start, so an alert never waits for the first value. Accepted does not tell a new request from a
 * repeated one.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistRouteMetrics {

    /** The closed list of results of a counted call. */
    public enum Outcome {
        ACCEPTED,
        IP_LIMIT,
        MODE,
        KEY,
        FORMAT,
        FAILURE;

        String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Map<Outcome, Counter> counters = new EnumMap<>(Outcome.class);

    public WaitlistRouteMetrics(MeterRegistry registry) {
        for (Outcome outcome : Outcome.values()) {
            counters.put(
                    outcome,
                    Counter.builder("waitlist_requests_total")
                            .description("Calls of the request for an invite by result")
                            .tag("outcome", outcome.label())
                            .register(registry));
        }
    }

    void count(Outcome outcome) {
        counters.get(outcome).increment();
    }
}
