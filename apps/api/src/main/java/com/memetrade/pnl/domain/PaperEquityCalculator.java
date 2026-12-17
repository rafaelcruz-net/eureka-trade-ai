package com.memetrade.pnl.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * 261216-web-canvas-fidelity U2 (BR2.5, NFR8.14): the PAPER equity from the markings of the open accounts of a person.
 * Pure: no clock of its own (the caller passes {@code now} from the injected clock) and exact decimals with the six
 * places of the ledger. The order of the checks is the order of the reasons: an account never marked, then a marking
 * without a trusted price, then a marking older than {@link #FRESHNESS} (five times the 60 s interval of the marking).
 */
public final class PaperEquityCalculator {

    /** The oldest marking that still counts: exactly five minutes counts, one second more is stale. */
    public static final Duration FRESHNESS = Duration.ofMinutes(5);

    /** The scale of the amounts of the ledger (numeric(38,6)). */
    static final int SCALE = 6;

    private PaperEquityCalculator() {}

    public static PaperEquity equity(PaperEquityMarks marks, Instant now) {
        if (marks.accounts() == 0) {
            return new PaperEquity.At(BigDecimal.ZERO.setScale(SCALE), Optional.empty());
        }
        if (marks.marked() < marks.accounts()) {
            return new PaperEquity.Unknown(PaperEquityUnknownReason.NOT_MARKED);
        }
        if (marks.priced() < marks.marked()) {
            return new PaperEquity.Unknown(PaperEquityUnknownReason.PRICE_UNKNOWN);
        }
        Instant oldest = marks.oldest().orElseThrow(() -> new IllegalArgumentException("marked without an instant"));
        if (oldest.isBefore(now.minus(FRESHNESS))) {
            return new PaperEquity.Unknown(PaperEquityUnknownReason.STALE);
        }
        // setScale only adds zeros to a sum of numeric(38,6) values: the rounding never applies.
        return new PaperEquity.At(marks.total().setScale(SCALE, RoundingMode.UNNECESSARY), Optional.of(oldest));
    }
}
