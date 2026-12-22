package com.memetrade.shared.web;

/**
 * An in-memory limiter whose expired windows are dropped by the one-minute task that already cleans the limiters of
 * identity (261221-site-comercial U1, SD-2), so a new limiter needs no scheduler thread of its own.
 */
public interface ExpiringWindows {

    void evictExpired();
}
