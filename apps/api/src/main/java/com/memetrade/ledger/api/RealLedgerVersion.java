package com.memetrade.ledger.api;

import java.time.Instant;
import java.util.Optional;

/**
 * 261121-paper-real-unico U2, loop-back 2 (decision F8): the version of the ledger rows of some bot wallets, everything
 * that changes what {@link RealLedger#streamInNetworkOrder} delivers: the rows (append-only, so their number changes with
 * each new one) and the slots recorded for their signatures (a slot recorded later changes the network order of a row
 * written before it). Two equal versions read the same rows in the same order.
 *
 * @param rows the rows of the wallets, of every kind
 * @param slotted the rows of the wallets whose signature has a recorded slot
 * @param lastSlotAt the newest {@code recorded_at} of those slots; empty without one
 */
public record RealLedgerVersion(long rows, long slotted, Optional<Instant> lastSlotAt) {}
