package com.memetrade.marketdata.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.CurrentPrice;
import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.PriceChangeReason;
import com.memetrade.marketdata.domain.PriceChangeCalculator.ReferenceSample;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U2, Step 3, written BEFORE the code (BR1.1 to BR1.5; NFR2.1, NFR12.1): the 24 h change from the
 * current price of the line and the valid samples of the window, with the examples of functional-spec.md. Fixed instant
 * 12:30:00 UTC, so the ends of the window fall at 12:30:00 (24 h) and 12:40:00 (23 h 50 min) of the day before. The
 * expected values are written as exact text, never computed with floating point.
 */
class PriceChangeCalculatorTest {

    private static final Instant NOW = Instant.parse("2026-12-13T12:30:00Z");
    private static final Instant AGE_24H = Instant.parse("2026-12-12T12:30:00Z");
    private static final Instant AGE_23H50 = Instant.parse("2026-12-12T12:40:00Z");

    private static CurrentPrice current(String value, String source) {
        return new CurrentPrice.Known(new BigDecimal(value), source, false);
    }

    private static ReferenceSample sample(String source, Instant at, String value) {
        return new ReferenceSample(source, at, new BigDecimal(value));
    }

    private static PriceChange.Known known(PriceChange change) {
        assertThat(change).isInstanceOf(PriceChange.Known.class);
        return (PriceChange.Known) change;
    }

    private static PriceChangeReason reason(PriceChange change) {
        assertThat(change).isInstanceOf(PriceChange.Unknown.class);
        return ((PriceChange.Unknown) change).reason();
    }

    @Test
    void aRiseOfTenPercentIsTheRatioWithEightDecimals() {
        Instant reference = NOW.minus(Duration.ofHours(23).plusMinutes(55));

        PriceChange change = PriceChangeCalculator.change(
                current("0.0110", "sim-a"), List.of(sample("sim-a", reference, "0.0100")), NOW);

        assertThat(known(change).ratio().toPlainString()).isEqualTo("0.10000000");
        assertThat(known(change).referenceObservedAt()).isEqualTo(reference);
    }

    @Test
    void withoutASampleInTheWindowTheChangeIsUnknownWithoutReference() {
        Instant tooRecent = NOW.minus(Duration.ofHours(23).plusMinutes(49));
        Instant tooOld = AGE_24H.minusSeconds(1);

        PriceChange change = PriceChangeCalculator.change(
                current("0.0110", "sim-a"),
                List.of(sample("sim-a", tooRecent, "0.0100"), sample("sim-a", tooOld, "0.0100")),
                NOW);

        assertThat(reason(change)).isEqualTo(PriceChangeReason.NO_REFERENCE);
    }

    @Test
    void aSampleOfExactlyTwentyFourHoursIsTheReference() {
        PriceChange change = PriceChangeCalculator.change(
                current("0.0110", "sim-a"), List.of(sample("sim-a", AGE_24H, "0.0100")), NOW);

        assertThat(known(change).referenceObservedAt()).isEqualTo(AGE_24H);
    }

    @Test
    void aSampleOfExactlyTwentyThreeHoursFiftyMinutesIsTheReferenceAndOneSecondLessIsNot() {
        PriceChange atTheEnd = PriceChangeCalculator.change(
                current("0.0110", "sim-a"), List.of(sample("sim-a", AGE_23H50, "0.0100")), NOW);
        PriceChange past = PriceChangeCalculator.change(
                current("0.0110", "sim-a"), List.of(sample("sim-a", AGE_23H50.plusSeconds(1), "0.0100")), NOW);

        assertThat(known(atTheEnd).referenceObservedAt()).isEqualTo(AGE_23H50);
        assertThat(reason(past)).isEqualTo(PriceChangeReason.NO_REFERENCE);
    }

    @Test
    void theOldestSampleOfTheWindowIsTheReference() {
        Instant oldest = AGE_24H.plus(Duration.ofMinutes(2));
        Instant newer = AGE_24H.plus(Duration.ofMinutes(7));

        PriceChange change = PriceChangeCalculator.change(
                current("0.0110", "sim-a"),
                List.of(sample("sim-a", newer, "0.0105"), sample("sim-a", oldest, "0.0100")),
                NOW);

        assertThat(known(change).referenceObservedAt()).isEqualTo(oldest);
        assertThat(known(change).ratio().toPlainString()).isEqualTo("0.10000000");
    }

    @Test
    void aStaleCurrentPriceGivesNoCurrentPrice() {
        CurrentPrice stale = new CurrentPrice.Known(new BigDecimal("0.0110"), "sim-a", true);

        PriceChange change = PriceChangeCalculator.change(stale, List.of(sample("sim-a", AGE_24H, "0.0100")), NOW);

        assertThat(reason(change)).isEqualTo(PriceChangeReason.NO_CURRENT_PRICE);
    }

