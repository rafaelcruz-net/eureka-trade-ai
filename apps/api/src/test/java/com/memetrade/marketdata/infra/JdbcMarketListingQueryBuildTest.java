package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.MarketListingQuery.Filters;
import com.memetrade.marketdata.api.MarketListingQuery.ListingRequest;
import com.memetrade.marketdata.api.MarketListingQuery.SortField;
import com.memetrade.marketdata.api.MarketListingQuery.SortOrder;
import com.memetrade.marketdata.api.MarketListingQuery.TokenSearch;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 261213-canvas-fidelity U2 (BR1.3 to BR1.5, NFR5.7, NFR8.3, NFR8.4): the statement of the list with a token search. The
 * term is only ever a bound parameter: the text never carries it and never uses {@code LIKE}; without a search the text
 * and the parameters are the ones of today.
 */
class JdbcMarketListingQueryBuildTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");
    private static final String TEST_MINT = "TestMintSearch" + "1".repeat(30);

    private static ListingRequest request(Optional<TokenSearch> search) {
        return new ListingRequest(NOW, Filters.none(), SortField.AGE, SortOrder.ASC, Optional.empty(), 50, search);
    }

    @Test
    void withoutSearchTheStatementIsTheOneOfToday() {
        JdbcMarketListingQuery.Sql today = JdbcMarketListingQuery.build(
                new ListingRequest(NOW, Filters.none(), SortField.AGE, SortOrder.ASC, Optional.empty(), 50), NOW);
        JdbcMarketListingQuery.Sql empty = JdbcMarketListingQuery.build(request(Optional.empty()), NOW);

        assertThat(empty.text()).isEqualTo(today.text());
        assertThat(empty.params()).isEqualTo(today.params());
        assertThat(today.text()).doesNotContain("starts_with").doesNotContain("searchPrefix");
        assertThat(today.params()).doesNotContainKeys("searchPrefix", "searchMint");
    }

    @Test
    void aPrefixIsBoundAndNeverWrittenInTheStatement() {
        String term = "Zq$._-";
        JdbcMarketListingQuery.Sql sql =
                JdbcMarketListingQuery.build(request(Optional.of(new TokenSearch(term, Optional.empty()))), NOW);

        assertThat(sql.text())
                .contains("starts_with(lower(t.symbol), lower(:searchPrefix))")
                .contains("lower(t.symbol) <> 'unknown'")
                .doesNotContain(term)
                .doesNotContain(":searchMint");
        assertThat(sql.text().toLowerCase(Locale.ROOT)).doesNotContain(" like ").doesNotContain("similar to");
        assertThat(sql.params()).containsEntry("searchPrefix", term).doesNotContainKey("searchMint");
    }

    @Test
    void aMintTermAlsoMatchesTheExactMintByABoundParameter() {
        JdbcMarketListingQuery.Sql sql = JdbcMarketListingQuery.build(
                request(Optional.of(new TokenSearch(TEST_MINT, Optional.of(TEST_MINT)))), NOW);

        assertThat(sql.text()).contains("or t.mint = :searchMint").doesNotContain(TEST_MINT);
        assertThat(sql.params()).containsEntry("searchPrefix", TEST_MINT).containsEntry("searchMint", TEST_MINT);
    }

    @Test
    void theSearchNarrowsTheCandidatesBeforeTheCountersAndThePage() {
        String text = JdbcMarketListingQuery.build(request(Optional.of(new TokenSearch("bo", Optional.empty()))), NOW)
                .text();

        int candidates = text.indexOf("cand as (");
        int condition = text.indexOf("starts_with");
        int pivot = text.indexOf("pivot as (");
        assertThat(candidates).isNotNegative();
        assertThat(condition).isGreaterThan(candidates).isLessThan(pivot);
    }

    @Test
    void aTokenSearchNeverHasAnEmptyPrefix() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new TokenSearch("", Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new TokenSearch("bo", null).mint()).isEmpty();
        assertThat(new ListingRequest(NOW, Filters.none(), SortField.AGE, SortOrder.ASC, Optional.empty(), 1, null)
                        .search())
                .isEmpty();
    }
}
