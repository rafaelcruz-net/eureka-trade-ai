package com.memetrade.marketdata.infra;

import com.memetrade.marketdata.api.CurrentPrice;
import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.PriceChangeReason;
import com.memetrade.marketdata.api.PriceHistoryQuery;
import com.memetrade.marketdata.api.PriceHistoryUnavailableException;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.marketdata.domain.PriceChangeCalculator;
import com.memetrade.marketdata.domain.PriceChangeCalculator.ReferenceSample;
import com.memetrade.marketdata.domain.TrendAssembler;
import com.memetrade.marketdata.domain.TrendAssembler.TrendSample;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261211-canvas-charts U2, C6 ({@link PriceHistoryQuery}) over {@code observation_sample}: one query per read, on the
 * index {@code observation_sample_lookup_idx} ({@code chain, mint, field, observed_at}), in a transaction of its own,
 * read only. The rows go to the pure domain ({@link PriceChangeCalculator}, {@link TrendAssembler}), which returns the
 * values. Only PRICE samples KNOWN of a source enabled now count; the current FAILED state of a source does not drop
 * the samples it stored before (BR1.1), unlike the price window of {@code JdbcMarketDataQuery}.
 *
 * <ul>
 *   <li>24 h change (NFR1.8): one query per scanner page, only for the tokens with a usable current price, the oldest
 *       sample of each source between {@code now - 24 h} and {@code now - 23 h 50 min}; no deadline, like the list.
 *   <li>Trend (NFR1.6, NFR1.12): one query for up to 100 tokens, the last sample of each UTC hour chosen in the
 *       database (at most 2 400 rows), with {@code set local statement_timeout} of
 *       {@code memetrade.marketdata.trend-read-timeout}; the deadline (SQLState {@code 57014}) or any other failure
 *       becomes {@link PriceHistoryUnavailableException}, never an unknown value, and is never retried here.
 * </ul>
 *
 * The tokens go as parameters, never concatenated; only the deadline in milliseconds, a number checked at start-up,
 * enters the text of {@code set local}.
 */
@Repository
public class JdbcPriceHistoryQuery implements PriceHistoryQuery {

    /** The oldest sample of each source in the window of the reference, per token of the page. */
    public static final String CHANGE_SQL = """
            select distinct on (x.chain, x.mint, x.source_id) x.chain, x.mint, x.source_id, x.observed_at, x.value
            from observation_sample x
            join data_source s on s.source_id = x.source_id and s.enabled
            where x.chain = any(string_to_array(:chains, ','))
              and x.mint = any(string_to_array(:mints, ','))
              and x.field = 'PRICE' and x.status = 'KNOWN'
              and x.observed_at between :from and :to
            order by x.chain, x.mint, x.source_id, x.observed_at""";

    /** The last sample of each UTC hour of each token, the smallest source on a tie of the instant. */
    public static final String TREND_SQL = """
            select distinct on (x.chain, x.mint, date_trunc('hour', x.observed_at at time zone 'UTC'))
                   x.chain, x.mint, x.source_id, x.observed_at, x.value
            from observation_sample x
            join data_source s on s.source_id = x.source_id and s.enabled
            where x.chain = any(string_to_array(:chains, ','))
              and x.mint = any(string_to_array(:mints, ','))
              and x.field = 'PRICE' and x.status = 'KNOWN'
              and x.observed_at >= :from and x.observed_at <= :now
            order by x.chain, x.mint, date_trunc('hour', x.observed_at at time zone 'UTC'), x.observed_at desc,
                     x.source_id""";

    private final JdbcClient jdbc;
    private final TransactionTemplate reads;
    private final long trendTimeoutMillis;

