package com.memetrade.marketdata.api;

import java.util.List;
import java.util.Objects;

/**
 * 261211-canvas-charts U2, C6 (BR2.1, BR2.2, BR3.2): the trend of the last 24 hours of a token, at most 24 points in
 * ascending order, only the hours with a valid sample. A token without samples (or unknown) has no point and
 * {@link TrendDirection#INSUFFICIENT}.
 */
public record TokenTrendView(TokenId token, TrendDirection direction, List<TrendPoint> points) {

    public static final int MAX_POINTS = 24;

    public TokenTrendView {
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(direction, "direction");
        points = List.copyOf(points);
        if (points.size() > MAX_POINTS) {
            throw new IllegalArgumentException("a trend has at most " + MAX_POINTS + " points");
        }
    }
}
