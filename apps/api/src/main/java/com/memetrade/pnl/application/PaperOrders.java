package com.memetrade.pnl.application;

import java.util.Objects;

/**
 * 261216-web-canvas-fidelity U3 (F2; BR3.6; NFR8.24, NFR8.25): the number of PAPER orders executed by the person in
 * the period of the PAPER block, for the card "Ordens PAPER". KNOWN with the count, or UNKNOWN when the read failed;
 * never a zero in place of an unknown. PAPER only, on the closed PAPER list of NEVER_SUM_MODES (Q14 of the Functional
 * Design of the U3).
 */
public sealed interface PaperOrders permits PaperOrders.Known, PaperOrders.Unknown {

    record Known(long count) implements PaperOrders {

        public Known {
            if (count < 0) {
                throw new IllegalArgumentException("a count is never negative");
            }
        }
    }

    /** The read failed; {@code code} is {@code TIMEOUT} or the simple name of the exception. */
    record Unknown(String code) implements PaperOrders {

        public Unknown {
            Objects.requireNonNull(code, "code");
        }
    }
}
