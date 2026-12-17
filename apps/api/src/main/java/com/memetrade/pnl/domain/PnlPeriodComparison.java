package com.memetrade.pnl.domain;

import java.util.Objects;

/**
 * 261216-web-canvas-fidelity U3 (C2; BR3.1, BR3.5): the total of the current window and of the previous window of the
 * P&L PAPER, both from the hourly snapshots up to the last whole hour. PAPER only, on the closed PAPER list of
 * NEVER_SUM_MODES (Q14 of the Functional Design of the U3).
 */
public record PnlPeriodComparison(PnlSnapshotTotal current, PnlSnapshotTotal previous) {

    public PnlPeriodComparison {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(previous, "previous");
    }
}
