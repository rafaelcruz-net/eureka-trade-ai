package com.memetrade.marketdata.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.PriceSeriesValue;
import com.memetrade.marketdata.domain.HourlyPriceRules.PriceSample;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U3, Step 3, written BEFORE the code (BR1.1 to BR1.5, BR1.8, BR2.1; NFR7.4, NFR7.7; NFR12.1): the
 * hourly price point (the last valid sample of the hour, the smallest source on a tie, UNKNOWN without one, never a
 * zero nor the price of the hour before), the range of writable hours of a pass (from {@code max(L + 1 h, C - 23 h)}
 * up to the last hour {@code H} with {@code H + 1 h 5 min <= now}, oldest first), the budget of 4 minutes and the
 * strict cut of 7 days of the purge. Fixed UTC instants, exact decimals written as text.
 */
class HourlyPriceRulesTest {

    private static final Instant DAY = Instant.parse("2026-12-10T00:00:00Z");
    private static final Instant TEN = at("10:00:00");
    private static final Set<String> BOTH = Set.of("sim-a", "sim-b");

    private static Instant at(String time) {
        return Instant.parse("2026-12-10T" + time + "Z");
    }

    private static Instant dayBefore(String time) {
        return Instant.parse("2026-12-09T" + time + "Z");
    }

    private static PriceSample sample(String source, Instant observedAt, String value) {
        return new PriceSample(source, observedAt, new BigDecimal(value));
    }

    private static List<Instant> hours(Instant from, Instant to) {
        List<Instant> hours = new ArrayList<>();
        for (Instant hour = from; !hour.isAfter(to); hour = hour.plus(Duration.ofHours(1))) {
            hours.add(hour);
        }
        return hours;
    }

    // --- the hourly point (BR1.1 to BR1.3) ---

    @Test
    void thePointOfTheHourIsTheLastValidSampleOfTheHour() {
        List<PriceSample> samples =
                List.of(sample("sim-a", at("10:05:00"), "0.0100"), sample("sim-a", at("10:55:00"), "0.0104"));

        assertThat(HourlyPriceRules.point(TEN, samples, BOTH))
                .isEqualTo(new PriceSeriesValue.Known(new BigDecimal("0.0104")));
    }

    @Test
    void aTieOnTheInstantGoesToTheSmallestSourceWhateverTheOrderOfTheSamples() {
        List<PriceSample> samples =
                List.of(sample("sim-b", at("10:55:00"), "0.0105"), sample("sim-a", at("10:55:00"), "0.0104"));

        assertThat(HourlyPriceRules.point(TEN, samples, BOTH))
                .isEqualTo(new PriceSeriesValue.Known(new BigDecimal("0.0104")));
        assertThat(HourlyPriceRules.point(TEN, List.of(samples.get(1), samples.get(0)), BOTH))
                .isEqualTo(new PriceSeriesValue.Known(new BigDecimal("0.0104")));
    }

    @Test
    void aSampleOfASourceDisabledAtThePassDoesNotCount() {
        List<PriceSample> samples =
                List.of(sample("sim-a", at("10:10:00"), "0.0100"), sample("sim-b", at("10:50:00"), "0.0999"));

        assertThat(HourlyPriceRules.point(TEN, samples, Set.of("sim-a")))
                .isEqualTo(new PriceSeriesValue.Known(new BigDecimal("0.0100")));
        assertThat(HourlyPriceRules.point(TEN, List.of(samples.get(1)), Set.of("sim-a")))
                .isEqualTo(new PriceSeriesValue.Unknown(PriceSeriesValue.Reason.NO_SAMPLE));
    }

    @Test
    void anHourWithoutAValidSampleIsUnknownNeverZeroNorThePriceOfTheHourBefore() {
        // The samples of the hours around it never fill it: [H, H + 1 h) is half-open.
        List<PriceSample> samples =
                List.of(sample("sim-a", at("09:59:59"), "0.0200"), sample("sim-a", at("11:00:00"), "0.0300"));

        PriceSeriesValue point = HourlyPriceRules.point(TEN, samples, BOTH);

        assertThat(point).isEqualTo(new PriceSeriesValue.Unknown(PriceSeriesValue.Reason.NO_SAMPLE));
        assertThat(HourlyPriceRules.point(TEN, List.of(), BOTH)).isEqualTo(point);
    }

    @Test
    void theStartOfTheHourCountsAndThePriceIsKeptWithoutRounding() {
        List<PriceSample> samples = List.of(sample("sim-a", TEN, "0.000012345678901234567"));

        assertThat(HourlyPriceRules.point(TEN, samples, BOTH))
                .isEqualTo(new PriceSeriesValue.Known(new BigDecimal("0.000012345678901234567")));
        assertThat(HourlyPriceRules.latestValid(samples, TEN, TEN.plus(Duration.ofHours(1)), BOTH))
                .map(PriceSample::value)
                .contains(new BigDecimal("0.000012345678901234567"));
    }

    // --- the writable hours of a pass (BR1.5) ---

    @Test
    void beforeOneHourAndFiveMinutesAfterItsStartAnHourIsNotWritable() {
        Optional<Instant> latest = Optional.of(at("09:00:00"));

        assertThat(HourlyPriceRules.writableHours(at("11:03:00"), latest)).isEmpty();
        assertThat(HourlyPriceRules.writableHours(at("11:04:59"), latest)).isEmpty();
        assertThat(HourlyPriceRules.writableHours(at("11:05:00"), latest)).containsExactly(TEN);
    }

