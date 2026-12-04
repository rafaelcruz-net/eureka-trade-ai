package com.memetrade.bots.domain;

/**
 * The answer of {@link RealDiscoveryAcceptancePolicy} (261201-bot-delete-discovery U3; security-design.md SD-1):
 *
 * <ul>
 *   <li>{@link #NOT_REQUIRED}: the bot is PAPER, outside the discovery, or the step does not ask; the field is ignored
 *       and normalised to {@code false} (BR1.6, BR1.10);
 *   <li>{@link #MISSING}: the acceptance is required and was not given (absent or {@code false}), or, for the
 *       activation, none is recorded; the command is refused with {@code 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED} (BR1.1,
 *       BR1.2, BR1.9);
 *   <li>{@link #ACCEPTED}: the acceptance is required and given. The validation of the draft and the edit of the
 *       selection record it (BR1.3); the activation only checked a recorded one and records nothing.
 * </ul>
 */
public enum AcceptanceDecision {
    NOT_REQUIRED,
    MISSING,
    ACCEPTED;

    /** BR1.10: the value of {@code realDiscoveryAccepted} the idempotency compares: true only when it counts. */
    public boolean normalizedField() {
        return this == ACCEPTED;
    }

    public boolean refused() {
        return this == MISSING;
    }
}
