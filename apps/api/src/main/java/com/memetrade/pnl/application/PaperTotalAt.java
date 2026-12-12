package com.memetrade.pnl.application;

import com.memetrade.pnl.api.AccountRef;
import com.memetrade.pnl.domain.PnlCalculator.Amount;
import java.time.Instant;

/**
 * 261211-canvas-charts U1 (BR1.1, BR1.6; ADR-001; NFR7.3): the total of the PAPER block of one account at an instant,
 * for the hourly pass of the snapshots. The entry of the P&L totals for a background task: it receives the account and
 * the instant, never a web principal. Only {@code PaperPnlHistoryPass} calls it (ArchUnit).
 */
public interface PaperTotalAt {

    /**
     * The total of the PAPER block of the account at {@code at}: realized plus unrealized minus fees of the whole PAPER
     * ledger of the account, deleted bots included, by the same calculation as the PAPER block of the dashboard;
     * unknown when an open position has no trusted price.
     */
    Amount totalAt(AccountRef account, Instant at);
}
