package com.memetrade.marketdata.domain;

import com.memetrade.marketdata.api.PriceSeriesPoint;
import com.memetrade.marketdata.api.PriceSeriesValue;
import com.memetrade.marketdata.api.PriceSeriesValue.Reason;
import com.memetrade.marketdata.api.PriceSeriesView;
import com.memetrade.marketdata.api.PriceWindow;
import com.memetrade.marketdata.api.TrendDirection;
import com.memetrade.marketdata.api.TrendPoint;
import com.memetrade.marketdata.domain.HourlyPriceRules.PriceSample;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 261211-canvas-charts U3, MarketPriceHistory (BR3.1 to BR3.7): the price series of one token by window, a pure function
 * of the rows read and the single instant of the read (never {@code now()} here).
 *
 * <ul>
 *   <li><b>1h and 4h</b>: 12 or 48 buckets of 5 minutes ending at the last closed bucket, {@code floor5(now) - 5 min};
 *       each bucket is the last valid sample in it ({@link HourlyPriceRules#latestValid}), {@code NO_SAMPLE} without
 *       one, and {@code BEFORE_HISTORY} before the bucket of the oldest valid sample of the token still kept.
 *   <li><b>1D</b>: the 24 hours ending at {@code L}, the latest hour of the hourly table (of every token), or at the last
 *       writable hour when the table is empty; a KNOWN row is its price, an UNKNOWN row is {@code NO_SAMPLE}, a missing
 *       hour is {@code BEFORE_HISTORY} before the first point of the token (of any status) and {@code NOT_RECORDED} from
 *       it on.
 *   <li>{@code firstPointAt} is the {@code at} of the first KNOWN point; the direction is {@link TrendDirections} over
 *       the first and the last KNOWN point ({@code INSUFFICIENT} with fewer than two), never a second copy of the rule.
 * </ul>
 */
public final class PriceSeriesAssembler {

    private static final Duration FIVE_MINUTES = Duration.ofMinutes(5);
    private static final Duration HOUR = Duration.ofHours(1);

    /** One row of the hourly table of the token: the price of a KNOWN point, empty for an UNKNOWN one. */
    public record HourRow(Instant hourStart, Optional<BigDecimal> price) {
        public HourRow {
            Objects.requireNonNull(hourStart, "hourStart");
            Objects.requireNonNull(price, "price");
        }
    }

    private PriceSeriesAssembler() {}

    /** The start of the last closed 5-minute bucket at {@code now}: {@code floor5(now) - 5 min}. */
    public static Instant lastClosedBucket(Instant now) {
        long seconds = now.getEpochSecond();
        return Instant.ofEpochSecond(seconds - Math.floorMod(seconds, FIVE_MINUTES.toSeconds()))
                .minus(FIVE_MINUTES);
    }

    /** The start of the first 5-minute bucket of {@code window} (1h or 4h) at {@code now}. */
    public static Instant firstBucket(PriceWindow window, Instant now) {
        return lastClosedBucket(now).minus(FIVE_MINUTES.multipliedBy(window.points() - 1L));
    }

    /**
     * BR3.2, BR3.3: the series of 1h or 4h from the valid samples of the token (of the sources enabled at the read) and
     * the {@code observedAt} of its oldest valid sample still kept, empty when it has none.
     */
    public static PriceSeriesView fiveMinute(
            PriceWindow window, Instant now, List<PriceSample> samples, Optional<Instant> oldestSample) {
        if (window == PriceWindow.D1) {
            throw new IllegalArgumentException("The 1D series comes from the hourly table");
        }
        Set<String> sources = samples.stream().map(PriceSample::sourceId).collect(Collectors.toSet());
        Optional<Instant> historyStart = oldestSample.map(PriceSeriesAssembler::bucketOf);
        List<PriceSeriesPoint> points = new ArrayList<>(window.points());
        Instant bucket = firstBucket(window, now);
        for (int index = 0; index < window.points(); index++) {
            points.add(new PriceSeriesPoint(bucket, fiveMinuteValue(bucket, samples, sources, historyStart)));
            bucket = bucket.plus(FIVE_MINUTES);
        }
        return view(window, points);
    }

    /**
     * BR3.4: the series of 1D from the latest hour of the table, the rows of the token in the window and the start of
     * the first point of the token (of any status), empty when it has none.
     */
    public static PriceSeriesView hourly(
            Instant now, Optional<Instant> latestHour, List<HourRow> rows, Optional<Instant> firstPoint) {
        Instant last = latestHour.orElseGet(() -> HourlyPriceRules.lastWritableHour(now));
        Map<Instant, HourRow> byHour = new HashMap<>();
        rows.forEach(row -> byHour.put(row.hourStart(), row));
        List<PriceSeriesPoint> points = new ArrayList<>(PriceWindow.D1.points());
        Instant hour = last.minus(HOUR.multipliedBy(PriceWindow.D1.points() - 1L));
        for (int index = 0; index < PriceWindow.D1.points(); index++) {
            points.add(new PriceSeriesPoint(hour, hourlyValue(hour, byHour.get(hour), firstPoint)));
            hour = hour.plus(HOUR);
        }
        return view(PriceWindow.D1, points);
    }

    private static PriceSeriesValue fiveMinuteValue(
            Instant bucket, List<PriceSample> samples, Set<String> sources, Optional<Instant> historyStart) {
        if (historyStart.isEmpty() || bucket.isBefore(historyStart.get())) {
            return new PriceSeriesValue.Unknown(Reason.BEFORE_HISTORY);
        }
        return HourlyPriceRules.latestValid(samples, bucket, bucket.plus(FIVE_MINUTES), sources)
                .<PriceSeriesValue>map(chosen -> new PriceSeriesValue.Known(chosen.value()))
                .orElseGet(() -> new PriceSeriesValue.Unknown(Reason.NO_SAMPLE));
    }

    private static PriceSeriesValue hourlyValue(Instant hour, HourRow row, Optional<Instant> firstPoint) {
        if (row != null) {
            return row.price()
                    .<PriceSeriesValue>map(PriceSeriesValue.Known::new)
                    .orElseGet(() -> new PriceSeriesValue.Unknown(Reason.NO_SAMPLE));
        }
        if (firstPoint.isEmpty() || hour.isBefore(firstPoint.get())) {
            return new PriceSeriesValue.Unknown(Reason.BEFORE_HISTORY);
        }
        return new PriceSeriesValue.Unknown(Reason.NOT_RECORDED);
    }

    private static PriceSeriesView view(PriceWindow window, List<PriceSeriesPoint> points) {
        List<TrendPoint> known = new ArrayList<>();
        for (PriceSeriesPoint point : points) {
            if (point.value() instanceof PriceSeriesValue.Known value) {
                known.add(new TrendPoint(point.at(), value.price()));
            }
        }
        Optional<Instant> firstPointAt = known.isEmpty()
                ? Optional.empty()
                : Optional.of(known.getFirst().at());
        TrendDirection direction = TrendDirections.of(known);
        return new PriceSeriesView(window, firstPointAt, direction, points);
    }

    private static Instant bucketOf(Instant instant) {
        long seconds = instant.getEpochSecond();
        return Instant.ofEpochSecond(seconds - Math.floorMod(seconds, FIVE_MINUTES.toSeconds()));
    }
}
