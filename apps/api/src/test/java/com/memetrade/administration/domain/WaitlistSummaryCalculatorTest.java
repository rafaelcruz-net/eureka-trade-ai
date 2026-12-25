package com.memetrade.administration.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.administration.domain.WaitlistSummaryCalculator.Interval;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.Period;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.PeriodTotals;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.Summary;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 261221-site-comercial U6, Step 6 (BR4.2, BR4.3): the periods and the conversion, with known results. */
class WaitlistSummaryCalculatorTest {

    /** 23:30 in UTC: a day of another zone would be the next one. */
    private static final Instant NOW = Instant.parse("2027-02-28T23:30:00Z");

    private static final LocalDate TODAY = LocalDate.parse("2027-02-28");

    @Test
    void theReadCoversTodayAndThe27DaysBefore() {
        assertThat(WaitlistSummaryCalculator.interval(NOW))
                .isEqualTo(new Interval(LocalDate.parse("2027-02-01"), TODAY));
    }

    @Test
    void eachPeriodSumsItsWholeDaysWithTodayAndNothingAtTheEdge() {
        Map<LocalDate, Long> visits = Map.of(
                TODAY,
                1L,
                TODAY.minusDays(6),
                10L,
                TODAY.minusDays(7),
                100L,
                TODAY.minusDays(27),
                1_000L,
                TODAY.minusDays(28),
                10_000L,
                TODAY.plusDays(1),
                100_000L);
        Map<LocalDate, Long> requests = Map.of(TODAY.minusDays(6), 2L, TODAY.minusDays(7), 3L);

        Summary summary = WaitlistSummaryCalculator.summary(visits, requests, NOW);

        assertThat(summary.asOf()).isEqualTo(NOW);
        assertThat(summary.periods())
                .containsExactly(
                        new PeriodTotals(Period.TODAY, 1, 0, Optional.of(new BigDecimal("0.0000"))),
                        new PeriodTotals(Period.LAST_7_DAYS, 11, 2, Optional.of(new BigDecimal("0.1818"))),
                        new PeriodTotals(Period.LAST_28_DAYS, 1_111, 5, Optional.of(new BigDecimal("0.0045"))));
    }

    @ParameterizedTest
    @CsvSource({
        "1204, 85, 0.0705",
        "3, 2, 0.6666",
        "10001, 1, 0.0000",
        "5000, 1, 0.0002",
        "5, 6, 1.2000",
        "4, 4, 1.0000",
        "9000000000, 3, 0.0000"
    })
    void theConversionIsCutAtTheFourthPlaceAndMayPassOne(long visits, long requests, String expected) {
        assertThat(today(visits, requests)).contains(new BigDecimal(expected));
    }

    @Test
    void withoutAVisitThereIsNoConversionEvenWithRequests() {
        assertThat(today(0, 4)).isEmpty();
        assertThat(WaitlistSummaryCalculator.summary(Map.of(), Map.of(), NOW).periods())
                .hasSize(3)
                .allSatisfy(period -> {
                    assertThat(period.visits()).isZero();
                    assertThat(period.requests()).isZero();
                    assertThat(period.conversion()).isEmpty();
                });
    }

    private static Optional<BigDecimal> today(long visits, long requests) {
        return WaitlistSummaryCalculator.summary(Map.of(TODAY, visits), Map.of(TODAY, requests), NOW)
                .periods()
                .getFirst()
                .conversion();
    }
}