    @Test
    void aMissingCurrentPriceGivesNoCurrentPrice() {
        PriceChange change = PriceChangeCalculator.change(
                CurrentPrice.Missing.INSTANCE, List.of(sample("sim-a", AGE_24H, "0.0100")), NOW);

        assertThat(reason(change)).isEqualTo(PriceChangeReason.NO_CURRENT_PRICE);
    }

    @Test
    void aZeroReferenceIsUnknownNeverADivision() {
        PriceChange change =
                PriceChangeCalculator.change(current("0.0110", "sim-a"), List.of(sample("sim-a", AGE_24H, "0")), NOW);

        assertThat(reason(change)).isEqualTo(PriceChangeReason.NON_POSITIVE_REFERENCE);
    }

    @Test
    void theReasonsAreEvaluatedInOrderAndTheFirstWins() {
        // NO_CURRENT_PRICE comes before NON_POSITIVE_REFERENCE.
        PriceChange stalePriceAndZeroReference = PriceChangeCalculator.change(
                new CurrentPrice.Known(new BigDecimal("0.0110"), "sim-a", true),
                List.of(sample("sim-a", AGE_24H, "0")),
                NOW);
        // NO_CURRENT_PRICE comes before NO_REFERENCE.
        PriceChange missingAndNoReference = PriceChangeCalculator.change(CurrentPrice.Missing.INSTANCE, List.of(), NOW);
        // NO_REFERENCE comes before NON_POSITIVE_REFERENCE: a zero sample out of the window does not count.
        PriceChange zeroOutOfTheWindow = PriceChangeCalculator.change(
                current("0.0110", "sim-a"), List.of(sample("sim-a", AGE_24H.minusSeconds(60), "0")), NOW);

        assertThat(reason(stalePriceAndZeroReference)).isEqualTo(PriceChangeReason.NO_CURRENT_PRICE);
        assertThat(reason(missingAndNoReference)).isEqualTo(PriceChangeReason.NO_CURRENT_PRICE);
        assertThat(reason(zeroOutOfTheWindow)).isEqualTo(PriceChangeReason.NO_REFERENCE);
    }

    @Test
    void theReferenceComesFromTheSourceOfTheCurrentPriceNeverAnotherOne() {
        Instant a = AGE_24H.plus(Duration.ofMinutes(5));
        Instant b = AGE_24H.plus(Duration.ofMinutes(1));

        PriceChange change = PriceChangeCalculator.change(
                current("0.0110", "sim-a"), List.of(sample("sim-b", b, "0.0105"), sample("sim-a", a, "0.0100")), NOW);
        PriceChange onlyTheOtherSource =
                PriceChangeCalculator.change(current("0.0110", "sim-a"), List.of(sample("sim-b", b, "0.0105")), NOW);

        assertThat(known(change).ratio().toPlainString()).isEqualTo("0.10000000");
        assertThat(known(change).referenceObservedAt()).isEqualTo(a);
        assertThat(reason(onlyTheOtherSource)).isEqualTo(PriceChangeReason.NO_REFERENCE);
    }

    @Test
    void theSmallestRatioIsOneHundredMillionth() {
        PriceChange change = PriceChangeCalculator.change(
                current("1.00000001", "sim-a"), List.of(sample("sim-a", AGE_24H, "1.00000000")), NOW);

        assertThat(known(change).ratio().toPlainString()).isEqualTo("0.00000001");
    }

    @Test
    void theRatioIsRoundedHalfToEvenAtEightDecimals() {
        // 0.00000001 / 2 = 0.000000005, a tie: half even keeps 0.00000000.
        PriceChange tieDown = PriceChangeCalculator.change(
                current("2.00000001", "sim-a"), List.of(sample("sim-a", AGE_24H, "2")), NOW);
        // 0.00000003 / 2 = 0.000000015, a tie: half even goes up to 0.00000002.
        PriceChange tieUp = PriceChangeCalculator.change(
                current("2.00000003", "sim-a"), List.of(sample("sim-a", AGE_24H, "2")), NOW);
        // A fall: (0.0090 - 0.0100) / 0.0100 = -0.1.
        PriceChange fall = PriceChangeCalculator.change(
                current("0.0090", "sim-a"), List.of(sample("sim-a", AGE_24H, "0.0100")), NOW);
        // 1/3 does not end: 8 decimals.
        PriceChange third =
                PriceChangeCalculator.change(current("4", "sim-a"), List.of(sample("sim-a", AGE_24H, "3")), NOW);

        assertThat(known(tieDown).ratio().toPlainString()).isEqualTo("0.00000000");
        assertThat(known(tieUp).ratio().toPlainString()).isEqualTo("0.00000002");
        assertThat(known(fall).ratio().toPlainString()).isEqualTo("-0.10000000");
        assertThat(known(third).ratio().toPlainString()).isEqualTo("0.33333333");
    }

    @Test
    void theWindowIsMeasuredFromTheGivenInstant() {
        assertThat(PriceChangeCalculator.windowStart(NOW)).isEqualTo(AGE_24H);
        assertThat(PriceChangeCalculator.windowEnd(NOW)).isEqualTo(AGE_23H50);
    }
}
