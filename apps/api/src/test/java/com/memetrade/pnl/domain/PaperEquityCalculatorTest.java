package com.memetrade.pnl.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 261216-web-canvas-fidelity U2, Step 5 (written BEFORE the code, financial core; BR2.5; NFR8.14): the PAPER equity from
 * the markings of the open accounts of a person, with known results in exact decimals. Unknown is never a partial sum
 * nor a zero; a person without an open account has US$ 0.
 */
class PaperEquityCalculatorTest {

    private static final Instant NOW = Instant.parse("2026-12-17T15:00:00Z");

    @Test
    void oneMarkedAndPricedAccountIsItsLastEquityAsOfItsMarking() {
        Instant marked = NOW.minusSeconds(60);

        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(1, 1, 1, new BigDecimal("1000.123456"), Optional.of(marked)), NOW);

        assertThat(equity).isEqualTo(new PaperEquity.At(new BigDecimal("1000.123456"), Optional.of(marked)));
    }

    @Test
    void severalAccountsAreTheExactSumAsOfTheOldestMarking() {
        Instant oldest = NOW.minusSeconds(90);

        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(3, 3, 3, new BigDecimal("0.300003"), Optional.of(oldest)), NOW);

        assertThat(equity).isEqualTo(new PaperEquity.At(new BigDecimal("0.300003"), Optional.of(oldest)));
    }

    @Test
    void anAccountNeverMarkedMakesTheEquityUnknownNeverAPartialSum() {
        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(2, 1, 1, new BigDecimal("500.000000"), Optional.of(NOW.minusSeconds(30))), NOW);

        assertThat(equity).isEqualTo(new PaperEquity.Unknown(PaperEquityUnknownReason.NOT_MARKED));
    }

    @Test
    void aMarkingWithoutATrustedPriceMakesTheEquityUnknownNeverZero() {
        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(2, 2, 1, new BigDecimal("500.000000"), Optional.of(NOW.minusSeconds(30))), NOW);

        assertThat(equity).isEqualTo(new PaperEquity.Unknown(PaperEquityUnknownReason.PRICE_UNKNOWN));
    }

    @Test
    void aMarkingOfFourMinutesAndFiftyNineSecondsStillCounts() {
        Instant marked = NOW.minus(Duration.ofMinutes(4).plusSeconds(59));

        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(1, 1, 1, new BigDecimal("10.000000"), Optional.of(marked)), NOW);

        assertThat(equity).isEqualTo(new PaperEquity.At(new BigDecimal("10.000000"), Optional.of(marked)));
    }

    @Test
    void aMarkingOfFiveMinutesAndOneSecondIsStale() {
        Instant marked = NOW.minus(Duration.ofMinutes(5).plusSeconds(1));

        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(1, 1, 1, new BigDecimal("10.000000"), Optional.of(marked)), NOW);

        assertThat(equity).isEqualTo(new PaperEquity.Unknown(PaperEquityUnknownReason.STALE));
    }

    @Test
    void aPersonWithoutAnOpenAccountHasZeroWithoutAMarking() {
        PaperEquity equity =
                PaperEquityCalculator.equity(new PaperEquityMarks(0, 0, 0, BigDecimal.ZERO, Optional.empty()), NOW);

        assertThat(equity).isInstanceOf(PaperEquity.At.class);
        PaperEquity.At at = (PaperEquity.At) equity;
        assertThat(at.amount()).isEqualByComparingTo("0");
        assertThat(at.amount().toPlainString()).isEqualTo("0.000000");
        assertThat(at.asOf()).isEmpty();
    }

    @Test
    void theSumKeepsTheSixDecimalsOfTheLedger() {
        PaperEquity equity = PaperEquityCalculator.equity(
                new PaperEquityMarks(1, 1, 1, new BigDecimal("12.5"), Optional.of(NOW.minusSeconds(10))), NOW);

        assertThat(((PaperEquity.At) equity).amount().toPlainString()).isEqualTo("12.500000");
    }

    @Test
    void inconsistentCountsAreRefused() {
        assertThatThrownBy(() -> new PaperEquityMarks(1, 2, 1, BigDecimal.ONE, Optional.of(NOW)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaperEquityMarks(2, 1, 2, BigDecimal.ONE, Optional.of(NOW)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
