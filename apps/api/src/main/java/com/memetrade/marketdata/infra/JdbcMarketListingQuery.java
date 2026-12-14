package com.memetrade.marketdata.infra;

import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketListingQuery;
import com.memetrade.marketdata.api.SourceStatus;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.domain.FieldResolver;
import com.memetrade.marketdata.domain.FieldResolver.SourcedObservation;
import com.memetrade.marketdata.domain.Freshness;
import com.memetrade.marketdata.domain.MarketStore;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * The single list query of performance-design.md (F3), with CTEs:
 *
 * <ol>
 *   <li>tokens observed in the last 24 hours by a source that is enabled and not FAILED (BR1.3, BR1.8);
 *   <li>per token and field, the most recent KNOWN value of those sources ({@code DISTINCT ON}, BR1.2), pivoted;
 *   <li>the stored assessment ({@code risk_assessment}, one row per token); an unavailable or absent indicator is
 *       UNKNOWN for the risk filter and goes last in the risk order (BR2.3);
 *   <li>per active filter "fails with a known value" and "unknown"; the counters {@code total}, {@code excludedByUnknown}
 *       and {@code pendingNewTokens} by aggregation over the whole photo (BR2.2, BR2.6, NFR3.4);
 *   <li>the order of the chosen field with UNKNOWN last and ties broken by mint then chain in byte order (BR2.5), the
 *       page continued after the cursor position by tuple comparison, never OFFSET.
 * </ol>
 *
 * Every value of the request is a bind parameter; the sort column and direction come from closed enums only (NFR6.2).
 * The freshness and divergence of each field are resolved in Java for the page only, in a second query.
 *
 * <p>The query joins the {@code risk_assessment} table of the RiskAssessment module by the decision Q3 of the NFR
 * Design (one query, no read model); it is the only read of that table outside its module.
 */
@Repository
public class JdbcMarketListingQuery implements MarketListingQuery {

    private static final String SINCE = "since";

    private final JdbcClient jdbc;
    private final FieldResolver resolver;
    private final MarketStore store;
    private final Clock clock;

