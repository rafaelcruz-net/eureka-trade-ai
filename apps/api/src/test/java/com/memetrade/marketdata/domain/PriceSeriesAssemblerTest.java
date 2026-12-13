package com.memetrade.marketdata.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.PriceSeriesPoint;
import com.memetrade.marketdata.api.PriceSeriesValue;
import com.memetrade.marketdata.api.PriceSeriesValue.Reason;
import com.memetrade.marketdata.api.PriceSeriesView;
import com.memetrade.marketdata.api.PriceWindow;
import com.memetrade.marketdata.api.TrendDirection;
import com.memetrade.marketdata.domain.HourlyPriceRules.PriceSample;
import com.memetrade.marketdata.domain.PriceSeriesAssembler.HourRow;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U3, Step 3, written BEFORE the code (BR3.1 to BR3.7; NFR2.1, NFR2.2, NFR12.1): the price series
 * of one token by window. 1h and 4h are 12 and 48 buckets of 5 minutes ending at the last closed bucket
 * ({@code floor5(now) - 5 min}), each the last valid sample of the bucket (the smallest source on a tie), NO_SAMPLE
 * without one and BEFORE_HISTORY before the bucket of the oldest valid sample of the token. 1D is the 24 hours ending at
 * {@code L}, the latest hour of the table: a KNOWN row is its price, an UNKNOWN row is NO_SAMPLE, a missing hour is
 * BEFORE_HISTORY before the first point of the token and NOT_RECORDED from it on. {@code firstPointAt} is the first
 * KNOWN point; the direction is the one rule of the U2 over the first and the last KNOWN point.
 */
class PriceSeriesAssemblerTest {

    private static final Instant READ_AT = at("11:07:30");

    private static Instant at(String time) {
        return Instant.parse("2026-12-10T" + time + "Z");
    }

    private static PriceSample sample(String source, Instant observedAt, String value) {
        return new PriceSample(source, observedAt, new BigDecimal(value));
    }

    private static HourRow known(Instant hour, String price) {
        return new HourRow(hour, Optional.of(new BigDecimal(price)));
    }

    private static HourRow unknown(Instant hour) {
        return new HourRow(hour, Optional.empty());
    }

    private static PriceSeriesValue value(String price) {
        return new PriceSeriesValue.Known(new BigDecimal(price));
    }

    private static PriceSeriesValue gap(Reason reason) {
        return new PriceSeriesValue.Unknown(reason);
    }

    private static List<PriceSeriesValue> values(PriceSeriesView view) {
        return view.points().stream().map(PriceSeriesPoint::value).toList();
    }

    /** One sample in the middle of every bucket from {@code first} to {@code last}, price {@code 1.00NN}. */
    private static List<PriceSample> everyBucket(Instant first, Instant last) {
        List<PriceSample> samples = new ArrayList<>();
        int index = 0;
        for (Instant bucket = first; !bucket.isAfter(last); bucket = bucket.plus(Duration.ofMinutes(5))) {
            samples.add(sample("sim-a", bucket.plusSeconds(150), "1.00" + String.format("%02d", index++)));
        }
        return samples;
    }

    // --- 1h and 4h (BR3.1 to BR3.3) ---

    @Test
    void theHourWindowHasTwelveBucketsEndingAtTheLastClosedOne() {
        List<PriceSample> samples = everyBucket(at("10:05:00"), at("11:00:00"));
        // The current bucket (11:05) never appears, even with a sample in it.
        samples.add(sample("sim-a", at("11:05:00"), "9.99"));
        samples.add(sample("sim-a", at("11:06:10"), "9.99"));

        PriceSeriesView view =
                PriceSeriesAssembler.fiveMinute(PriceWindow.H1, READ_AT, samples, Optional.of(at("08:00:00")));

        assertThat(view.window()).isEqualTo(PriceWindow.H1);
        assertThat(view.bucket()).isEqualTo(Duration.ofMinutes(5));
        assertThat(view.points()).hasSize(12);
        assertThat(view.points().getFirst().at()).isEqualTo(at("10:05:00"));
        assertThat(view.points().getLast().at()).isEqualTo(at("11:00:00"));
        assertThat(view.points().getLast().value()).isEqualTo(value("1.0011"));
        assertThat(view.firstPointAt()).contains(at("10:05:00"));
        assertThat(values(view)).allMatch(PriceSeriesValue.Known.class::isInstance);
    }

    @Test
    void theFourHourWindowHasFortyEightBucketsFromSevenOFiveToEleven() {
        PriceSeriesView view = PriceSeriesAssembler.fiveMinute(
                PriceWindow.H4, READ_AT, everyBucket(at("07:05:00"), at("11:00:00")), Optional.of(at("06:00:00")));

        assertThat(view.points()).hasSize(48);
        assertThat(view.points().getFirst().at()).isEqualTo(at("07:05:00"));
        assertThat(view.points().getLast().at()).isEqualTo(at("11:00:00"));
        assertThat(view.points()).extracting(PriceSeriesPoint::at).isSorted().doesNotHaveDuplicates();
    }

