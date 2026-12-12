package com.memetrade.pnl.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 261121-paper-real-unico U1, C8 (ADR-007, BR4.1, BR8.1, BR8.2): the bots of a person as the P&L needs them, declared
 * here and implemented by the {@code bots} module (the dependency is {@code bots -> pnl.api}). Since
 * 261201-bot-delete-discovery U2 (ADR-006) the {@code pnl} depends on {@code bots.api} only through
 * {@code BotOwnership}, the query outside the tenant. Read only; it takes part in the transaction of the caller.
 */
public interface BotDirectory {

    /**
     * The bots of the person in this market, paused and removed included, drafts never, in order of creation
     * ({@code createdAt}, then {@code botId}). A tenant or person of somebody else gives an empty list.
     */
    List<BotEntry> botsOf(UUID tenantId, UUID userId, PnlMarket market);

    /** Empty when the bot is not the person's (or does not exist, or is a draft): the caller answers 404. */
    Optional<BotEntry> botOf(UUID tenantId, UUID userId, UUID botId);

    // 261201-bot-delete-discovery U2 (ADR-006, C8): the query outside the tenant, ownedByAnotherTenant, moved to
    // bots.api.BotOwnership; the directory keeps only the reads inside the tenant of the person.

    /**
     * 261211-canvas-charts U1, C8 (BR1.5, BR4.4; NFR4.3, NFR5.4): the accounts that have or had a PAPER bot (deleted
     * included, drafts never), without the anonymized accounts, ordered by tenant and person and paged by cursor: the
     * page after {@code after}, at most {@code limit}. A query OUTSIDE the tenant, the second exception authorized by
     * the founder (2026-12-12): only identifiers, never data of a bot, and only the hourly pass of the P&L PAPER
     * history calls it (ArchUnit).
     */
    List<AccountRef> accountsWithPaperBots(int limit, Optional<AccountRef> after);
}
