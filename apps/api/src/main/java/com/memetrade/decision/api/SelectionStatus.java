package com.memetrade.decision.api;

/**
 * The state of the read of the selection before the cycle (261201-bot-delete-discovery U1, reliability-design.md RD-1,
 * NFR5.7): {@link #READ}, or a reason why the cycle evaluates only exits.
 */
public enum SelectionStatus {
    READ,
    /** The default filter could not be read (failure or the 1 s deadline). */
    FILTER_UNAVAILABLE,
    /** The scanner selection could not be read (failure or the 1 s deadline). */
    LISTING_UNAVAILABLE,
    /** The selection of the bot changed between the read and the lock of the cycle. */
    SELECTION_CHANGED
}
