package com.memetrade.marketdata.domain;

import com.memetrade.marketdata.api.CurrentPrice;
import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.PriceChangeReason;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 261211-canvas-charts U2, MarketPriceHistory (BR1.1 to BR1.5; NFR2.1): the 24 h change of one token, a pure function
 * of the current price of the line, the valid samples read for the token and the instant of the read (never
 * {@code now()} here).
 *
 * <ol>
 *   <li>A missing or stale current price is {@code Unknown(NO_CURRENT_PRICE)} (BR1.2).
 *   <li>The reference is the valid sample of the SAME source as the current price with the smallest {@code observedAt}
 *       between {@code now - 24 h} and {@code now - 23 h 50 min}, both ends included (BR1.3); without one,
 *       {@code Unknown(NO_REFERENCE)}. The change never mixes two sources.
 *   <li>A reference not positive is {@code Unknown(NON_POSITIVE_REFERENCE)}, never a division (BR1.4).
 *   <li>Otherwise {@code (current - reference) / reference} with 8 decimals, half even, in exact decimal (BR1.5).
 * </ol>
 *
 * The samples handed in are already valid (PRICE, KNOWN, of a source enabled now, BR1.1); the window and the source are
 * checked again here so the rule lives in one place.
 */
public final class PriceChangeCalculator {

    /** The oldest end of the window of the reference. */
    public static final Duration REFERENCE_MAX_AGE = Duration.ofHours(24);

    /** The most recent end of the window of the reference. */
    public static final Duration REFERENCE_MIN_AGE = Duration.ofHours(23).plusMinutes(50);

    /** The scale of the ratio (BR1.5). */
    public static final int RATIO_SCALE = 8;

    /** A valid PRICE sample of one source, a candidate reference. */
    public record ReferenceSample(String sourceId, Instant observedAt, BigDecimal value) {
        public ReferenceSample {
            Objects.requireNonNull(sourceId, "sourceId");
            Objects.requireNonNull(observedAt, "observedAt");
            Objects.requireNonNull(value, "value");
        }
    }

    private PriceChangeCalculator() {}

    /** The oldest instant a reference may have, {@code now - 24 h}. */
    public static Instant windowStart(Instant now) {
        return now.minus(REFERENCE_MAX_AGE);
    }

    /** The most recent instant a reference may have, {@code now - 23 h 50 min}. */
    public static Instant windowEnd(Instant now) {
        return now.minus(REFERENCE_MIN_AGE);
    }

    public static PriceChange change(CurrentPrice current, List<ReferenceSample> samples, Instant now) {
        if (!(current instanceof CurrentPrice.Known price) || !price.usable()) {
            return new PriceChange.Unknown(PriceChangeReason.NO_CURRENT_PRICE);
        }
        Instant from = windowStart(now);
        Instant to = windowEnd(now);
        Optional<ReferenceSample> reference = samples.stream()
                .filter(sample -> sample.sourceId().equals(price.sourceId()))
                .filter(sample -> !sample.observedAt().isBefore(from)
                        && !sample.observedAt().isAfter(to))
                .min(Comparator.comparing(ReferenceSample::observedAt));
        if (reference.isEmpty()) {
            return new PriceChange.Unknown(PriceChangeReason.NO_REFERENCE);
        }
        BigDecimal base = reference.get().value();
        if (base.signum() <= 0) {
            return new PriceChange.Unknown(PriceChangeReason.NON_POSITIVE_REFERENCE);
        }
        BigDecimal ratio = price.value().subtract(base).divide(base, RATIO_SCALE, RoundingMode.HALF_EVEN);
        return new PriceChange.Known(ratio, reference.get().observedAt());
    }
}
