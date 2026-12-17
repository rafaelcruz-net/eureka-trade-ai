package com.memetrade.ledger.api;

import java.util.Objects;

/**
 * 261216-web-canvas-fidelity U3 (F2; BR3.6; NFR8.19, NFR8.25; performance-design.md "Ordens PAPER do período"): the
 * result of the count of the PAPER executions of a person in a period. Never a technical exception for the caller: a
 * failure or the statement timeout of the read becomes {@link Unavailable} with its code, and the caller shows the
 * count as unknown, never as zero. PAPER only.
 */
public sealed interface PaperCountRead {

    /** The number of PAPER executions; zero only when there is none. */
    record Available(long count) implements PaperCountRead {

        public Available {
            if (count < 0) {
                throw new IllegalArgumentException("a count is never negative");
            }
        }
    }

    /**
     * The read failed: {@code code} is {@code TIMEOUT} for the statement timeout (57014), otherwise the simple name of
     * the exception; never SQL, a value nor an address.
     */
    record Unavailable(String code) implements PaperCountRead {

        public Unavailable {
            Objects.requireNonNull(code);
        }
    }
}
