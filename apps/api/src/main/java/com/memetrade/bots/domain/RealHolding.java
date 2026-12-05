package com.memetrade.bots.domain;

import java.util.Objects;

/**
 * 261201-bot-delete-discovery U4 (entities.md BotRealHolding; BR2.1, BR2.2): the REAL position of a bot in one mint as
 * the close request and the deletion use it, read from the P&L REAL: its own quantity and what of it may be sold now
 * (the own quantity minus the open sales). Base units, exact.
 */
public record RealHolding(String mint, long ownBaseUnits, long availableBaseUnits) {

    public RealHolding {
        Objects.requireNonNull(mint, "mint");
        if (ownBaseUnits < 0 || availableBaseUnits < 0) {
            throw new IllegalArgumentException("a holding is never negative");
        }
        if (availableBaseUnits > ownBaseUnits) {
            throw new IllegalArgumentException("the available quantity never passes the own quantity");
        }
    }

    /** BR2.2: a position is open with 1 base unit or more; there is no dust threshold. */
    public boolean open() {
        return ownBaseUnits >= 1;
    }
}
