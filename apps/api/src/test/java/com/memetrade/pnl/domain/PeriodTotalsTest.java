package com.memetrade.pnl.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.pnl.domain.PeriodTotals.Window;
import com.memetrade.pnl.domain.PnlSnapshotTotal.Reason;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 261216-web-canvas-fidelity U3, Step 3 (test BEFORE the code: P&L of the financial core; C2; BR3.1, BR3.2; NFR8.25):
 * the total of a window of the comparison with the previous period, by known results in exact decimal. Each end of a
 * window is the snapshot of the whole UTC hour at or before it (rounded down, the same in both windows); the total is
 * snapshot(end) - snapshot(start). A missing end, an unknown end or a start before the first snapshot of the account is
 * UNKNOWN with its reason, never a zero.
 */
class PeriodTotalsTest {

    private static final Instant NOW = Instant.parse("2026-10-28T12:00:00Z");

    private static final Instant FIRST = Instant.parse("2026-10-20T00:00:00Z");

    @Test
    void aWindowOnWholeHoursIsTheEndSnapshotMinusTheStartSnapshotInExactDecimal() {
        Map<Instant, SeriesValue> snapshots = snapshots(
                "2026-10-28T10:00:00Z", "100.000001",
                "2026-10-28T12:00:00Z", "130.250003");

        PnlSnapshotTotal total = PeriodTotals.total(
                window("2026-10-28T10:00:00Z", "2026-10-28T12:00:00Z"), snapshots, Optional.of(FIRST), NOW);

        assertThat(total).isEqualTo(new PnlSnapshotTotal.Known(new BigDecimal("30.250002")));
    }

    @Test
    void aWindowOffTheWholeHourUsesTheSnapshotOfTheHourBeforeEachEndInBothWindows() {
        Map<Instant, SeriesValue> snapshots = snapshots(
                "2026-10-27T10:00:00Z", "50.000000",
                "2026-10-27T11:00:00Z", "52.500000",
                "2026-10-28T10:00:00Z", "60.000000",
                "2026-10-28T11:00:00Z", "61.000000");
        Window current = window("2026-10-28T10:30:00Z", "2026-10-28T11:45:00Z");
        Window previous = window("2026-10-27T10:30:00Z", "2026-10-27T11:45:00Z");

        PnlPeriodComparison comparison = PeriodTotals.compare(current, previous, snapshots, Optional.of(FIRST), NOW);

        assertThat(comparison.current()).isEqualTo(new PnlSnapshotTotal.Known(new BigDecimal("1.000000")));
        assertThat(comparison.previous()).isEqualTo(new PnlSnapshotTotal.Known(new BigDecimal("2.500000")));
        assertThat(PeriodTotals.hourOf(Instant.parse("2026-10-28T10:59:59.999Z")))
                .isEqualTo(Instant.parse("2026-10-28T10:00:00Z"));
    }

    @Test
    void theHoursReadAreOnlyTheFourEndsOfTheTwoWindowsRoundedDown() {
        Set<Instant> hours = PeriodTotals.hours(
                window("2026-10-28T00:10:00Z", "2026-10-28T11:59:00Z"),
                window("2026-10-27T00:10:00Z", "2026-10-27T11:59:00Z"));

        assertThat(hours)
                .containsExactlyInAnyOrder(
                        Instant.parse("2026-10-28T00:00:00Z"),
                        Instant.parse("2026-10-28T11:00:00Z"),
                        Instant.parse("2026-10-27T00:00:00Z"),
                        Instant.parse("2026-10-27T11:00:00Z"));
    }

    @Test
    void aMissingSnapshotAtEitherEndIsUnknownMissingSnapshotNeverZero() {
        Map<Instant, SeriesValue> onlyStart = snapshots("2026-10-28T10:00:00Z", "100.000000");
        Map<Instant, SeriesValue> onlyEnd = snapshots("2026-10-28T12:00:00Z", "100.000000");
        Window window = window("2026-10-28T10:00:00Z", "2026-10-28T12:00:00Z");

        assertThat(PeriodTotals.total(window, onlyStart, Optional.of(FIRST), NOW))
                .isEqualTo(new PnlSnapshotTotal.Unknown(Reason.MISSING_SNAPSHOT));
        assertThat(PeriodTotals.total(window, onlyEnd, Optional.of(FIRST), NOW))
                .isEqualTo(new PnlSnapshotTotal.Unknown(Reason.MISSING_SNAPSHOT));
    }

    @Test
    void anUnknownSnapshotAtAnEndIsUnknownUnknownSnapshot() {
        Map<Instant, SeriesValue> snapshots = snapshots("2026-10-28T10:00:00Z", "100.000000");
        snapshots.put(
                Instant.parse("2026-10-28T12:00:00Z"),
                new SeriesValue.Unknown(SeriesValue.UnknownReason.PRICE_UNKNOWN));

        PnlSnapshotTotal total = PeriodTotals.total(
                window("2026-10-28T10:00:00Z", "2026-10-28T12:00:00Z"), snapshots, Optional.of(FIRST), NOW);

        assertThat(total).isEqualTo(new PnlSnapshotTotal.Unknown(Reason.UNKNOWN_SNAPSHOT));
    }

