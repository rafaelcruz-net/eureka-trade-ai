package com.memetrade.administration.archsample;

import com.memetrade.pnl.api.LamportsValue;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U8ArchitectureTest): an administration class that reaches the P&L.
 * The rule must refuse it.
 */
public final class PnlSample {

    public boolean known(LamportsValue value) {
        return value instanceof LamportsValue.Known;
    }
}
