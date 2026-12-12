package com.memetrade.pnl.api;

import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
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

    /** The owner of the account, as the background pass acts for it (BR1.7), like {@code BotRef.owner()}. */
    public Principal owner() {
        return new Principal(tenantId, userId, Role.BETA_USER);
    }
}
