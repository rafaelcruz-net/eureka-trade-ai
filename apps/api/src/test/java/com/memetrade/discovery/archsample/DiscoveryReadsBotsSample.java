package com.memetrade.discovery.archsample;

import com.memetrade.bots.api.BotState;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U5AdminFilterArchitectureTest, ADR-005): a class of the discovery
 * that reaches the bots. The rule must refuse it.
 */
public final class DiscoveryReadsBotsSample {

    public boolean active(BotState state) {
        return state == BotState.ACTIVE;
    }
}
