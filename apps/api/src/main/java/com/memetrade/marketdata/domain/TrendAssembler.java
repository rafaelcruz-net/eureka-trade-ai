package com.memetrade.marketdata.domain;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.marketdata.api.TrendPoint;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * 261211-canvas-charts U2, MarketPriceHistory (BR2.1, BR2.2, BR3.2): the trend of the last 24 UTC hours of each token,
 * a pure function of the valid samples read and the instant of the read (never {@code now()} here).
 *
 * <ul>
 *   <li>The hours are the 23 closed UTC hours and the current one: from the start of the current hour minus 23 hours
 *       up to {@code now}.
 *   <li>Each point is the valid sample of the hour with the greatest {@code observedAt} up to {@code now}, among every
 *       valid source; a tie on the instant goes to the smallest source id, like the FieldResolver.
 *   <li>An hour without a valid sample has no point: nothing is invented, never a zero.
 *   <li>The direction comes from {@link TrendDirections}; a token without a point has an empty list and
 *       {@code INSUFFICIENT}. The trends come in the order of the tokens asked.
 * </ul>
 */
public final class TrendAssembler {

    /** How many hours a trend covers: the 23 closed ones and the current one. */
    public static final int HOURS = 24;

    /** A valid PRICE sample of one token and one source (PRICE, KNOWN, of a source enabled now, BR1.1). */
    public record TrendSample(TokenId token, String sourceId, Instant observedAt, BigDecimal value) {
        public TrendSample {
            Objects.requireNonNull(token, "token");
            Objects.requireNonNull(sourceId, "sourceId");
            Objects.requireNonNull(observedAt, "observedAt");
            Objects.requireNonNull(value, "value");
        }
    }

    private TrendAssembler() {}

    /** The start of the first hour of the trend: the start of the current UTC hour minus 23 hours. */
    public static Instant firstHourStart(Instant now) {
        return now.truncatedTo(ChronoUnit.HOURS).minus(Duration.ofHours(HOURS - 1L));
    }

    public static List<TokenTrendView> assemble(List<TokenId> tokens, List<TrendSample> samples, Instant now) {
        Instant first = firstHourStart(now);
        Map<TokenId, TreeMap<Instant, TrendSample>> byToken = new HashMap<>();
        for (TrendSample sample : samples) {
            Instant at = sample.observedAt();
            if (at.isBefore(first) || at.isAfter(now)) {
                continue;
            }
            Instant hour = at.truncatedTo(ChronoUnit.HOURS);
            byToken.computeIfAbsent(sample.token(), ignored -> new TreeMap<>())
                    .merge(hour, sample, TrendAssembler::later);
        }
        Map<TokenId, TokenTrendView> trends = new LinkedHashMap<>();
        for (TokenId token : tokens) {
            if (trends.containsKey(token)) {
                continue;
            }
            List<TrendPoint> points = new ArrayList<>();
            byToken.getOrDefault(token, new TreeMap<>())
                    .values()
                    .forEach(chosen -> points.add(new TrendPoint(chosen.observedAt(), chosen.value())));
            trends.put(token, new TokenTrendView(token, TrendDirections.of(points), points));
        }
        return List.copyOf(trends.values());
    }

    /** The later sample of the same hour; on the same instant, the one of the smallest source id. */
    private static TrendSample later(TrendSample kept, TrendSample candidate) {
        int byTime = candidate.observedAt().compareTo(kept.observedAt());
        if (byTime != 0) {
            return byTime > 0 ? candidate : kept;
        }
        return candidate.sourceId().compareTo(kept.sourceId()) < 0 ? candidate : kept;
    }
}
