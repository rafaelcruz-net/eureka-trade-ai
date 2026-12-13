package com.memetrade.marketdata.domain;

import com.memetrade.marketdata.api.PriceSeriesValue;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 261211-canvas-charts U3, MarketPriceHistory (BR1.1 to BR1.5, BR2.1; NFR7.7): the pure rules of the hourly price, a
 * function of the samples, the instants and the sources given (never {@code now()} here).
 *
 * <ul>
 *   <li>A valid sample is a KNOWN PRICE sample of an enabled source; the point of an hour (and of a 5-minute bucket of
 *       the series) is the valid sample with the greatest {@code observedAt} in {@code [from, until)}, the smallest
 *       source on a tie; without one it is {@code UNKNOWN(NO_SAMPLE)}, never a zero nor the price of the hour before.
 *   <li>With {@code C} the current UTC hour and {@code L} the latest hour of the table, the writable hours go from
 *       {@code max(L + 1 h, C - 23 h)} (or {@code C - 23 h} with an empty table) up to the last hour {@code H} with
 *       {@code H + 1 h 5 min <= now}, oldest first; an hour that left the range is never written.
 *   <li>The purge deletes the points with {@code hourStart < now - 7 days}, a strict comparison.
 * </ul>
 */
public final class HourlyPriceRules {

    /** BR1.5: an hour is writable only from 1 hour and 5 minutes after its start (the collection wrote it by then). */
    public static final Duration WRITABLE_AFTER = Duration.ofHours(1).plusMinutes(5);

    /** BR1.5: the oldest hour a pass writes, {@code C - 23 h}; its samples are all still kept (24 h retention). */
    public static final int RECOVERY_HOURS = 23;

    /** BR2.1: the points older than 7 days are purged. */
    public static final Duration RETENTION = Duration.ofDays(7);

    private static final Duration HOUR = Duration.ofHours(1);

    /** A KNOWN PRICE sample of one source, as read from the 5-minute samples. */
    public record PriceSample(String sourceId, Instant observedAt, BigDecimal value) {
        public PriceSample {
            Objects.requireNonNull(sourceId, "sourceId");
            Objects.requireNonNull(observedAt, "observedAt");
            Objects.requireNonNull(value, "value");
        }
    }

    private HourlyPriceRules() {}

    /** BR1.2, BR1.3: the point of the hour starting at {@code hourStart}. */
    public static PriceSeriesValue point(Instant hourStart, Collection<PriceSample> samples, Set<String> enabled) {
        return latestValid(samples, hourStart, hourStart.plus(HOUR), enabled)
                .<PriceSeriesValue>map(chosen -> new PriceSeriesValue.Known(chosen.value()))
                .orElseGet(() -> new PriceSeriesValue.Unknown(PriceSeriesValue.Reason.NO_SAMPLE));
    }

    /**
     * BR1.1, BR1.2, BR3.3: the valid sample with the greatest {@code observedAt} in {@code [from, until)} among the
     * {@code enabled} sources, the smallest source id on a tie of the instant; empty without one.
     */
    public static Optional<PriceSample> latestValid(
            Collection<PriceSample> samples, Instant from, Instant until, Set<String> enabled) {
        PriceSample chosen = null;
        for (PriceSample sample : samples) {
            Instant at = sample.observedAt();
            if (at.isBefore(from) || !at.isBefore(until) || !enabled.contains(sample.sourceId())) {
                continue;
            }
            if (chosen == null || later(sample, chosen)) {
                chosen = sample;
            }
        }
        return Optional.ofNullable(chosen);
    }

    /** BR1.5: the hours a pass at {@code now} writes, oldest first; empty when none is writable. */
    public static List<Instant> writableHours(Instant now, Optional<Instant> latestHour) {
        Instant oldest = now.truncatedTo(ChronoUnit.HOURS).minus(Duration.ofHours(RECOVERY_HOURS));
        Instant first = latestHour
                .map(latest -> latest.plus(HOUR))
                .filter(next -> next.isAfter(oldest))
                .orElse(oldest);
        Instant last = lastWritableHour(now);
        List<Instant> hours = new ArrayList<>();
        for (Instant hour = first; !hour.isAfter(last); hour = hour.plus(HOUR)) {
            hours.add(hour);
        }
        return hours;
    }

    /** BR1.5, BR3.4: the last hour {@code H} with {@code H + 1 h 5 min <= now}. */
    public static Instant lastWritableHour(Instant now) {
        return now.minus(WRITABLE_AFTER).truncatedTo(ChronoUnit.HOURS);
    }

    /** BR2.1: the points with {@code hourStart} strictly before this instant are purged. */
    public static Instant purgeCutoff(Instant now) {
        return now.minus(RETENTION);
    }

    /** BR2.1: true when the point of {@code hourStart} is purged at {@code now}. */
    public static boolean expired(Instant hourStart, Instant now) {
        return hourStart.isBefore(purgeCutoff(now));
    }

    /** The later sample; on the same instant, the one of the smallest source id. */
    private static boolean later(PriceSample candidate, PriceSample kept) {
        int byTime = candidate.observedAt().compareTo(kept.observedAt());
        if (byTime != 0) {
            return byTime > 0;
        }
        return candidate.sourceId().compareTo(kept.sourceId()) < 0;
    }
}