    @Test
    void aStartBeforeTheFirstSnapshotOfTheAccountIsUnknownBeforeHistory() {
        Map<Instant, SeriesValue> snapshots = snapshots(
                "2026-10-28T09:00:00Z", "10.000000",
                "2026-10-28T12:00:00Z", "12.000000");

        PnlSnapshotTotal before = PeriodTotals.total(
                window("2026-10-28T08:00:00Z", "2026-10-28T12:00:00Z"),
                snapshots,
                Optional.of(Instant.parse("2026-10-28T09:00:00Z")),
                NOW);
        PnlSnapshotTotal never = PeriodTotals.total(
                window("2026-10-28T08:00:00Z", "2026-10-28T12:00:00Z"), Map.of(), Optional.empty(), NOW);

        assertThat(before).isEqualTo(new PnlSnapshotTotal.Unknown(Reason.BEFORE_HISTORY));
        assertThat(never).isEqualTo(new PnlSnapshotTotal.Unknown(Reason.BEFORE_HISTORY));
    }

    @Test
    void aStartPurgedAtTheLimitOfThe31DaysIsMissingSnapshotNotBeforeHistory() {
        Instant now = Instant.parse("2026-10-28T12:30:00Z");
        Instant start = now.minus(Duration.ofDays(31));
        Map<Instant, SeriesValue> snapshots = snapshots(
                "2026-09-27T13:00:00Z", "5.000000",
                "2026-09-27T14:00:00Z", "6.000000");

        PnlSnapshotTotal total = PeriodTotals.total(
                new Window(start, start.plus(Duration.ofHours(2))),
                snapshots,
                Optional.of(Instant.parse("2026-09-27T13:00:00Z")),
                now);

        assertThat(PeriodTotals.RETENTION).isEqualTo(Duration.ofDays(31));
        assertThat(total).isEqualTo(new PnlSnapshotTotal.Unknown(Reason.MISSING_SNAPSHOT));
    }

    @Test
    void aNegativeTotalKeepsItsSign() {
        Map<Instant, SeriesValue> snapshots = snapshots(
                "2026-10-28T10:00:00Z", "100.000000",
                "2026-10-28T12:00:00Z", "-12.345678");

        PnlSnapshotTotal total = PeriodTotals.total(
                window("2026-10-28T10:00:00Z", "2026-10-28T12:00:00Z"), snapshots, Optional.of(FIRST), NOW);

        assertThat(total).isEqualTo(new PnlSnapshotTotal.Known(new BigDecimal("-112.345678")));
    }

    /**
     * BR3.4: on a day of a change of the clock the app sends a previous window of "Today" of 23 or 25 hours (midnight of
     * yesterday in the zone of the person to now - 24 h); the server takes the window as it comes.
     */
    @Test
    void theWindowOfTodayOnADayOfAChangeOfTheClockHas23Or25HoursAndUsesItsOwnEnds() {
        ZoneId newYork = ZoneId.of("America/New_York");
        // 2026-03-08 has 23 hours in New York; 2026-11-01 has 25.
        Instant springMidnight =
                LocalDate.parse("2026-03-08").atStartOfDay(newYork).toInstant();
        Instant springNextMidnight =
                LocalDate.parse("2026-03-09").atStartOfDay(newYork).toInstant();
        Instant fallMidnight =
                LocalDate.parse("2026-11-01").atStartOfDay(newYork).toInstant();
        Instant fallNextMidnight =
                LocalDate.parse("2026-11-02").atStartOfDay(newYork).toInstant();
        assertThat(Duration.between(springMidnight, springNextMidnight)).isEqualTo(Duration.ofHours(23));
        assertThat(Duration.between(fallMidnight, fallNextMidnight)).isEqualTo(Duration.ofHours(25));

        Map<Instant, SeriesValue> snapshots = new HashMap<>();
        snapshots.put(springMidnight, known("10.000000"));
        snapshots.put(springNextMidnight, known("13.000000"));
        snapshots.put(fallMidnight, known("20.000000"));
        snapshots.put(fallNextMidnight, known("19.500000"));
        Instant first = springMidnight.minus(Duration.ofDays(1));
        Instant now = fallNextMidnight.plus(Duration.ofHours(1));

        PnlSnapshotTotal spring = PeriodTotals.total(
                new Window(springMidnight, springNextMidnight),
                snapshots,
                Optional.of(first),
                now.minus(Duration.ofDays(200)));
        PnlSnapshotTotal fall =
                PeriodTotals.total(new Window(fallMidnight, fallNextMidnight), snapshots, Optional.of(first), now);

        assertThat(spring).isEqualTo(new PnlSnapshotTotal.Known(new BigDecimal("3.000000")));
        assertThat(fall).isEqualTo(new PnlSnapshotTotal.Known(new BigDecimal("-0.500000")));
    }

    @Test
    void anUnavailableComparisonHasBothTotalsUnknownUnavailable() {
        PnlPeriodComparison comparison = PeriodTotals.unavailable();

        assertThat(comparison.current()).isEqualTo(new PnlSnapshotTotal.Unknown(Reason.UNAVAILABLE));
        assertThat(comparison.previous()).isEqualTo(new PnlSnapshotTotal.Unknown(Reason.UNAVAILABLE));
    }

    private static Window window(String from, String to) {
        return new Window(Instant.parse(from), Instant.parse(to));
    }

    private static SeriesValue known(String amount) {
        return new SeriesValue.Known(new BigDecimal(amount));
    }

    private static Map<Instant, SeriesValue> snapshots(String... hourAndAmount) {
        Map<Instant, SeriesValue> snapshots = new HashMap<>();
        for (int index = 0; index < hourAndAmount.length; index += 2) {
            snapshots.put(Instant.parse(hourAndAmount[index]), known(hourAndAmount[index + 1]));
        }
        return snapshots;
    }
}
