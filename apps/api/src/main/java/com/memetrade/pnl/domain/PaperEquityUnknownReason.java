package com.memetrade.pnl.domain;

/** 261216-web-canvas-fidelity U2 (BR2.5, NFR8.12, NFR8.14): why the PAPER equity is unknown. */
public enum PaperEquityUnknownReason {
    /** An open account was never marked yet. */
    NOT_MARKED,
    /** An open account was marked without a trusted price (its last equity is empty). */
    PRICE_UNKNOWN,
    /** The oldest marking of an open account is more than five minutes old. */
    STALE,
    /** The read failed or ran out of time. */
    READ_FAILED
}
