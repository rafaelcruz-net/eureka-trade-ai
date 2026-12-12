package com.memetrade.pnl.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 261211-canvas-charts U1 (entities.md SeriesPoint, BR2.4, BR2.5, BR2.8): the value of one hour or block of the P&L
 * PAPER series. Sealed: a value is KNOWN with an exact amount in US$ or UNKNOWN with its reason, never {@code null} and
 * never a zero in place of an unknown. PAPER only.
 */
public sealed interface SeriesValue permits SeriesValue.Known, SeriesValue.Unknown {

    /** Why a point is unknown (C1 {@code PnlSeriesUnknown.reason}). */
    enum UnknownReason {
        /** The snapshot of the hour was written UNKNOWN: no trusted price until hh:15 (BR1.3). */
        PRICE_UNKNOWN,
        /** A closed hour without a snapshot (BR2.4); only in the read. */
        NOT_RECORDED,
        /** An hour before the first snapshot of the account (BR2.5); only in the read. */
        BEFORE_HISTORY
    }

    /** An exact amount in US$, as the PAPER block computes it. */
    record Known(BigDecimal amount) implements SeriesValue {
        public Known {
            Objects.requireNonNull(amount, "amount");
        }
    }

    /** An unknown point and its reason. */
    record Unknown(UnknownReason reason) implements SeriesValue {
        public Unknown {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
