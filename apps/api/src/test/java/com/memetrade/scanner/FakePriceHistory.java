package com.memetrade.scanner;

import com.memetrade.marketdata.api.CurrentPrice;
import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.PriceChangeReason;
import com.memetrade.marketdata.api.PriceHistoryQuery;
import com.memetrade.marketdata.api.PriceHistoryUnavailableException;
import com.memetrade.marketdata.api.PriceSeriesView;
import com.memetrade.marketdata.api.PriceWindow;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.marketdata.api.TrendDirection;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 261211-canvas-charts U2: test double of {@link PriceHistoryQuery} that records every call and answers the configured
 * changes and trends (a token not configured is {@code NO_REFERENCE} or has no point). Not a reimplementation of the
 * rules (PriceChangeCalculatorTest, TrendAssemblerTest) nor of the SQL (JdbcPriceHistoryQueryIT).
 */
public final class FakePriceHistory implements PriceHistoryQuery {

    public final List<Map<TokenId, CurrentPrice>> changeCalls = new ArrayList<>();
    public final List<Instant> changeInstants = new ArrayList<>();
    public final List<List<TokenId>> trendCalls = new ArrayList<>();
    public final Map<TokenId, PriceChange> changes = new HashMap<>();
    public final Map<TokenId, TokenTrendView> trends = new HashMap<>();
    public boolean failing;

    @Override
    public Map<TokenId, PriceChange> change24h(Map<TokenId, CurrentPrice> currentPrices, Instant now) {
        changeCalls.add(Map.copyOf(currentPrices));
        changeInstants.add(now);
        if (failing) {
            throw new PriceHistoryUnavailableException(
                    PriceHistoryUnavailableException.Reason.DATABASE, new IllegalStateException("test"));
        }
        Map<TokenId, PriceChange> answer = new LinkedHashMap<>();
        currentPrices.forEach((token, current) -> answer.put(
                token,
                !current.usable()
                        ? new PriceChange.Unknown(PriceChangeReason.NO_CURRENT_PRICE)
                        : changes.getOrDefault(token, new PriceChange.Unknown(PriceChangeReason.NO_REFERENCE))));
        return answer;
    }

    /** 261211-canvas-charts U3: the configured series of each token and window; a token not configured has none. */
    public final Map<String, PriceSeriesView> series = new HashMap<>();

    public final List<Instant> seriesInstants = new ArrayList<>();

    @Override
    public Optional<PriceSeriesView> series(TokenId token, PriceWindow window, Instant now) {
        seriesInstants.add(now);
        if (failing) {
            throw new PriceHistoryUnavailableException(
                    PriceHistoryUnavailableException.Reason.TIMEOUT, new IllegalStateException("test"));
        }
        return Optional.ofNullable(series.get(token.mint() + "|" + window.wire()));
    }

    @Override
    public List<TokenTrendView> trends(List<TokenId> tokens, Instant now) {
        trendCalls.add(List.copyOf(tokens));
        if (failing) {
            throw new PriceHistoryUnavailableException(
                    PriceHistoryUnavailableException.Reason.TIMEOUT, new IllegalStateException("test"));
        }
        return tokens.stream()
                .map(token ->
                        trends.getOrDefault(token, new TokenTrendView(token, TrendDirection.INSUFFICIENT, List.of())))
                .toList();
    }
}
