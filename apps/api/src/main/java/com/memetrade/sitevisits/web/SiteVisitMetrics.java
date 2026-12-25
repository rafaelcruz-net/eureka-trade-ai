package com.memetrade.sitevisits.web;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * {@code site_visits_total{outcome}} (OD-1, BR2.6): every call that reached the entry of the route, once. Every label
 * exists with zero from the start, so an alert never waits for the first value.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class SiteVisitMetrics {

    /** The closed list of results of a call. */
    public enum Outcome {
        COUNTED,
        ROBOT,
        IP_LIMIT,
        BODY,
        MODE,
        KEY,
        FAILURE;

        String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Map<Outcome, Counter> counters = new EnumMap<>(Outcome.class);

    public SiteVisitMetrics(MeterRegistry registry) {
        for (Outcome outcome : Outcome.values()) {
            counters.put(
                    outcome,
                    Counter.builder("site_visits_total")
                            .description("Calls of the count of visits of the site by result")
                            .tag("outcome", outcome.label())
                            .register(registry));
        }
    }

    void count(Outcome outcome) {
        counters.get(outcome).increment();
    }
}
