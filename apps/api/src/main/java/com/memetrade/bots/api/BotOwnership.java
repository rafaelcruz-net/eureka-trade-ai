package com.memetrade.bots.api;

import java.util.UUID;

/**
 * 261201-bot-delete-discovery U2, contract C8 (ADR-006; BR5.2, BR5.3; NFR3.3, NFR3.4): whether a bot with this id exists
 * in ANOTHER tenant. It is the ONLY read of the bots outside the tenant of the caller, and the one exception to the rule
 * "every query of client data filters by the tenant": by the primary key only, it answers only a boolean and never a
 * field of the bot. Moved here from {@code pnl.api.BotDirectory}: only the path of the 404 of the reads of the P&L
 * ({@code PnlController}) and the path of the 404 of the deletion and of its undo ({@code bots.web.DeletionNotFound})
 * call it, on the request thread, in BOTH cases of 404 (an id that does not exist and a bot of another tenant), so the
 * time of the answer does not tell one from the other; only a {@code true} goes to the audit (ArchUnit
 * {@code ONLY_THE_404_PATH_ASKS_OTHER_TENANTS}). The {@code pnl} depends on the {@code bots} only through this interface
 * ({@code PNL_SEES_ONLY_BOT_OWNERSHIP}).
 */
public interface BotOwnership {

    boolean ownedByAnotherTenant(UUID tenantId, UUID botId);
}
