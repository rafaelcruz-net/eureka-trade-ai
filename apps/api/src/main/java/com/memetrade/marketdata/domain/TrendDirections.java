package com.memetrade.marketdata.domain;

import com.memetrade.marketdata.api.TrendDirection;
import com.memetrade.marketdata.api.TrendPoint;
import java.math.BigDecimal;
import java.util.List;

/**
 * 261211-canvas-charts U2, MarketPriceHistory (BR2.2, BR2.3; NFR2.2): THE direction rule of a price series, the only
 * copy, reused by the price series of the token detail (U3). It compares the first and the last point without a
 * division, in exact decimal:
 *
 * <ul>
 *   <li>fewer than two points, or a first price not positive: {@code INSUFFICIENT};
 *   <li>{@code |last - first| x 100 < first}: {@code FLAT} (below 1%);
 *   <li>otherwise {@code UP} when the last is above the first, {@code DOWN} when below (from exactly 1%).
 * </ul>
 */
public final class TrendDirections {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private TrendDirections() {}

    /** The direction from {@code first} to {@code last}. */
    public static TrendDirection of(BigDecimal first, BigDecimal last) {
        if (first.signum() <= 0) {
            return TrendDirection.INSUFFICIENT;
        }
        BigDecimal moved = last.subtract(first);
        if (moved.abs().multiply(HUNDRED).compareTo(first) < 0) {
            return TrendDirection.FLAT;
        }
        return moved.signum() > 0 ? TrendDirection.UP : TrendDirection.DOWN;
    }

    /** The direction of a series in ascending order: its first and its last point. */
    public static TrendDirection of(List<TrendPoint> points) {
        if (points.size() < 2) {
            return TrendDirection.INSUFFICIENT;
        }
        return of(points.getFirst().price(), points.getLast().price());
    }
}
