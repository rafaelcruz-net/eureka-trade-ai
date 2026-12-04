package com.memetrade.bots.domain;

import com.memetrade.decision.api.SelectionKind;

/**
 * 261201-bot-delete-discovery U3 (US4.1; BR1.1, BR1.2, BR1.4, BR1.6, BR1.7, BR1.9, BR1.10; security-design.md SD-1):
 * whether the acceptance that a REAL bot in discovery chooses alone the tokens it buys with the SOL of the person is
 * required, and whether it was given. PURE: no infrastructure, no clock; the caller runs it under the lock of the bot,
 * after the current violations and before any write, and records the acceptance it answers {@code ACCEPTED} for.
 *
 * <p>Only {@code market = REAL} with {@code kind = DISCOVERY} asks. The draft asks only at its validation (step 3): a
 * draft never runs a cycle nor is activated, so step 1 keeps the discovery without it (BR1.7). The edit of the
 * selection asks on EVERY write, also when the selection does not change (BR1.4, Q2). The activation asks that one
 * acceptance is recorded (BR1.9), a defence of the invariant that BR1.1 and BR1.2 already keep.
 */
public final class RealDiscoveryAcceptancePolicy {

    /** The step of the draft that validates it (C4 {@code PUT /bots/{botId}/draft}). */
    public static final int VALIDATION_STEP = 3;

    private RealDiscoveryAcceptancePolicy() {}

    /** BR1.1, BR1.6: one step of the draft; only step 3 of a REAL draft in discovery asks. */
    public static AcceptanceDecision forDraftStep(BotMarket market, SelectionKind kind, int step, Boolean accepted) {
        if (step != VALIDATION_STEP) {
            return AcceptanceDecision.NOT_REQUIRED;
        }
        return given(market, kind, accepted);
    }

    /** BR1.2, BR1.4, BR1.6: one write of {@code PUT /bots/{botId}/selection}. */
    public static AcceptanceDecision forSelection(BotMarket market, SelectionKind kind, Boolean accepted) {
        return given(market, kind, accepted);
    }

    /** BR1.9: {@code start} or {@code resume}; {@code recorded} says whether the bot has at least one acceptance. */
    public static AcceptanceDecision forActivation(BotMarket market, SelectionKind kind, boolean recorded) {
        if (!asks(market, kind)) {
            return AcceptanceDecision.NOT_REQUIRED;
        }
        return recorded ? AcceptanceDecision.ACCEPTED : AcceptanceDecision.MISSING;
    }

    private static AcceptanceDecision given(BotMarket market, SelectionKind kind, Boolean accepted) {
        if (!asks(market, kind)) {
            return AcceptanceDecision.NOT_REQUIRED;
        }
        return Boolean.TRUE.equals(accepted) ? AcceptanceDecision.ACCEPTED : AcceptanceDecision.MISSING;
    }

    private static boolean asks(BotMarket market, SelectionKind kind) {
        return market == BotMarket.REAL && kind == SelectionKind.DISCOVERY;
    }
}
