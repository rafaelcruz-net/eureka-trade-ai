package com.memetrade.pnl.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * 261216-web-canvas-fidelity U2 (US2.1; BR2.5, BR2.6; NFR8.11, NFR8.14): the PAPER equity of a person, in exact US$:
 * the sum of the last equity the marking recorded for each of their PAPER accounts that is OPEN or CLOSING. PAPER only,
 * never added to any other mode. An amount that cannot be trusted is {@link Unknown} with its reason, never a partial
 * sum nor a zero.
 */
public sealed interface PaperEquity {

    /**
     * The equity is known: {@code amount} is the exact sum; {@code asOf} is the oldest marking of the sum, absent when
     * the person has no open account (and the amount is zero).
     */
    record At(BigDecimal amount, Optional<Instant> asOf) implements PaperEquity {

        public At {
            Objects.requireNonNull(amount);
            Objects.requireNonNull(asOf);
        }
    }

    /** The equity cannot be trusted now, for {@code reason}. */
    record Unknown(PaperEquityUnknownReason reason) implements PaperEquity {

        public Unknown {
            Objects.requireNonNull(reason);
        }
    }
}
