package com.memetrade.pnl.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 261216-web-canvas-fidelity U3 (C2; BR3.1, BR3.2; NFR8.25): the change of the P&L PAPER total of the account in one
 * window of the comparison with the previous period, read from the hourly snapshots. Sealed: KNOWN with the exact
 * amount in US$, or UNKNOWN with its reason; never {@code null} and never a zero in place of an unknown. PAPER only, on
 * the closed PAPER list of NEVER_SUM_MODES (Q14 of the Functional Design of the U3).
 */
public sealed interface PnlSnapshotTotal permits PnlSnapshotTotal.Known, PnlSnapshotTotal.Unknown {

    /** Why a total is unknown (the closed values of {@code PnlSnapshotTotalUnknown.reason}). */
    enum Reason {
        /** An end of the window has no snapshot (a gap of the hourly pass, or purged at the limit of the 31 days). */
        MISSING_SNAPSHOT,
        /** The snapshot of an end was written UNKNOWN (no trusted price). */
        UNKNOWN_SNAPSHOT,
        /** The window starts before the first snapshot of the account. */
        BEFORE_HISTORY,
        /** The read of the snapshots failed or ran out of time. */
        UNAVAILABLE
    }

    /** snapshot(end) - snapshot(start), exact. */
    record Known(BigDecimal amount) implements PnlSnapshotTotal {
        public Known {
            Objects.requireNonNull(amount, "amount");
        }
    }

    record Unknown(Reason reason) implements PnlSnapshotTotal {
        public Unknown {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
