package com.memetrade.bots.domain;

/**
 * 261201-bot-delete-discovery U3 (entities.md {@code RealDiscoveryAcceptance.origin}; BR1.3): where an acceptance of a
 * REAL bot in discovery was given.
 */
public enum AcceptanceOrigin {
    /** The confirmation of the wizard, {@code PUT /bots/{botId}/draft} step 3. */
    WIZARD_VALIDATE,
    /** {@code PUT /bots/{botId}/selection}. */
    EDIT_SELECTION
}
