package com.memetrade.architecture.u5admin;

import com.memetrade.bots.api.DiscoveryUsage;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U5AdminFilterArchitectureTest, SD-7): a class outside the
 * administration, as a route of the bots would be, that reads the count across the tenants. The rule must refuse it.
 */
public final class CrossTenantReadSample {

    private final DiscoveryUsage usage;

    public CrossTenantReadSample(DiscoveryUsage usage) {
        this.usage = usage;
    }

    public DiscoveryUsage.AffectedBots count() {
        return usage.countUsingDefaultFilter();
    }
}
