package com.memetrade.bots.domain;

/**
 * 261201-bot-delete-discovery U4 (rules.md BR4.1; reliability-design.md RD-4): what the deletion of a stopped or validated
 * REAL bot depends on besides its state: the open positions read before the transaction (BR2.2), and, under the lock of
 * the bot, an open close request and an order in progress. A PAPER bot, and every REAL bot in another state, use
 * {@link #none()}.
 */
public record RealDeletionFacts(int openPositions, boolean closePending, boolean orderInProgress) {

    public RealDeletionFacts {
        if (openPositions < 0) {
            throw new IllegalArgumentException("openPositions is never negative");
        }
    }

    public static RealDeletionFacts none() {
        return new RealDeletionFacts(0, false, false);
    }
}
