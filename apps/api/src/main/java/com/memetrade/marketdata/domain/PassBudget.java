package com.memetrade.marketdata.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * 261211-canvas-charts U3 (NFR7.4, reliability-design.md "Orçamento e folga"): the budget of one pass of the hourly
 * price. No new hour and no new purge batch starts at or after {@code start + 4 minutes}; the remaining work goes to the
 * next pass, in the same order, without marking a failure. The 30 seconds up to the {@code lockAtMostFor} of 4 min 30 s
 * are the slack of the hour or batch already started.
 *
 * @param deadline the first instant at which nothing new starts
 */
public record PassBudget(Instant deadline) {

    /** The budget of a pass. */
    public static final Duration LENGTH = Duration.ofMinutes(4);

    public PassBudget {
        Objects.requireNonNull(deadline, "deadline");
    }

    /** The budget of a pass started at {@code start}. */
    public static PassBudget startingAt(Instant start) {
        return new PassBudget(start.plus(LENGTH));
    }

    /** True when a new hour or batch may start at {@code instant}, read from the injectable clock. */
    public boolean allowsStartAt(Instant instant) {
        return instant.isBefore(deadline);
    }
}
