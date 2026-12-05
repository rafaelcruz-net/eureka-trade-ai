package com.memetrade.administration.archsample;

import com.memetrade.ledger.api.PaperFirstOrder;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U8ArchitectureTest): an administration class that uses only the
 * narrow exception of the ledger, {@link PaperFirstOrder}. The rule must accept it.
 */
public final class PaperFirstOrderOnlySample {

    private final PaperFirstOrder firstOrders;

    public PaperFirstOrderOnlySample(PaperFirstOrder firstOrders) {
        this.firstOrders = firstOrders;
    }

    public Map<UUID, Instant> read(List<UUID> bots) {
        return firstOrders.firstOrderAt(bots);
    }
}
