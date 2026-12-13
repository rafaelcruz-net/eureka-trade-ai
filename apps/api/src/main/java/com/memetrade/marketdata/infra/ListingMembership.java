package com.memetrade.marketdata.infra;

import java.time.Duration;

/**
 * 261211-canvas-charts U3 (BR1.4; performance-design.md "Tokens da hora"): THE predicate of membership of the scanner
 * list, shared by the list query ({@link JdbcMarketListingQuery}) and the write of the hourly price
 * ({@link JdbcHourlyPriceStore}), never copied. A token {@code t} is in the list when a source that is enabled and not
 * FAILED observed it since {@code :since} ({@code now - }{@link #WINDOW}), without the filters of the person.
 *
 * <p>The SQL needs a CTE named {@code live} with {@link #LIVE_SOURCES}, the alias {@code t} for the table {@code token}
 * and the parameter {@code :since}.
 */
final class ListingMembership {

    /** BR1.3 of the scanner: the window of the observations that keep a token in the list. */
    static final Duration WINDOW = JdbcMarketDataQuery.HISTORY;

    /** The body of the CTE {@code live}: the sources that are enabled and not FAILED. */
    static final String LIVE_SOURCES = "select source_id from data_source where enabled and status <> 'FAILED'";

    private ListingMembership() {}

    /**
     * The condition on {@code t}, with {@code sourceFilter} (empty, or a clause on {@code r} that starts with
     * {@code " and "}) inside the subquery.
     */
    static String observedRecently(String sourceFilter) {
        return "exists (select 1 from market_observation r join live l on l.source_id = r.source_id"
                + " where r.chain = t.chain and r.mint = t.mint and r.observed_at >= :since" + sourceFilter + ")";
    }
}
