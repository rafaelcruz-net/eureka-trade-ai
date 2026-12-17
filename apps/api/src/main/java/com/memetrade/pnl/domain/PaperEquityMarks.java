package com.memetrade.pnl.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * 261216-web-canvas-fidelity U2 (BR2.5; performance-design.md "Patrimônio PAPER"): what one read of the markings of the
 * open PAPER accounts of a person says, in one row: how many accounts are open, how many of them have a marking, how
 * many markings have a price, the exact sum of the priced ones and the oldest marking.
 */
public record PaperEquityMarks(int accounts, int marked, int priced, BigDecimal total, Optional<Instant> oldest) {

    public PaperEquityMarks {
        Objects.requireNonNull(total);
        Objects.requireNonNull(oldest);
        if (accounts < 0 || marked < 0 || priced < 0 || marked > accounts || priced > marked) {
            throw new IllegalArgumentException("inconsistent counts of the PAPER equity");
        }
    }
}
