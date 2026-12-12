package com.memetrade.pnl.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.pnl.domain.PnlSeries.Bucket;
import com.memetrade.pnl.domain.PnlSeries.Period;
import com.memetrade.pnl.domain.SeriesValue.Known;
import com.memetrade.pnl.domain.SeriesValue.Unknown;
import com.memetrade.pnl.domain.SeriesValue.UnknownReason;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U1, Step 5: WRITTEN BEFORE THE CODE (BR2.2 to BR2.6, BR2.8; ADR-007; NFR7.7, NFR7.9; US1.1,
 * US1.2). The series of the P&L PAPER from the snapshots, with fixed UTC instants (never {@code now()}):
 *
 * <ul>
 *   <li>1D has 24 hourly points, 7D 168 and 30D 180 blocks of 4 h aligned at 00, 04, 08, 12, 16 and 20 h UTC;
 *   <li>an hour hh is readable only from hh:20: at 10:05 the 1D ends at 09:00, at 10:20 the 10:00 enters;
 *   <li>a closed hour without snapshot is NOT_RECORDED, an hour before the first snapshot BEFORE_HISTORY;
 *   <li>a block of 4 h is KNOWN only with every closed hour KNOWN, worth the last one; otherwise the reason of its first
 *       UNKNOWN hour; the current block uses only the closed hours and is never empty;
 *   <li>the amounts are the exact decimals of the snapshots.
 * </ul>
 */
@Tag("u1-pnl-chart")
class PnlSeriesAssemblerTest {

    private static final UUID TENANT = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    @Test
    void theOneDayHas24HourlyPointsEndingAtTheLastClosedHour() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");
        Instant first = Instant.parse("2026-11-29T00:00:00Z");

        PnlSeries series = PnlSeriesAssembler.assemble(
                Period.D1,
                now,
                hourly(first, Instant.parse("2026-11-30T10:00:00Z"), "1.000000"),
                Optional.of(first),
                true);

        assertThat(series.period()).isEqualTo(Period.D1);
        assertThat(series.bucket()).isEqualTo(Bucket.PT1H);
        assertThat(series.points()).hasSize(24);
        assertThat(series.points().getFirst().at()).isEqualTo(Instant.parse("2026-11-29T11:00:00Z"));
        assertThat(series.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T10:00:00Z"));
        assertThat(series.points())
                .allSatisfy(point -> assertThat(point.value()).isInstanceOf(Known.class));
        assertThat(series.hasPaperBot()).isTrue();
        assertThat(series.firstSnapshotAt()).contains(first);
    }

    @Test
    void theSevenDaysHave168HourlyPoints() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");

        PnlSeries series = PnlSeriesAssembler.assemble(Period.D7, now, List.of(), Optional.empty(), true);

        assertThat(series.bucket()).isEqualTo(Bucket.PT1H);
        assertThat(series.points()).hasSize(168);
        assertThat(series.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T10:00:00Z"));
        assertThat(Duration.between(
                        series.points().getFirst().at(),
                        series.points().getLast().at()))
                .isEqualTo(Duration.ofHours(167));
    }

    @Test
    void theThirtyDaysHave180BlocksOfFourHoursAlignedInUtc() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");

        PnlSeries series = PnlSeriesAssembler.assemble(Period.D30, now, List.of(), Optional.empty(), false);

        assertThat(series.bucket()).isEqualTo(Bucket.PT4H);
        assertThat(series.points()).hasSize(180);
        assertThat(series.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T08:00:00Z"));
        assertThat(series.points()).allSatisfy(point -> assertThat(
                        point.at().atZone(java.time.ZoneOffset.UTC).getHour() % 4)
                .isZero());
        assertThat(series.hasPaperBot()).isFalse();
    }

