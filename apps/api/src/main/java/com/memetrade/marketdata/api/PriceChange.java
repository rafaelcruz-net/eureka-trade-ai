package com.memetrade.marketdata.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * 261211-canvas-charts U2, C6 (BR1.2 to BR1.5): the 24 h change of a token computed at the instant of the read, never
 * stored. {@link Known} carries the ratio {@code (current - reference) / reference} with 8 decimal places (half even)
 * and the observation time of the reference; {@link Unknown} carries its reason. Never {@code null} nor zero in place
 * of the unknown.
 */
public sealed interface PriceChange permits PriceChange.Known, PriceChange.Unknown {

    record Known(BigDecimal ratio, Instant referenceObservedAt) implements PriceChange {
        public Known {
            Objects.requireNonNull(ratio, "ratio");
            Objects.requireNonNull(referenceObservedAt, "referenceObservedAt");
        }
    }

    record Unknown(PriceChangeReason reason) implements PriceChange {
        public Unknown {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
