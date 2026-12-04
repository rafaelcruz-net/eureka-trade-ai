package com.memetrade.architecture.blockedmints;

import com.memetrade.riskcontrol.api.RealRiskGate;
import java.util.Set;

/**
 * 261201-bot-delete-discovery U3, Step 13 (NFR3.3; security-design.md SD-3): a class that is NOT the
 * {@code DiscoverySelectionReader} and reads the mints of the block list. {@code BotsArchitectureTest} must fail on it,
 * so the rule {@code ONLY_SELECTION_READER_READS_BLOCKED_MINTS} is proved to catch a second caller.
 */
public final class ReadingBlockedMintsSample {

    private final RealRiskGate gate;

    public ReadingBlockedMintsSample(RealRiskGate gate) {
        this.gate = gate;
    }

    public Set<String> peek() {
        return gate.blockedSolanaMints();
    }
}
