package com.memetrade.ledger.api;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Contract C10 of 261201-bot-delete-discovery U5 (BR4.4, NFR11.2; Q2 of the NFR Design): the first PAPER order EXECUTED
 * by each bot, for the goals of the beta. The ONLY type of the ledger the Administration may use (decision of the
 * founder, a narrow exception to AC7.4.2 in {@code U8ArchitectureTest}): it returns a date per bot and nothing else,
 * no value, quantity, token nor P&L. Read only; REAL never exists here.
 */
public interface PaperFirstOrder {

    /**
     * The {@code created_at} of the first {@code paper_order} with status {@code FILLED} or {@code PARTIALLY_FILLED} of
     * each bot, in one query by {@code paper_order_bot_created_idx}. A bot that never had an executed order is absent
     * from the map.
     */
    Map<UUID, Instant> firstOrderAt(Collection<UUID> botIds);
}
