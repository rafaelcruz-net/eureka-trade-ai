package com.memetrade.architecture.othertenant;

import com.memetrade.bots.api.BotOwnership;
import java.util.UUID;

/**
 * 261121-paper-real-unico U3 (test sources only): a class outside the path of the 404 that asks whether a bot belongs to
 * another tenant. {@code PnlViewsArchitectureTest} must fail on it. Since 261201-bot-delete-discovery U2 (ADR-006) it
 * asks through {@code bots.api.BotOwnership}, where the query moved.
 */
public final class AskingOtherTenantsSample {

    private final BotOwnership ownership;

    public AskingOtherTenantsSample(BotOwnership ownership) {
        this.ownership = ownership;
    }

    public boolean peek(UUID tenantId, UUID botId) {
        return ownership.ownedByAnotherTenant(tenantId, botId);
    }
}