    @Test
    void anHourIsReadableOnlyFromTwentyPastTheHour() {
        Instant first = Instant.parse("2026-11-29T00:00:00Z");
        List<PnlSnapshot> snapshots = hourly(first, Instant.parse("2026-11-30T10:00:00Z"), "1.000000");

        PnlSeries at1005 = PnlSeriesAssembler.assemble(
                Period.D1, Instant.parse("2026-11-30T10:05:00Z"), snapshots, Optional.of(first), true);
        PnlSeries at1019 = PnlSeriesAssembler.assemble(
                Period.D1, Instant.parse("2026-11-30T10:19:59Z"), snapshots, Optional.of(first), true);
        PnlSeries at1020 = PnlSeriesAssembler.assemble(
                Period.D1, Instant.parse("2026-11-30T10:20:00Z"), snapshots, Optional.of(first), true);

        assertThat(at1005.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T09:00:00Z"));
        assertThat(at1019.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T09:00:00Z"));
        assertThat(at1020.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T10:00:00Z"));
        assertThat(PnlSeriesAssembler.lastClosedHour(Instant.parse("2026-11-30T10:20:00Z")))
                .isEqualTo(Instant.parse("2026-11-30T10:00:00Z"));
    }

    @Test
    void aMissingHourIsNotRecordedAnHourBeforeTheFirstIsBeforeHistoryAndAWrittenUnknownKeepsItsReason() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");
        Instant first = Instant.parse("2026-11-30T05:00:00Z");
        List<PnlSnapshot> snapshots = new ArrayList<>(hourly(first, Instant.parse("2026-11-30T10:00:00Z"), "2.500000"));
        snapshots.removeIf(s -> s.hourStart().equals(Instant.parse("2026-11-30T07:00:00Z")));
        snapshots.replaceAll(
                s -> s.hourStart().equals(Instant.parse("2026-11-30T08:00:00Z")) ? unknownAt(s.hourStart()) : s);

        PnlSeries series = PnlSeriesAssembler.assemble(Period.D1, now, snapshots, Optional.of(first), true);

        assertThat(valueAt(series, "2026-11-30T04:00:00Z")).isEqualTo(new Unknown(UnknownReason.BEFORE_HISTORY));
        assertThat(valueAt(series, "2026-11-30T05:00:00Z")).isEqualTo(new Known(new BigDecimal("2.500000")));
        assertThat(valueAt(series, "2026-11-30T07:00:00Z")).isEqualTo(new Unknown(UnknownReason.NOT_RECORDED));
        assertThat(valueAt(series, "2026-11-30T08:00:00Z")).isEqualTo(new Unknown(UnknownReason.PRICE_UNKNOWN));
        assertThat(valueAt(series, "2026-11-30T10:00:00Z")).isEqualTo(new Known(new BigDecimal("2.500000")));
    }

    @Test
    void aBlockOfFourHoursIsKnownOnlyWithEveryClosedHourKnownAndWorthTheLast() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");
        Instant first = Instant.parse("2026-11-30T00:00:00Z");
        List<PnlSnapshot> snapshots = List.of(
                knownAt("2026-11-30T00:00:00Z", "1.000000"),
                knownAt("2026-11-30T01:00:00Z", "2.000000"),
                knownAt("2026-11-30T02:00:00Z", "3.000000"),
                knownAt("2026-11-30T03:00:00Z", "4.250000"),
                knownAt("2026-11-30T04:00:00Z", "5.000000"),
                knownAt("2026-11-30T06:00:00Z", "6.000000"));

        PnlSeries series = PnlSeriesAssembler.assemble(Period.D30, now, snapshots, Optional.of(first), true);

        assertThat(valueAt(series, "2026-11-30T00:00:00Z")).isEqualTo(new Known(new BigDecimal("4.250000")));
        assertThat(valueAt(series, "2026-11-30T04:00:00Z"))
                .as("the 05:00 has no snapshot")
                .isEqualTo(new Unknown(UnknownReason.NOT_RECORDED));
        assertThat(valueAt(series, "2026-11-29T20:00:00Z")).isEqualTo(new Unknown(UnknownReason.BEFORE_HISTORY));
    }

    @Test
    void anUnknownBlockTakesTheReasonOfItsFirstUnknownHour() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");
        Instant first = Instant.parse("2026-11-30T00:00:00Z");
        List<PnlSnapshot> snapshots = List.of(
                knownAt("2026-11-30T00:00:00Z", "1.000000"),
                unknownAt(Instant.parse("2026-11-30T01:00:00Z")),
                knownAt("2026-11-30T03:00:00Z", "1.000000"));

        PnlSeries series = PnlSeriesAssembler.assemble(Period.D30, now, snapshots, Optional.of(first), true);

        assertThat(valueAt(series, "2026-11-30T00:00:00Z"))
                .as("01:00 PRICE_UNKNOWN comes before 02:00 NOT_RECORDED")
                .isEqualTo(new Unknown(UnknownReason.PRICE_UNKNOWN));
    }