    public JdbcPriceHistoryQuery(
            JdbcClient jdbc, PlatformTransactionManager manager, PriceHistoryProperties properties) {
        this.jdbc = jdbc;
        this.trendTimeoutMillis = Math.max(1, properties.trendReadTimeout().toMillis());
        this.reads = new TransactionTemplate(manager);
        this.reads.setReadOnly(true);
        this.reads.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.reads.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public Map<TokenId, PriceChange> change24h(Map<TokenId, CurrentPrice> currentPrices, Instant now) {
        Map<TokenId, PriceChange> changes = new LinkedHashMap<>();
        List<TokenId> priced = currentPrices.entrySet().stream()
                .filter(entry -> entry.getValue().usable())
                .map(Map.Entry::getKey)
                .toList();
        Map<TokenId, List<ReferenceSample>> samples = priced.isEmpty() ? Map.of() : references(priced, now);
        currentPrices.forEach((token, current) -> changes.put(
                token,
                current.usable()
                        ? PriceChangeCalculator.change(current, samples.getOrDefault(token, List.of()), now)
                        : new PriceChange.Unknown(PriceChangeReason.NO_CURRENT_PRICE)));
        return changes;
    }

    @Override
    public List<TokenTrendView> trends(List<TokenId> tokens, Instant now) {
        List<TokenId> distinct = List.copyOf(new LinkedHashSet<>(tokens));
        if (distinct.size() > MAX_TREND_TOKENS) {
            throw new IllegalArgumentException("at most " + MAX_TREND_TOKENS + " tokens per read of the trend");
        }
        if (distinct.isEmpty()) {
            return List.of();
        }
        List<TrendSample> samples;
        try {
            samples = reads.execute(status -> {
                jdbc.sql("set local statement_timeout = " + trendTimeoutMillis).update();
                List<TrendSample> rows = new ArrayList<>();
                keys(jdbc.sql(TREND_SQL), distinct)
                        .param("from", Timestamp.from(TrendAssembler.firstHourStart(now)))
                        .param("now", Timestamp.from(now))
                        .query(rs -> {
                            rows.add(new TrendSample(
                                    new TokenId(rs.getString("chain"), rs.getString("mint")),
                                    rs.getString("source_id"),
                                    rs.getTimestamp("observed_at").toInstant(),
                                    rs.getBigDecimal("value")));
                        });
                return rows;
            });
        } catch (DataAccessException | org.springframework.transaction.TransactionException failure) {
            throw new PriceHistoryUnavailableException(reasonOf(failure), failure);
        }
        return TrendAssembler.assemble(distinct, samples == null ? List.of() : samples, now);
    }

    private Map<TokenId, List<ReferenceSample>> references(List<TokenId> tokens, Instant now) {
        try {
            Map<TokenId, List<ReferenceSample>> found = reads.execute(status -> {
                Map<TokenId, List<ReferenceSample>> rows = new HashMap<>();
                keys(jdbc.sql(CHANGE_SQL), tokens)
                        .param("from", Timestamp.from(PriceChangeCalculator.windowStart(now)))
                        .param("to", Timestamp.from(PriceChangeCalculator.windowEnd(now)))
                        .query(rs -> {
                            rows.computeIfAbsent(
                                            new TokenId(rs.getString("chain"), rs.getString("mint")),
                                            ignored -> new ArrayList<>())
                                    .add(new ReferenceSample(
                                            rs.getString("source_id"),
                                            rs.getTimestamp("observed_at").toInstant(),
                                            rs.getBigDecimal("value")));
                        });
                return rows;
            });
            return found == null ? Map.of() : found;
        } catch (DataAccessException | org.springframework.transaction.TransactionException failure) {
            throw new PriceHistoryUnavailableException(reasonOf(failure), failure);
        }
    }

    /** Chains and mints never contain a comma (identifiers and Base58), so they travel as two joined lists. */
    private static JdbcClient.StatementSpec keys(JdbcClient.StatementSpec statement, Collection<TokenId> tokens) {
        return statement
                .param(
                        "chains",
                        String.join(
                                ",",
                                tokens.stream().map(TokenId::chain).distinct().toList()))
                .param(
                        "mints",
                        String.join(",", tokens.stream().map(TokenId::mint).toList()));
    }

    static PriceHistoryUnavailableException.Reason reasonOf(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof java.sql.SQLException sql && "57014".equals(sql.getSQLState())) {
                return PriceHistoryUnavailableException.Reason.TIMEOUT;
            }
        }
        return PriceHistoryUnavailableException.Reason.DATABASE;
    }
}
