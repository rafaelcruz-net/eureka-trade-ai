package com.memetrade.pnl.api;

import java.util.Objects;
import java.util.UUID;

/**
 * 261211-canvas-charts U1, C8 (entities.md AccountRef): the internal identifiers of an account with a PAPER bot, as the
 * query of the background pass returns them. Never data of the bot nor of the person.
 */
public record AccountRef(UUID tenantId, UUID userId) {

    public AccountRef {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(userId, "userId");
    }
}
