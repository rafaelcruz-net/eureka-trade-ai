package com.memetrade.decision.api;

/**
 * The state of the read of the selection before the cycle (261201-bot-delete-discovery U1, reliability-design.md RD-1,
 * NFR5.7): {@link #READ}, or a reason why the cycle evaluates only exits.
 */
public enum SelectionStatus {
    READ,
    /** The default filter could not be read (failure or the 1 s deadline). */
    FILTER_UNAVAILABLE,
    /**
     * 261201-bot-delete-discovery U3 (BR2.4, Q3): the block list of the REAL could not be read for a REAL bot in
     * discovery (failure or the 1 s deadline); no buy leaves without it. Stored as {@code LISTING_UNAVAILABLE} with the
     * detail {@code BLOCKLIST}, so an image of before the U3 still reads the record (RD-4).
     */
    BLOCKLIST_UNAVAILABLE,
    /** The scanner selection could not be read (failure or the 1 s deadline). */
    LISTING_UNAVAILABLE,
    /** The selection of the bot changed between the read and the lock of the cycle. */
    SELECTION_CHANGED
}
