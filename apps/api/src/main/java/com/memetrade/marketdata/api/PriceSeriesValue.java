package com.memetrade.marketdata.api;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 261211-canvas-charts U3, C6 (BR3.3, BR3.4, BR3.7): the value of one bucket of the price series, a sealed type: the
 * exact price of the chosen sample or hourly point, or an explicit unknown with its reason. Never {@code null}, never a
 * zero in place of the unknown.
 */
public sealed interface PriceSeriesValue {

    /** The price of the bucket, the exact value of the sample or of the hourly point, never rounded. */
    record Known(BigDecimal price) implements PriceSeriesValue {
        public Known {
            Objects.requireNonNull(price, "price");
        }
    }

    /** The bucket has no price, for the reason given. */
    record Unknown(Reason reason) implements PriceSeriesValue {
        public Unknown {
            Objects.requireNonNull(reason, "reason");
        }
    }

    /** Why a bucket has no price (C4). */
    enum Reason {
        /** The bucket (or the hour written UNKNOWN) had no valid sample. */
        NO_SAMPLE,
        /** 1D only: an hour without a point from the first point of the token on (lost, never filled). */
        NOT_RECORDED,
        /** Before the oldest valid sample (1h, 4h) or the first hourly point (1D) of the token. */
        BEFORE_HISTORY
    }
}
