package com.memetrade.marketdata.api;

/**
 * 261211-canvas-charts U2, C2 and C6 (BR1.5): why a 24 h change is unknown, evaluated in this order and the first one
 * wins.
 */
public enum PriceChangeReason {
    /** The line has no resolved price, or it is stale (more than 5 minutes old). */
    NO_CURRENT_PRICE,
    /** No valid sample of the source of the current price aged between 23 h 50 min and 24 h. */
    NO_REFERENCE,
    /** The reference is zero (not positive): never a division. */
    NON_POSITIVE_REFERENCE
}
