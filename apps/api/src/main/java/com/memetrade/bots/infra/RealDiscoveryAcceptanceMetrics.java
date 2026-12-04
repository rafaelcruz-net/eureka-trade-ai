package com.memetrade.bots.infra;

import com.memetrade.bots.domain.AcceptanceOrigin;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U3 (observability-design.md OD-1; NFR5.3): the meters of the acceptance of a REAL bot in
 * discovery, in the pattern of names of {@link BotDeletionMetrics}, every series registered in the constructor so it
 * exists with zero from the start. Prometheus adds {@code _total}:
 *
 * <ul>
 *   <li>{@code bot_real_discovery_acceptances{origin}}: WIZARD_VALIDATE or EDIT_SELECTION, after the commit;
 *   <li>{@code bot_real_discovery_acceptance_refusals{route}}: DRAFT_VALIDATE, SELECTION or START, every refusal,
 *       whether its limited audit was written or not.
 * </ul>
 *
 * Labels are closed values only: never a bot, a person nor a tenant. No process role: the commands of the bots exist in
 * both processes.
 */
@Component
public class RealDiscoveryAcceptanceMetrics {

    public static final String ACCEPTANCES = "bot_real_discovery_acceptances";
    public static final String REFUSALS = "bot_real_discovery_acceptance_refusals";
    public static final List<String> ROUTES = List.of("DRAFT_VALIDATE", "SELECTION", "START");

    private final Map<AcceptanceOrigin, Counter> acceptances = new EnumMap<>(AcceptanceOrigin.class);
    private final Map<String, Counter> refusals = new HashMap<>();

    public RealDiscoveryAcceptanceMetrics(MeterRegistry meters) {
        for (AcceptanceOrigin origin : AcceptanceOrigin.values()) {
            acceptances.put(
                    origin,
                    Counter.builder(ACCEPTANCES)
                            .description("Acceptances of a REAL bot in discovery recorded (U3)")
                            .tag("origin", origin.name())
                            .register(meters));
        }
        for (String route : ROUTES) {
            refusals.put(
                    route,
                    Counter.builder(REFUSALS)
                            .description("Writes of a REAL bot in discovery refused without the acceptance (U3)")
                            .tag("route", route)
                            .register(meters));
        }
    }

    /** One acceptance committed. */
    public void accepted(AcceptanceOrigin origin) {
        acceptances.get(origin).increment();
    }

    /** One refusal on {@code route} (DRAFT_VALIDATE, SELECTION or START). */
    public void refused(String route) {
        Counter counter = refusals.get(route);
        if (counter == null) {
            throw new IllegalArgumentException("Unknown route of an acceptance refusal: " + route);
        }
        counter.increment();
    }
}
