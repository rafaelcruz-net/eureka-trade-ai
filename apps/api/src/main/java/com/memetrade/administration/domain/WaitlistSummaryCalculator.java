package com.memetrade.administration.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The visits of the site, the new requests for an invite and the conversion of today and of the last 7 and 28 days
 * (261221-site-comercial U6; F3; BR4.2, BR4.3). Whole UTC days, today included; exact integers and decimals only.
 */
public final class WaitlistSummaryCalculator {

    /** Decimal places of the conversion, cut and never rounded. */
    static final int CONVERSION_SCALE = 4;

    private WaitlistSummaryCalculator() {}

    /** The three periods, each with the number of UTC days it has, today included. */
    public enum Period {
        TODAY(1),
        LAST_7_DAYS(7),
        LAST_28_DAYS(28);

        private final int days;

        Period(int days) {
            this.days = days;
        }
    }

    /** The first and the last UTC day of the reads, both included. */
    public record Interval(LocalDate from, LocalDate to) {}

    /** @param conversion requests ÷ visits; empty without a visit, even when there are requests; may pass 1 */
    public record PeriodTotals(Period period, long visits, long requests, Optional<BigDecimal> conversion) {}

    public record Summary(Instant asOf, List<PeriodTotals> periods) {}

    /** The days that every period needs, for the instant {@code asOf}. */
    public static Interval interval(Instant asOf) {
        LocalDate today = today(asOf);
        return new Interval(first(today, Period.LAST_28_DAYS), today);
    }

    /** A day that is not in a map had none. */
    public static Summary summary(Map<LocalDate, Long> visits, Map<LocalDate, Long> requests, Instant asOf) {
        LocalDate today = today(asOf);
        return new Summary(
                asOf,
                Arrays.stream(Period.values())
                        .map(period -> totals(
                                period,
                                sum(visits, first(today, period), today),
                                sum(requests, first(today, period), today)))
                        .toList());
    }

    private static PeriodTotals totals(Period period, long visits, long requests) {
        Optional<BigDecimal> conversion = visits == 0
                ? Optional.empty()
                : Optional.of(BigDecimal.valueOf(requests)
                        .divide(BigDecimal.valueOf(visits), CONVERSION_SCALE, RoundingMode.DOWN));
        return new PeriodTotals(period, visits, requests, conversion);
    }

    private static long sum(Map<LocalDate, Long> days, LocalDate first, LocalDate last) {
        return days.entrySet().stream()
                .filter(day -> !day.getKey().isBefore(first) && !day.getKey().isAfter(last))
                .mapToLong(Map.Entry::getValue)
                .reduce(0, Math::addExact);
    }

    private static LocalDate today(Instant asOf) {
        return LocalDate.ofInstant(asOf, ZoneOffset.UTC);
    }

    private static LocalDate first(LocalDate today, Period period) {
        return today.minusDays(period.days - 1L);
    }
}