    @Test
    void aBucketWithTwoSamplesIsWorthTheLaterOneAndATieGoesToTheSmallestSource() {
        List<PriceSample> samples = new ArrayList<>(everyBucket(at("10:05:00"), at("11:00:00")));
        samples.removeIf(sample -> !sample.observedAt().isBefore(at("10:30:00"))
                && sample.observedAt().isBefore(at("10:40:00")));
        samples.add(sample("sim-a", at("10:31:00"), "2.0000"));
        samples.add(sample("sim-b", at("10:33:00"), "2.0100"));
        samples.add(sample("sim-b", at("10:36:00"), "3.0100"));
        samples.add(sample("sim-a", at("10:36:00"), "3.0000"));

        PriceSeriesView view = PriceSeriesAssembler.fiveMinute(PriceWindow.H1, READ_AT, samples, Optional.of(TEN()));

        assertThat(view.points().get(5).at()).isEqualTo(at("10:30:00"));
        assertThat(view.points().get(5).value()).isEqualTo(value("2.0100"));
        assertThat(view.points().get(6).value()).isEqualTo(value("3.0000"));
    }

    private static Instant TEN() {
        return at("10:00:00");
    }

    @Test
    void theBucketsBeforeTheOldestValidSampleAreBeforeHistoryAndTheOthersWithoutSampleNoSample() {
        List<PriceSample> samples = List.of(sample("sim-a", at("10:41:00"), "0.5000"));

        PriceSeriesView view =
                PriceSeriesAssembler.fiveMinute(PriceWindow.H1, READ_AT, samples, Optional.of(at("10:41:00")));

        List<PriceSeriesValue> values = values(view);
        assertThat(values.subList(0, 7)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
        assertThat(values.get(7)).isEqualTo(value("0.5000"));
        assertThat(values.subList(8, 12)).allMatch(gap(Reason.NO_SAMPLE)::equals);
        assertThat(view.firstPointAt()).contains(at("10:40:00"));
        assertThat(view.direction()).isEqualTo(TrendDirection.INSUFFICIENT);
    }

    @Test
    void aTokenWithoutAnyValidSampleIsBeforeHistoryEverywhereWithoutFirstPoint() {
        PriceSeriesView view = PriceSeriesAssembler.fiveMinute(PriceWindow.H4, READ_AT, List.of(), Optional.empty());

        assertThat(view.points()).hasSize(48);
        assertThat(values(view)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
        assertThat(view.firstPointAt()).isEmpty();
        assertThat(view.direction()).isEqualTo(TrendDirection.INSUFFICIENT);
    }

    @Test
    void aBucketWithoutSampleInTheMiddleIsNoSampleNeverZeroNorTheNeighbour() {
        List<PriceSample> samples = new ArrayList<>(everyBucket(at("10:05:00"), at("11:00:00")));
        samples.removeIf(sample -> sample.observedAt().isAfter(at("10:30:00"))
                && sample.observedAt().isBefore(at("10:40:00")));

        PriceSeriesView view =
                PriceSeriesAssembler.fiveMinute(PriceWindow.H1, READ_AT, samples, Optional.of(at("09:00:00")));

        assertThat(values(view).get(5)).isEqualTo(gap(Reason.NO_SAMPLE));
        assertThat(values(view).get(6)).isEqualTo(gap(Reason.NO_SAMPLE));
        assertThat(values(view)).doesNotContain(value("0"));
    }

    @Test
    void aReadOnTheBoundaryOfABucketEndsFiveMinutesBefore() {
        PriceSeriesView view = PriceSeriesAssembler.fiveMinute(
                PriceWindow.H1, at("11:05:00"), everyBucket(at("10:05:00"), at("11:00:00")), Optional.of(TEN()));

        assertThat(view.points().getLast().at()).isEqualTo(at("11:00:00"));
        assertThat(view.points().getFirst().at()).isEqualTo(at("10:05:00"));
    }

    // --- 1D (BR3.4) ---

    @Test
    void theDayEndsAtTheLatestHourOfTheTableWithBeforeHistoryUntilTheFirstPoint() {
        List<HourRow> rows = List.of(
                known(at("11:00:00"), "1.0000"), known(at("12:00:00"), "1.0500"), known(at("13:00:00"), "1.1000"));

        PriceSeriesView view = PriceSeriesAssembler.hourly(
                at("14:20:00"), Optional.of(at("13:00:00")), rows, Optional.of(at("11:00:00")));

        assertThat(view.window()).isEqualTo(PriceWindow.D1);
        assertThat(view.bucket()).isEqualTo(Duration.ofHours(1));
        assertThat(view.points()).hasSize(24);
        assertThat(view.points().getFirst().at()).isEqualTo(Instant.parse("2026-12-09T14:00:00Z"));
        assertThat(view.points().getLast().at()).isEqualTo(at("13:00:00"));
        assertThat(values(view).subList(0, 21)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
        assertThat(values(view).subList(21, 24)).containsExactly(value("1.0000"), value("1.0500"), value("1.1000"));
        assertThat(view.firstPointAt()).contains(at("11:00:00"));
        assertThat(view.direction()).isEqualTo(TrendDirection.UP);
    }

    @Test
    void anUnknownRowIsNoSampleAndAMissingHourAfterTheFirstPointIsNotRecorded() {
        List<HourRow> rows = new ArrayList<>();
        for (int hour = 8; hour <= 13; hour++) {
            Instant start = at(String.format("%02d:00:00", hour));
            if (hour == 10) {
                rows.add(unknown(start));
            } else if (hour != 12) {
                rows.add(known(start, "2.00"));
            }
        }

        PriceSeriesView view = PriceSeriesAssembler.hourly(
                at("14:20:00"), Optional.of(at("13:00:00")), rows, Optional.of(at("08:00:00")));

        List<PriceSeriesValue> values = values(view);
        assertThat(values.get(17)).as("07:00").isEqualTo(gap(Reason.BEFORE_HISTORY));
        assertThat(values.get(18)).as("08:00").isEqualTo(value("2.00"));
        assertThat(values.get(20)).as("10:00").isEqualTo(gap(Reason.NO_SAMPLE));
        assertThat(values.get(22)).as("12:00").isEqualTo(gap(Reason.NOT_RECORDED));
        assertThat(values.get(23)).as("13:00").isEqualTo(value("2.00"));
    }

    @Test
    void theFirstPointOfTheTokenMayBeUnknownAndAnOlderFirstPointMakesEveryMissingHourNotRecorded() {
        PriceSeriesView fromUnknown = PriceSeriesAssembler.hourly(
                at("14:20:00"),
                Optional.of(at("13:00:00")),
                List.of(unknown(at("12:00:00")), known(at("13:00:00"), "1")),
                Optional.of(at("12:00:00")));
        PriceSeriesView older = PriceSeriesAssembler.hourly(
                at("14:20:00"),
                Optional.of(at("13:00:00")),
                List.of(known(at("13:00:00"), "1")),
                Optional.of(Instant.parse("2026-12-05T00:00:00Z")));

        assertThat(values(fromUnknown).get(21)).isEqualTo(gap(Reason.BEFORE_HISTORY));
        assertThat(values(fromUnknown).get(22)).isEqualTo(gap(Reason.NO_SAMPLE));
        assertThat(fromUnknown.firstPointAt()).contains(at("13:00:00"));
        assertThat(values(older).subList(0, 23)).allMatch(gap(Reason.NOT_RECORDED)::equals);
    }

    @Test
    void withAnEmptyTableTheDayEndsAtTheLastWritableHourAllBeforeHistory() {
        PriceSeriesView view =
                PriceSeriesAssembler.hourly(at("14:20:00"), Optional.empty(), List.of(), Optional.empty());

        assertThat(view.points()).hasSize(24);
        assertThat(view.points().getLast().at()).isEqualTo(at("13:00:00"));
        assertThat(values(view)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
        assertThat(view.firstPointAt()).isEmpty();
        assertThat(view.direction()).isEqualTo(TrendDirection.INSUFFICIENT);
    }

    // --- direction and first point (BR3.5, BR3.6) ---

    @Test
    void theDirectionIsTheRuleOfTheTrendOverTheFirstAndTheLastKnownPoint() {
        assertThat(direction("1.0000", "1.0099")).isEqualTo(TrendDirection.FLAT);
        assertThat(direction("1.0000", "1.0100")).isEqualTo(TrendDirection.UP);
        assertThat(direction("1.0000", "0.9900")).isEqualTo(TrendDirection.DOWN);
    }

    @Test
    void gapsBetweenKnownPointsDoNotChangeTheDirectionNorTheFirstPoint() {
        List<HourRow> rows = List.of(
                unknown(at("10:00:00")),
                known(at("11:00:00"), "1.0000"),
                unknown(at("12:00:00")),
                known(at("13:00:00"), "1.0099"));

        PriceSeriesView view = PriceSeriesAssembler.hourly(
                at("14:20:00"), Optional.of(at("13:00:00")), rows, Optional.of(at("10:00:00")));

        assertThat(view.firstPointAt()).contains(at("11:00:00"));
        assertThat(view.direction()).isEqualTo(TrendDirection.FLAT);
    }

    /** The direction of a 1D whose only two KNOWN points are {@code first} and {@code last}. */
    private static TrendDirection direction(String first, String last) {
        List<HourRow> rows = List.of(known(at("12:00:00"), first), known(at("13:00:00"), last));
        return PriceSeriesAssembler.hourly(
                        at("14:20:00"), Optional.of(at("13:00:00")), rows, Optional.of(at("12:00:00")))
                .direction();
    }
}