    @Test
    void aShortRecoveryWritesEveryMissingHourOldestFirst() {
        assertThat(HourlyPriceRules.writableHours(at("14:20:00"), Optional.of(at("08:00:00"))))
                .containsExactly(at("09:00:00"), at("10:00:00"), at("11:00:00"), at("12:00:00"), at("13:00:00"));
    }

    @Test
    void aLongRecoveryStartsTwentyThreeHoursBeforeTheCurrentHour() {
        // The worker stopped for 30 hours: the latest hour written is 08:00 of two days before.
        Optional<Instant> latest = Optional.of(Instant.parse("2026-12-08T08:00:00Z"));

        List<Instant> written = HourlyPriceRules.writableHours(at("14:20:00"), latest);

        assertThat(written).containsExactlyElementsOf(hours(dayBefore("15:00:00"), at("13:00:00")));
        assertThat(written).hasSize(23);
    }

    @Test
    void aLongRecoveryRunEarlyLeavesTheLastHourToThePassOfFiveMinutesAfter() {
        Optional<Instant> latest = Optional.of(Instant.parse("2026-12-08T08:00:00Z"));

        List<Instant> early = HourlyPriceRules.writableHours(at("14:03:00"), latest);

        assertThat(early).containsExactlyElementsOf(hours(dayBefore("15:00:00"), at("12:00:00")));
        assertThat(HourlyPriceRules.writableHours(at("14:05:00"), Optional.of(early.getLast())))
                .containsExactly(at("13:00:00"));
    }

    @Test
    void anEmptyTableStartsTwentyThreeHoursBeforeTheCurrentHour() {
        assertThat(HourlyPriceRules.writableHours(at("14:20:00"), Optional.empty()))
                .containsExactlyElementsOf(hours(dayBefore("15:00:00"), at("13:00:00")));
    }

    @Test
    void nothingIsWritableWhenTheLatestHourIsAlreadyTheLastWritableOne() {
        assertThat(HourlyPriceRules.writableHours(at("14:20:00"), Optional.of(at("13:00:00"))))
                .isEmpty();
        assertThat(HourlyPriceRules.writableHours(at("14:20:00"), Optional.of(at("14:00:00"))))
                .isEmpty();
    }

    // --- the budget of 4 minutes (NFR7.4) ---

    @Test
    void theBudgetLetsAnHourStartUntilFourMinutesAfterTheStartOfThePass() {
        PassBudget budget = PassBudget.startingAt(at("14:20:00"));

        assertThat(budget.deadline()).isEqualTo(at("14:24:00"));
        assertThat(budget.allowsStartAt(at("14:20:00"))).isTrue();
        assertThat(budget.allowsStartAt(at("14:23:59.999"))).isTrue();
        assertThat(budget.allowsStartAt(at("14:24:00"))).isFalse();
        assertThat(budget.allowsStartAt(at("14:30:00"))).isFalse();
    }

    @Test
    void anExhaustedBudgetLeavesTheNextHoursToTheNextPassInTheSameOrder() {
        Instant now = at("14:20:00");
        List<Instant> range = HourlyPriceRules.writableHours(now, Optional.of(at("08:00:00")));
        PassBudget budget = PassBudget.startingAt(now);
        // The clock read before each hour: the fourth hour would start at 14:24:00.
        List<Instant> reads = List.of(now, at("14:21:30"), at("14:23:00"), at("14:24:00"), at("14:24:10"));

        List<Instant> written = new ArrayList<>();
        for (int index = 0; index < range.size() && budget.allowsStartAt(reads.get(index)); index++) {
            written.add(range.get(index));
        }

        assertThat(written).containsExactly(at("09:00:00"), at("10:00:00"), at("11:00:00"));
        assertThat(HourlyPriceRules.writableHours(at("14:25:00"), Optional.of(written.getLast())))
                .containsExactly(at("12:00:00"), at("13:00:00"));
    }

    // --- the purge of 7 days (BR2.1) ---

    @Test
    void thePurgeCutIsStrictlySevenDaysBeforeNow() {
        Instant now = at("14:20:00");

        assertThat(HourlyPriceRules.purgeCutoff(now)).isEqualTo(now.minus(Duration.ofDays(7)));
        assertThat(HourlyPriceRules.expired(now.minus(Duration.ofDays(7)).minus(Duration.ofHours(1)), now))
                .isTrue();
        assertThat(HourlyPriceRules.expired(now.minus(Duration.ofDays(7)), now)).isFalse();
        assertThat(HourlyPriceRules.expired(now.minus(Duration.ofDays(6)).minus(Duration.ofHours(23)), now))
                .isFalse();
    }

    @Test
    void sevenDaysOfPassesKeepAtMostOneHundredAndSixtyEightPointsPerToken() {
        // AC4.5.3: one point per hour, purged after 7 days, with a pass every 5 minutes for 8 days.
        List<Instant> kept = new ArrayList<>();
        Optional<Instant> latest = Optional.empty();
        int most = 0;
        for (Instant now = DAY; now.isBefore(DAY.plus(Duration.ofDays(8))); now = now.plus(Duration.ofMinutes(5))) {
            List<Instant> writable = HourlyPriceRules.writableHours(now, latest);
            kept.addAll(writable);
            if (!writable.isEmpty()) {
                latest = Optional.of(writable.getLast());
            }
            Instant current = now;
            kept.removeIf(hour -> HourlyPriceRules.expired(hour, current));
            most = Math.max(most, kept.size());
        }

        assertThat(most).isLessThanOrEqualTo(168);
        assertThat(kept).doesNotHaveDuplicates();
    }
}