    public JdbcMarketListingQuery(JdbcClient jdbc, FieldResolver resolver, MarketStore store, Clock clock) {
        this.jdbc = jdbc;
        this.resolver = resolver;
        this.store = store;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public ListingResult list(ListingRequest request) {
        Instant now = clock.instant();
        Sql sql = build(request, now);
        List<Row> rows = new ArrayList<>();
        long[] counts = new long[3];
        sql.statement(jdbc).query(rs -> {
            counts[0] = rs.getLong("total");
            counts[1] = rs.getLong("excluded");
            counts[2] = rs.getLong("pending");
            if (rs.getString("mint") != null) {
                rows.add(row(rs));
            }
        });
        boolean hasMore = rows.size() > request.limit();
        List<Row> page = hasMore ? rows.subList(0, request.limit()) : rows;
        Map<TokenId, Map<MarketField, List<SourcedObservation>>> observations = observations(page);
        List<ListedToken> tokens = new ArrayList<>();
        for (Row row : page) {
            tokens.add(new ListedToken(
                    row.token(),
                    row.symbol(),
                    row.name(),
                    StoredObservations.resolve(resolver, observations.getOrDefault(row.token(), Map.of()), now),
                    row.risk(),
                    row.position()));
        }
        return new ListingResult(tokens, hasMore, counts[0], counts[1], counts[2]);
    }

    /**
     * 261201-bot-delete-discovery U1 (PD-1): the candidates of a cycle from {@code market_token_resolved}, by the index
     * {@code market_token_resolved_liq_idx}; see {@link MarketListingQuery#select}. Runs in the transaction of the
     * caller (the read before the cycle, read only, with its own statement timeout).
     */
    @Override
    public List<ListedToken> select(SelectionRequest request) {
        return selectCounted(request).tokens();
    }

    /**
     * 261201-bot-delete-discovery U3 (BR2.2; performance-design.md PD-1; NFR4.5, NFR4.7): without exclusion, the query
     * of the U1 as it was and a count of 0 (PAPER and REAL outside the discovery). With exclusion, ONE statement in the
     * transaction of the caller: the excluded mints, one {@code text[]} parameter, leave the passing rows
     * ({@code mint <> all(...)}) before the order and the limit, and the same statement counts how many of the passing
     * rows are excluded ({@code count(*) filter (where mint = any(...))}). Never reads the block list, a table of
     * another module.
     */
    @Override
    public CandidateSelection selectCounted(SelectionRequest request) {
        Instant now = request.snapshotAt();
        Map<String, Object> params = new java.util.HashMap<>();
        String sql = candidatesSql(request, params);
        List<Row> rows = new ArrayList<>();
        int[] excluded = new int[1];
        boolean counting = !request.excludedMints().isEmpty();
        new Sql(sql, params).statement(jdbc).query(rs -> {
            if (counting) {
                excluded[0] = rs.getInt("excluded_count");
            }
            if (rs.getString("mint") != null) {
                rows.add(row(rs));
            }
        });
        return new CandidateSelection(tokens(rows, now), excluded[0]);
    }

    /** The statement of the candidates with its parameters (shared with {@link #explainSelect}). */
    private static String candidatesSql(SelectionRequest request, Map<String, Object> params) {
        Instant now = request.snapshotAt();
        params.put("freshMarket", java.sql.Timestamp.from(now.minus(Freshness.staleAfter(MarketField.LIQUIDITY))));
        params.put("freshDetail", java.sql.Timestamp.from(now.minus(Freshness.staleAfter(MarketField.HOLDERS))));
        params.put("limit", request.limit());
        StringBuilder where = new StringBuilder();
        for (int i = 0; i < request.criteria().size(); i++) {
            where.append(criterion(request.criteria().get(i), "c" + i, now, params));
        }
        if (request.excludedMints().isEmpty()) {
            return SELECT_CANDIDATES.replace("/*criteria*/", where.toString());
        }
        params.put("excluded", request.excludedMints().stream().sorted().toArray(String[]::new));
        return SELECT_CANDIDATES_EXCLUDING.replace("/*criteria*/", where.toString());
    }

    private List<ListedToken> tokens(List<Row> rows, Instant now) {
        Map<TokenId, Map<MarketField, List<SourcedObservation>>> observations = observations(rows);
        List<ListedToken> tokens = new ArrayList<>();
        for (Row row : rows) {
            tokens.add(new ListedToken(
                    row.token(),
                    row.symbol(),
                    row.name(),
                    StoredObservations.resolve(resolver, observations.getOrDefault(row.token(), Map.of()), now),
                    row.risk(),
                    row.position()));
        }
        return tokens;
    }

    /**
     * The plan of {@link #selectCounted} (NFR4.7 checks of {@code DiscoveryListingMeasurementIT} and, with exclusion,
     * of {@code RealDiscoveryCandidatesPlanIT}).
     */
    @Transactional(readOnly = true)
    public String explainSelect(SelectionRequest request, boolean analyze) {
        Map<String, Object> params = new java.util.HashMap<>();
        String sql = candidatesSql(request, params);
        StringBuilder plan = new StringBuilder();
        new Sql((analyze ? "explain (analyze, buffers) " : "explain ") + sql, params)
                .statement(jdbc)
                .query(rs -> {
                    plan.append(rs.getString(1)).append('\n');
                });
        return plan.toString();
    }

    /**
     * 261201-bot-delete-discovery U3 (PD-1): the candidates without the excluded mints and, in the same statement, the
     * count of the passing rows that are excluded. The count comes from an aggregate over every passing row, so it is
     * answered even when no candidate is left (one row with a null mint).
     */
    private static final String SELECT_CANDIDATES_EXCLUDING = """
            with passing as (
                select r.chain, r.mint, t.symbol, t.name, ra.status as risk_status, ra.score as stored_score,
                       ra.band as risk_band, ra.unavailable_reason as risk_reason,
                       ra.weight_set_version as risk_version, r.liquidity as sort_value
                from market_token_resolved r
                join token t on t.chain = r.chain and t.mint = r.mint
                join risk_assessment ra on ra.chain = r.chain and ra.mint = r.mint and ra.status = 'AVAILABLE'
                where r.liquidity is not null and r.liquidity_at >= :freshMarket
                  and r.volume_24h is not null and r.volume_24h_at >= :freshMarket
                  and r.holders is not null and r.holders_at >= :freshDetail
                  and r.token_created_at is not null and r.token_created_at_at >= :freshDetail
                  and ra.score is not null
                  /*criteria*/
            ),
            kept as (
                select * from passing
                where mint <> all(cast(:excluded as text[]))
                order by sort_value desc, mint collate "C", chain collate "C"
                limit :limit
            ),
            excluded as (
                select count(*) filter (where mint = any(cast(:excluded as text[]))) as excluded_count from passing
            )
            select k.chain, k.mint, k.symbol, k.name, k.risk_status, k.stored_score, k.risk_band, k.risk_reason,
                   k.risk_version, k.sort_value, e.excluded_count
            from excluded e
            left join kept k on true
            order by k.sort_value desc nulls last, k.mint collate "C", k.chain collate "C\"""";

    private static final String SELECT_CANDIDATES = """
            select r.chain, r.mint, t.symbol, t.name, ra.status as risk_status, ra.score as stored_score,
                   ra.band as risk_band, ra.unavailable_reason as risk_reason, ra.weight_set_version as risk_version,
                   r.liquidity as sort_value
            from market_token_resolved r
            join token t on t.chain = r.chain and t.mint = r.mint
            join risk_assessment ra on ra.chain = r.chain and ra.mint = r.mint and ra.status = 'AVAILABLE'
            where r.liquidity is not null and r.liquidity_at >= :freshMarket
              and r.volume_24h is not null and r.volume_24h_at >= :freshMarket
              and r.holders is not null and r.holders_at >= :freshDetail
              and r.token_created_at is not null and r.token_created_at_at >= :freshDetail
              and ra.score is not null
              /*criteria*/
            order by r.liquidity desc, r.mint collate "C", r.chain collate "C"
            limit :limit""";

    /** One criterion as a bind-parameter clause; the column comes from a closed enum only (NFR6.2). */
    private static String criterion(
            SelectionCriterion criterion, String name, Instant now, Map<String, Object> params) {
        String op = criterion.bound() == Bound.GTE ? ">=" : "<=";
        BigDecimal value = criterion.value();
        return switch (criterion.field()) {
            case LIQUIDITY -> bind(" and r.liquidity " + op + " :" + name, name, value, params);
            case VOLUME_24H -> bind(" and r.volume_24h " + op + " :" + name, name, value, params);
            case HOLDERS -> bind(" and r.holders " + op + " :" + name, name, value, params);
            case RISK_SCORE -> bind(" and ra.score " + op + " :" + name, name, value, params);
            case AGE_MINUTES -> age(criterion.bound(), value, name, now, params);
        };
    }

    /**
     * Whole minutes since the creation, truncated like the decision: at least {@code v} minutes means created at or
     * before {@code now - ceil(v)} minutes; at most {@code v} means created after {@code now - (floor(v) + 1)} minutes.
     */
    private static String age(Bound bound, BigDecimal value, String name, Instant now, Map<String, Object> params) {
        if (bound == Bound.GTE) {
            long minutes = value.setScale(0, java.math.RoundingMode.CEILING).longValueExact();
            params.put(name, java.sql.Timestamp.from(now.minus(java.time.Duration.ofMinutes(minutes))));
            return " and r.token_created_at <= :" + name;
        }
        long minutes = value.setScale(0, java.math.RoundingMode.FLOOR).longValueExact() + 1;
        params.put(name, java.sql.Timestamp.from(now.minus(java.time.Duration.ofMinutes(minutes))));
        return " and r.token_created_at > :" + name;
    }

    private static String bind(String clause, String name, BigDecimal value, Map<String, Object> params) {
        params.put(name, value);
        return clause;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SourceStatus> sources() {
        return store.sourceStatuses();
    }

    /** The plan of the list query (NFR2.6 check of the tests and of the load script). */
    @Transactional(readOnly = true)
    public String explain(ListingRequest request) {
        Sql sql = build(request, clock.instant());
        StringBuilder plan = new StringBuilder();
        new Sql("explain " + sql.text(), sql.params()).statement(jdbc).query(rs -> {
            plan.append(rs.getString(1)).append('\n');
        });
        return plan.toString();
    }

    /** The text of a statement and its bound parameters (package-private for the test of {@link #build}). */
    record Sql(String text, Map<String, Object> params) {
        JdbcClient.StatementSpec statement(JdbcClient jdbc) {
            JdbcClient.StatementSpec statement = jdbc.sql(text);
            for (Map.Entry<String, Object> param : params.entrySet()) {
                statement = statement.param(param.getKey(), param.getValue());
            }
            return statement;
        }
    }

    static Sql build(ListingRequest request, Instant now) {
        Map<String, Object> params = new java.util.LinkedHashMap<>();
        params.put(SINCE, Timestamp.from(now.minus(ListingMembership.WINDOW)));
        params.put("snapshot", Timestamp.from(request.snapshotAt()));
        params.put("nowEpoch", BigDecimal.valueOf(now.getEpochSecond()));
        params.put("limit", request.limit() + 1);
        Filters filters = request.filters();
        List<String> fails = new ArrayList<>();
        List<String> unknowns = new ArrayList<>();
        filters.minLiquidity().ifPresent(v -> minimum("liquidity", "minLiquidity", v, params, fails, unknowns));
        filters.minVolume24h().ifPresent(v -> minimum("volume", "minVolume", v, params, fails, unknowns));
        filters.minHolders().ifPresent(v -> minimum("holders", "minHolders", v, params, fails, unknowns));
        filters.maxAgeMinutes().ifPresent(minutes -> {
            params.put("maxAgeSeconds", BigDecimal.valueOf(minutes).multiply(BigDecimal.valueOf(60)));
            fails.add("coalesce((:nowEpoch - created) > :maxAgeSeconds, false)");
            unknowns.add("created is null");
        });
        filters.maxRiskScore().ifPresent(max -> {
            params.put("maxRisk", max);
            fails.add("coalesce(risk_score > :maxRisk, false)");
            unknowns.add("risk_score is null");
        });
        filters.sourceId().ifPresent(id -> {
            params.put("sourceId", id);
            fails.add("not has_source");
        });
        String hasSource = filters.sourceId().isPresent()
                ? "exists (select 1 from market_observation h join live l2 on l2.source_id = h.source_id"
                        + " where h.chain = c.chain and h.mint = c.mint and h.source_id = :sourceId"
                        + " and h.observed_at >= :since)"
                : "true";
        boolean descending = effectiveDescending(request.sort(), request.order());
        String keyset = keyset(request.after(), descending, params);
        String search = search(request.search(), params);
        String text = """
                with live as (
                  %s
                ),
                cand as (
                  select t.chain, t.mint, t.symbol, t.name, t.first_seen_at
                  from token t
                  where %s%s
                ),
                pivot as (
                  select c.chain, c.mint, c.symbol, c.name, c.first_seen_at,
                         %s as liquidity, %s as volume, %s as holders, %s as created,
                         %s as has_source
                  from cand c
                ),
                scored as (
                  select v.*, ra.status as risk_status, ra.score as stored_score, ra.band as risk_band,
                         ra.unavailable_reason as risk_reason, ra.weight_set_version as risk_version,
                         case when ra.status = 'AVAILABLE' then ra.score end as risk_score
                  from pivot v left join risk_assessment ra on ra.chain = v.chain and ra.mint = v.mint
                ),
                classified as (
                  select s.*, (%s) as fails, (%s) as unknowns, (s.first_seen_at <= :snapshot) as in_snapshot,
                         %s as sort_value
                  from scored s
                ),
                ordered as (
                  select x.*, case when x.sort_value is null then 1 else 0 end as grp from classified x
                ),
                counted as (
                  select count(*) filter (where in_snapshot and not fails and not unknowns) as total,
                         count(*) filter (where in_snapshot and not fails and unknowns) as excluded,
                         count(*) filter (where not in_snapshot and not fails and not unknowns) as pending
                  from ordered
                )
                select k.total, k.excluded, k.pending, p.* from counted k
                left join lateral (
                  select * from ordered
                  where in_snapshot and not fails and not unknowns %s
                  order by grp, sort_value %s, mint collate "C", chain collate "C"
                  limit :limit
                ) p on true
                """.formatted(
                        // 261211-canvas-charts U3 (BR1.4): the membership of the list, shared with the hourly price.
                        ListingMembership.LIVE_SOURCES,
                        // A source filter narrows the candidates at once: a token of another source fails it anyway.
                        ListingMembership.observedRecently(
                                filters.sourceId().isPresent() ? " and r.source_id = :sourceId" : ""),
                        // 261213-canvas-fidelity U2 (BR1.6): the search narrows the candidates, before the counters,
                        // the order, the cursor and the limit.
                        search,
                        pick("LIQUIDITY"),
                        pick("VOLUME_24H"),
                        pick("HOLDERS"),
                        pick("CREATED_AT"),
                        hasSource,
                        fails.isEmpty() ? "false" : String.join(" or ", fails),
                        unknowns.isEmpty() ? "false" : String.join(" or ", unknowns),
                        sortExpression(request.sort()),
                        keyset,
                        descending ? "desc" : "asc");
        return new Sql(text, params);
    }

    /**
     * Stage 2 for one field: the most recent KNOWN value among the live sources, ties to the smallest source id (BR1.2),
     * read through the index {@code (chain, mint, field, observed_at DESC, source_id)} per token. A lookup per token
     * keeps the plan the same whatever the table statistics say (a bulk collection can leave them behind).
     */
    private static String pick(String field) {
        return "(select o.value from market_observation o where o.chain = c.chain and o.mint = c.mint"
                + " and o.field = '" + field + "' and o.status = 'KNOWN'"
                + " and o.source_id in (select source_id from live)"
                + " order by o.observed_at desc, o.source_id limit 1)";
    }

    /**
     * 261213-canvas-fidelity U2 (BR1.3 to BR1.5, NFR8.3): the condition of the token search on {@code t}, empty without
     * a search (the statement of today, byte for byte). The term is ALWAYS a bound parameter ({@code :searchPrefix},
     * {@code :searchMint}), never text of the statement; {@code starts_with} and equality only, never {@code LIKE}, so
     * {@code $ . _ -} match only themselves. The symbol {@code unknown} never matches by the prefix.
     */
    static String search(Optional<TokenSearch> search, Map<String, Object> params) {
        if (search.isEmpty()) {
            return "";
        }
        params.put("searchPrefix", search.get().symbolPrefix());
        String prefix = "(starts_with(lower(t.symbol), lower(:searchPrefix)) and lower(t.symbol) <> 'unknown')";
        if (search.get().mint().isEmpty()) {
            return "\n                    and " + prefix;
        }
        params.put("searchMint", search.get().mint().get());
        return "\n                    and (" + prefix + " or t.mint = :searchMint)";
    }

    /** AGE ascending lists the youngest first: the creation time descending (stable between pages, BR2.6). */
    static boolean effectiveDescending(SortField sort, SortOrder order) {
        boolean descending = order == SortOrder.DESC;
        return sort == SortField.AGE ? !descending : descending;
    }

    private static String sortExpression(SortField sort) {
        return switch (sort) {
            case AGE -> "s.created";
            case LIQUIDITY -> "s.liquidity";
            case VOLUME_24H -> "s.volume";
            case HOLDERS -> "s.holders";
            case RISK_SCORE -> "s.risk_score::numeric";
        };
    }

    private static String keyset(Optional<Position> after, boolean descending, Map<String, Object> params) {
        if (after.isEmpty()) {
            return "";
        }
        Position position = after.get();
        params.put("afterMint", position.mint());
        params.put("afterChain", position.chain());
        String tie = "(mint collate \"C\", chain collate \"C\") > (:afterMint, :afterChain)";
        if (position.sortValue().isEmpty()) {
            return " and grp = 1 and " + tie;
        }
        params.put("afterValue", position.sortValue().get());
        String beyond = descending ? "sort_value < :afterValue" : "sort_value > :afterValue";
        return " and ((grp = 0 and (" + beyond + " or (sort_value = :afterValue and " + tie + "))) or grp = 1)";
    }

    private static void minimum(
            String column,
            String param,
            BigDecimal value,
            Map<String, Object> params,
            List<String> fails,
            List<String> unknowns) {
        params.put(param, value);
        fails.add("coalesce(" + column + " < :" + param + ", false)");
        unknowns.add(column + " is null");
    }

    private Map<TokenId, Map<MarketField, List<SourcedObservation>>> observations(List<Row> page) {
        if (page.isEmpty()) {
            return Map.of();
        }
        List<String> chains =
                page.stream().map(r -> r.token().chain()).distinct().toList();
        List<String> mints = page.stream().map(r -> r.token().mint()).toList();
        Map<TokenId, Map<MarketField, List<SourcedObservation>>> all = StoredObservations.read(
                jdbc.sql(StoredObservations.COLUMNS + " where o.chain in (:chains) and o.mint in (:mints)")
                        .param("chains", chains)
                        .param("mints", mints));
        all.keySet().retainAll(page.stream().map(Row::token).toList());
        return all;
    }

    private static Row row(ResultSet rs) throws SQLException {
        TokenId token = new TokenId(rs.getString("chain"), rs.getString("mint"));
        int storedScore = rs.getInt("stored_score");
        boolean hasScore = !rs.wasNull();
        int version = rs.getInt("risk_version");
        boolean hasVersion = !rs.wasNull();
        ListedRisk risk = new ListedRisk(
                Optional.ofNullable(rs.getString("risk_status")),
                hasScore ? Optional.of(storedScore) : Optional.empty(),
                Optional.ofNullable(rs.getString("risk_band")),
                Optional.ofNullable(rs.getString("risk_reason")),
                hasVersion ? Optional.of(version) : Optional.empty());
        return new Row(
                token,
                rs.getString("symbol"),
                rs.getString("name"),
                risk,
                new Position(Optional.ofNullable(rs.getBigDecimal("sort_value")), token.mint(), token.chain()));
    }

    private record Row(TokenId token, String symbol, String name, ListedRisk risk, Position position) {}
}