    @Test
    void theCurrentBlockUsesOnlyTheClosedHours() {
        Instant first = Instant.parse("2026-11-30T00:00:00Z");
        List<PnlSnapshot> snapshots = List.of(
                knownAt("2026-11-30T04:00:00Z", "7.000000"),
                knownAt("2026-11-30T05:00:00Z", "8.000000"),
                unknownAt(Instant.parse("2026-11-30T06:00:00Z")));
        List<PnlSnapshot> withFirst = new ArrayList<>(snapshots);
        withFirst.add(knownAt("2026-11-30T00:00:00Z", "1.000000"));

        PnlSeries at0610 = PnlSeriesAssembler.assemble(
                Period.D30, Instant.parse("2026-11-30T06:10:00Z"), withFirst, Optional.of(first), true);
        PnlSeries at0620 = PnlSeriesAssembler.assemble(
                Period.D30, Instant.parse("2026-11-30T06:20:00Z"), withFirst, Optional.of(first), true);

        assertThat(at0610.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T04:00:00Z"));
        assertThat(at0610.points().getLast().value())
                .as("04 and 05 h, both known: the 05 h")
                .isEqualTo(new Known(new BigDecimal("8.000000")));
        assertThat(at0620.points().getLast().value())
                .as("04, 05 and 06 h: the 06 h is unknown")
                .isEqualTo(new Unknown(UnknownReason.PRICE_UNKNOWN));
        assertThat(at0620.points()).hasSize(180);
    }

    @Test
    void atTenPastMidnightTheLastBlockIsTheOneOfTwentyHoursAndNeverEmpty() {
        Instant first = Instant.parse("2026-11-29T00:00:00Z");
        List<PnlSnapshot> snapshots = hourly(first, Instant.parse("2026-11-30T00:00:00Z"), "3.000000");

        PnlSeries at0010 = PnlSeriesAssembler.assemble(
                Period.D30, Instant.parse("2026-11-30T00:10:00Z"), snapshots, Optional.of(first), true);
        PnlSeries at0020 = PnlSeriesAssembler.assemble(
                Period.D30, Instant.parse("2026-11-30T00:20:00Z"), snapshots, Optional.of(first), true);

        assertThat(at0010.points().getLast().at()).isEqualTo(Instant.parse("2026-11-29T20:00:00Z"));
        assertThat(at0010.points().getLast().value()).isEqualTo(new Known(new BigDecimal("3.000000")));
        assertThat(at0020.points().getLast().at()).isEqualTo(Instant.parse("2026-11-30T00:00:00Z"));
        assertThat(at0020.points().getLast().value())
                .as("only the 00 h is closed in the block of 00 h")
                .isEqualTo(new Known(new BigDecimal("3.000000")));
        assertThat(at0010.points()).hasSize(180);
    }

    @Test
    void withoutAnySnapshotEveryPointIsBeforeHistoryAndTheFirstSnapshotIsAbsent() {
        PnlSeries series = PnlSeriesAssembler.assemble(
                Period.D1, Instant.parse("2026-11-30T10:30:00Z"), List.of(), Optional.empty(), true);

        assertThat(series.firstSnapshotAt()).isEmpty();
        assertThat(series.points())
                .allSatisfy(point -> assertThat(point.value()).isEqualTo(new Unknown(UnknownReason.BEFORE_HISTORY)));
    }

    @Test
    void theAmountsAreTheExactDecimalsOfTheSnapshots() {
        Instant now = Instant.parse("2026-11-30T10:30:00Z");
        Instant first = Instant.parse("2026-11-30T09:00:00Z");
        List<PnlSnapshot> snapshots =
                List.of(knownAt("2026-11-30T09:00:00Z", "-12.340000"), knownAt("2026-11-30T10:00:00Z", "0.000001"));

        PnlSeries series = PnlSeriesAssembler.assemble(Period.D1, now, snapshots, Optional.of(first), true);

        assertThat(((Known) valueAt(series, "2026-11-30T09:00:00Z")).amount().toPlainString())
                .isEqualTo("-12.340000");
        assertThat(((Known) valueAt(series, "2026-11-30T10:00:00Z")).amount().toPlainString())
                .isEqualTo("0.000001");
    }

    @Test
    void thePeriodIsOneOfThreeExactValuesAndTheRangeToReadEndsAtTheLastClosedHour() {
        assertThat(Period.parse("1D")).contains(Period.D1);
        assertThat(Period.parse("7D")).contains(Period.D7);
        assertThat(Period.parse("30D")).contains(Period.D30);
        assertThat(Period.parse("1d")).isEmpty();
        assertThat(Period.parse("2D")).isEmpty();
        assertThat(Period.parse(" 1D")).isEmpty();
        assertThat(Period.parse("")).isEmpty();
        assertThat(Period.parse(null)).isEmpty();
        assertThat(Period.D30.wire()).isEqualTo("30D");

        PnlSeriesAssembler.Range range = PnlSeriesAssembler.range(Period.D30, Instant.parse("2026-11-30T10:30:00Z"));

        assertThat(range.to()).isEqualTo(Instant.parse("2026-11-30T10:00:00Z"));
        assertThat(range.from()).isEqualTo(Instant.parse("2026-11-30T08:00:00Z").minus(Duration.ofHours(4 * 179)));
    }

    // ----- helpers

    private static SeriesValue valueAt(PnlSeries series, String at) {
        Instant instant = Instant.parse(at);
        return series.points().stream()
                .filter(point -> point.at().equals(instant))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no point at " + at))
                .value();
    }

    private static List<PnlSnapshot> hourly(Instant from, Instant to, String amount) {
        List<PnlSnapshot> snapshots = new ArrayList<>();
        for (Instant hour = from; !hour.isAfter(to); hour = hour.plus(Duration.ofHours(1))) {
            snapshots.add(new PnlSnapshot(
                    TENANT, USER, hour, new Known(new BigDecimal(amount)), hour.plus(Duration.ofMinutes(5))));
        }
        return snapshots;
    }

    private static PnlSnapshot knownAt(String hour, String amount) {
        Instant at = Instant.parse(hour);
        return new PnlSnapshot(TENANT, USER, at, new Known(new BigDecimal(amount)), at.plus(Duration.ofMinutes(5)));
    }

    private static PnlSnapshot unknownAt(Instant hour) {
        return new PnlSnapshot(
                TENANT, USER, hour, new Unknown(UnknownReason.PRICE_UNKNOWN), hour.plus(Duration.ofMinutes(15)));
    }
}
