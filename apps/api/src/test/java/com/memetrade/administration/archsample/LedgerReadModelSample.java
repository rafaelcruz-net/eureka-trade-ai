package com.memetrade.administration.archsample;

import com.memetrade.ledger.api.LedgerReadModel;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U8ArchitectureTest): an administration class that reaches another
 * type of {@code ledger.api} than {@code PaperFirstOrder}. The rule must refuse it.
 */
public final class LedgerReadModelSample {

    private final LedgerReadModel ledger;

    public LedgerReadModelSample(LedgerReadModel ledger) {
        this.ledger = ledger;
    }

    public LedgerReadModel ledger() {
        return ledger;
    }
}
