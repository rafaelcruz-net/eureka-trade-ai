package com.memetrade.bots.infra;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U4 (rules.md BR1.2; reliability-design.md RD-6; security-design.md SD-3; NFR3.7, NFR10.2):
 * the two flags of the process that the close request needs, {@code memetrade.real.enabled} and
 * {@code memetrade.real.close-requests.enabled}, both off by default and read at every request; and the count of the
 * reads of the positions that failed on the two routes of the bots ({@code real_close_holdings_unavailable}, the series
 * the REAL execution also counts for its job, OD-1).
 */
@Component
public class CloseRequestFlags {

    private final Environment environment;
    private final Map<String, Counter> unavailable;

    public CloseRequestFlags(Environment environment, MeterRegistry meters) {
        this.environment = environment;
        this.unavailable = Map.of(
                "CLOSE_REQUEST", unavailableCounter(meters, "CLOSE_REQUEST"),
                "DELETE", unavailableCounter(meters, "DELETE"));
    }

    /** Both flags on. */
    public boolean enabled() {
        return environment.getProperty("memetrade.real.enabled", Boolean.class, false)
                && environment.getProperty("memetrade.real.close-requests.enabled", Boolean.class, false);
    }

    /** NFR5.3: the read of the positions failed on {@code route} (CLOSE_REQUEST or DELETE). */
    public void holdingsUnavailable(String route) {
        Counter counter = unavailable.get(route);
        if (counter == null) {
            throw new IllegalArgumentException("Not a route of the bots: " + route);
        }
        counter.increment();
    }

    private static Counter unavailableCounter(MeterRegistry meters, String route) {
        return Counter.builder("real_close_holdings_unavailable")
                .description("Reads of the positions of a REAL bot that failed for a close request or a deletion (U4)")
                .tag("route", route)
                .register(meters);
    }
}
