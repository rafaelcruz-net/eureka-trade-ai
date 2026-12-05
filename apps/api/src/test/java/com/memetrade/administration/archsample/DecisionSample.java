package com.memetrade.administration.archsample;

import com.memetrade.decision.api.SelectionKind;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U8ArchitectureTest): an administration class that reaches the
 * decision. The rule must refuse it.
 */
public final class DecisionSample {

    public boolean discovery(SelectionKind kind) {
        return kind == SelectionKind.DISCOVERY;
    }
}
