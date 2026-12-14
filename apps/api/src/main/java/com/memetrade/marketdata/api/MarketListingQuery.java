package com.memetrade.marketdata.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Public read interface of the scanner list (F3, US2.2, US2.3, US3.2), used by the Scanner only; the Scanner never
 * reads MarketData tables. One query per page (performance-design.md, Q3): the photo of tokens, the displayed value of
 * each field, the stored assessment, the filters with "passes" and "unknown", the counters and the page, continued by
 * tuple comparison after the position of the cursor, never OFFSET.
 */
public interface MarketListingQuery {

    ListingResult list(ListingRequest request);

    /**
     * 261201-bot-delete-discovery U1 (BR2.3, BR2.9; performance-design.md PD-1): the candidates of the selection of a
     * cycle, filtered IN THE DATABASE over every listed token of the resolved model {@code market_token_resolved}: each
     * criterion with inclusive bounds, the four fields NOT NULL and fresh at {@code snapshotAt}, an AVAILABLE
     * assessment; ordered by liquidity descending, then mint and chain in byte order; at most {@code limit} rows. The
     * fields of each candidate are resolved again with the FieldResolver at {@code snapshotAt}, so the decision, the
     * authority, checks the same values. The screen of the Scanner never uses it ({@link #list} does not change).
     */
    default List<ListedToken> select(SelectionRequest request) {
        throw new UnsupportedOperationException(
                "select is not provided by " + getClass().getSimpleName());
    }

    /**
     * 261201-bot-delete-discovery U3 (BR2.2; performance-design.md PD-1): {@link #select} without the
     * {@link SelectionRequest#excludedMints()}, left out IN THE DATABASE before the order by liquidity and the
     * {@code limit} (a blocked mint never takes a place), with the count of the excluded mints that pass every criterion,
     * counted by the same statement before the limit. Without exclusion, the rows of {@link #select} and a count of 0.
     * The default serves the doubles that know only {@link #select}: nothing is excluded there.
     */
    default CandidateSelection selectCounted(SelectionRequest request) {
        return new CandidateSelection(select(request), 0);
    }

    /**
     * 261201-bot-delete-discovery U3: the candidates of a cycle and how many excluded mints passed the criteria.
     *
     * @param excludedCount the excluded tokens that pass every criterion, 0 without exclusion; never negative
     */
    record CandidateSelection(List<ListedToken> tokens, int excludedCount) {
        public CandidateSelection {
            tokens = List.copyOf(tokens);
            if (excludedCount < 0) {
                throw new IllegalArgumentException("The excluded count is never negative");
            }
        }
    }

    /** The field of a selection criterion; {@code AGE_MINUTES} compares whole minutes since the creation. */
    enum SelectionField {
        LIQUIDITY,
        VOLUME_24H,
        HOLDERS,
        AGE_MINUTES,
        RISK_SCORE
    }

    /** Inclusive bounds: {@code GTE} is {@code >=}, {@code LTE} is {@code <=}. */
    enum Bound {
        GTE,
        LTE
    }

    record SelectionCriterion(SelectionField field, Bound bound, BigDecimal value) {
        public SelectionCriterion {
            java.util.Objects.requireNonNull(field, "field");
            java.util.Objects.requireNonNull(bound, "bound");
            java.util.Objects.requireNonNull(value, "value");
        }
    }

    /** The maximum number of candidates read: 10 selected plus one to know a cut happened (BR2.2). */
    int SELECTION_LIMIT = 11;

    /**
     * @param excludedMints 261201-bot-delete-discovery U3 (BR2.2): the mints left out of the candidates (the block list
     *     of the REAL for a REAL bot in discovery); empty by default, and then the request is the one of the U1
     */
    record SelectionRequest(
            Instant snapshotAt, List<SelectionCriterion> criteria, int limit, java.util.Set<String> excludedMints) {
        public SelectionRequest {
            java.util.Objects.requireNonNull(snapshotAt, "snapshotAt");
            criteria = List.copyOf(criteria);
            excludedMints = excludedMints == null ? java.util.Set.of() : java.util.Set.copyOf(excludedMints);
            if (limit < 1 || limit > SELECTION_LIMIT) {
                throw new IllegalArgumentException("The selection reads 1 to " + SELECTION_LIMIT + " candidates");
            }
        }

        /** The request of the U1, without exclusion. */
        public SelectionRequest(Instant snapshotAt, List<SelectionCriterion> criteria, int limit) {
            this(snapshotAt, criteria, limit, java.util.Set.of());
        }
    }

