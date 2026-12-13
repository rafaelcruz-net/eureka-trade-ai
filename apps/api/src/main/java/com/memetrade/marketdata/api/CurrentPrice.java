package com.memetrade.marketdata.api;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 261211-canvas-charts U2, C6 (BR1.2): the current price of a scanner line, the same resolved PRICE the line shows,
 * handed to {@link PriceHistoryQuery#change24h} so MarketData never computes it again. It is either {@link Known}
 * (exact value, its source and whether it is stale, more than 5 minutes old) or {@link Missing}; absence is never zero
 * nor {@code null}.
 */
public sealed interface CurrentPrice permits CurrentPrice.Known, CurrentPrice.Missing {

    /** The current price of a line from the resolved PRICE it shows: KNOWN keeps value, source and freshness. */
    static CurrentPrice of(MarketValue price) {
        return switch (price) {
            case MarketValue.Known known ->
                new Known(known.value(), known.source().sourceId(), known.stale());
            case MarketValue.Unknown ignored -> Missing.INSTANCE;
        };
    }

    /** True when the price can be the base of a 24 h change: known and not stale. */
    boolean usable();

    record Known(BigDecimal value, String sourceId, boolean stale) implements CurrentPrice {
        public Known {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(sourceId, "sourceId");
        }

        @Override
        public boolean usable() {
            return !stale;
        }
    }

    /** The line shows no known price. */
    enum Missing implements CurrentPrice {
        INSTANCE;

        @Override
        public boolean usable() {
            return false;
        }
    }
}
