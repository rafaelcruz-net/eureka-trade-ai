package com.memetrade.marketdata.api;

import java.util.Objects;

/**
 * 261211-canvas-charts U2, C6 (NFR1.12, NFR2.3): a technical failure of a price history read, the deadline of the
 * trend query (SQLState {@code 57014}) or any other database failure, with the cause chained. It is never turned into
 * an unknown value: the caller answers {@code 503}. The message never carries SQL nor the tokens read.
 */
public class PriceHistoryUnavailableException extends RuntimeException {

    /** The category of the failure, a closed list used as a log field. */
    public enum Reason {
        TIMEOUT,
        DATABASE
    }

    private final Reason reason;

    public PriceHistoryUnavailableException(Reason reason, Throwable cause) {
        super("The price history cannot be read now: " + Objects.requireNonNull(reason, "reason"), cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