    /** Status of every enabled source, ordered by id. */
    List<SourceStatus> sources();

    enum SortField {
        AGE,
        LIQUIDITY,
        VOLUME_24H,
        HOLDERS,
        RISK_SCORE
    }

    enum SortOrder {
        ASC,
        DESC
    }

    /**
     * Active filters (BR2.1, inclusive bounds); an empty filter is not active.
     *
     * @param maxAgeMinutes maximum age in whole minutes, compared with the exact duration (BR2.8)
     * @param sourceId tokens informed by this source, when it is not FAILED
     */
    record Filters(
            Optional<BigDecimal> minLiquidity,
            Optional<Long> maxAgeMinutes,
            Optional<BigDecimal> minVolume24h,
            Optional<BigDecimal> minHolders,
            Optional<Integer> maxRiskScore,
            Optional<String> sourceId) {

        public static Filters none() {
            return new Filters(
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty());
        }

        public boolean anyActive() {
            return minLiquidity.isPresent()
                    || maxAgeMinutes.isPresent()
                    || minVolume24h.isPresent()
                    || minHolders.isPresent()
                    || maxRiskScore.isPresent()
                    || sourceId.isPresent();
        }
    }

    /**
     * Position of the last item of a page: its sort value (empty when UNKNOWN, those come last) and the tie-breakers
     * mint and chain (BR2.5). For AGE the sort value is the creation time in epoch seconds.
     */
    record Position(Optional<BigDecimal> sortValue, String mint, String chain) {}

    /**
     * @param snapshotAt only tokens first seen at or before it belong to the pages (BR2.6)
     * @param limit page size (the query reads one more to know whether a next page exists)
     */
    record ListingRequest(
            Instant snapshotAt,
            Filters filters,
            SortField sort,
            SortOrder order,
            Optional<Position> after,
            int limit,
            Optional<TokenSearch> search) {

        public ListingRequest {
            search = search == null ? Optional.empty() : search;
        }

        /** The request of today, without a token search (261213-canvas-fidelity U2, C2: the signature is kept). */
        public ListingRequest(
                Instant snapshotAt,
                Filters filters,
                SortField sort,
                SortOrder order,
                Optional<Position> after,
                int limit) {
            this(snapshotAt, filters, sort, order, after, limit, Optional.empty());
        }
    }

    /**
     * 261213-canvas-fidelity U2 (C2; BR1.3, BR1.4): the token search of the list, already trimmed and validated by the
     * scanner (1 to 44 characters of {@code [A-Za-z0-9$._-]}). The prefix matches the start of the symbol without case
     * (never the symbol {@code unknown}); {@code mint}, present only when the whole term is Base58 with 32 to 44
     * characters, matches the exact mint, case kept.
     */
    record TokenSearch(String symbolPrefix, Optional<String> mint) {
        public TokenSearch {
            java.util.Objects.requireNonNull(symbolPrefix, "symbolPrefix");
            if (symbolPrefix.isEmpty()) {
                throw new IllegalArgumentException("The search prefix is never empty");
            }
            mint = mint == null ? Optional.empty() : mint;
        }
    }

    /**
     * The stored assessment joined by the list query; {@code status} is empty when the token has none yet. Plain
     * values, so MarketData never depends on the RiskAssessment module.
     */
    record ListedRisk(
            Optional<String> status,
            Optional<Integer> score,
            Optional<String> band,
            Optional<String> unavailableReason,
            Optional<Integer> weightSetVersion) {}

    /** A token of the page with every field resolved now (F2) and its stored assessment. */
    record ListedToken(
            TokenId token,
            String symbol,
            String name,
            Map<MarketField, ResolvedField> fields,
            ListedRisk risk,
            Position position) {}

    /**
     * @param total tokens of the photo that pass every active filter
     * @param excludedByUnknown tokens of the photo left out ONLY by an unknown filtered field (BR2.2), each once
     * @param pendingNewTokens tokens first seen after the photo that pass the filters (BR2.6)
     */
    record ListingResult(
            List<ListedToken> tokens, boolean hasMore, long total, long excludedByUnknown, long pendingNewTokens) {}
}
