package com.memetrade.bots.application;

/**
 * 261201-bot-delete-discovery U3 (BR1.1, BR1.2, BR1.8, BR1.9): a REAL bot in discovery without the acceptance. Thrown
 * under the lock, before any write, so the command rolls back; the service then hands the refusal to the limited audit
 * and the web answers {@code 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED}.
 */
public class RealDiscoveryAcceptanceRequired extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The route of the refusal, in the fingerprint and the metric (security-design.md SD-2). */
    public enum Route {
        DRAFT_VALIDATE,
        SELECTION,
        START
    }

    private final Route route;

    public RealDiscoveryAcceptanceRequired(Route route) {
        super("The acceptance of the REAL discovery is required");
        this.route = route;
    }

    public Route route() {
        return route;
    }
}
