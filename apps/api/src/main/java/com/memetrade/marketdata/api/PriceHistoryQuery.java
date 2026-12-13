package com.memetrade.marketdata.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 261211-canvas-charts U2, contract C6: the price history reads of MarketData, computed from the 5-minute samples at
 * the instant of the read, never stored. The scanner uses only this interface, never the sample tables (BR3.4). The U3
 * adds methods to it additively.
 *
 * <p>The change of C6 is additive: {@link #change24h} receives, per token, the current price the scanner line shows
 * (BR1.2) instead of only the token, so MarketData never recomputes it.
 */
public interface PriceHistoryQuery {

    /** At most this many tokens in one read of the trend (C3). */
    int MAX_TREND_TOKENS = 100;

    /**
     * The 24 h change of each token of a scanner page (at most 100), in one read, at the same {@code now} for every
     * token (BR1.1 to BR1.5, NFR2.4). A token whose current price is missing or stale is
     * {@code Unknown(NO_CURRENT_PRICE)} without reading the database.
     *
     * @throws PriceHistoryUnavailableException on a database failure; never an unknown value in its place (NFR2.3)
     */
    Map<TokenId, PriceChange> change24h(Map<TokenId, CurrentPrice> currentPrices, Instant now);

    /**
     * The trend of the last 24 hours of each distinct token (at most {@link #MAX_TREND_TOKENS}), in the order given, in
     * one read at the same {@code now} (BR2.1, BR2.2, BR3.2). An unknown token has no point and
     * {@link TrendDirection#INSUFFICIENT}.
     *
     * @throws PriceHistoryUnavailableException on the deadline of the query or another database failure (NFR1.12)
     */
    List<TokenTrendView> trends(List<TokenId> tokens, Instant now);
}
