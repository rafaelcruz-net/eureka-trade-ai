package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketListingQuery;
import com.memetrade.marketdata.api.MarketListingQuery.Bound;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionCriterion;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionField;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionRequest;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.DiscoveryRows;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 12 of 261201-bot-delete-discovery U1 (US1.3; BR2.1, BR2.3, BR2.9; NFR4.3, NFR4.4): the selection query over the
 * resolved model applies the criteria with inclusive bounds in the database, leaves out NULL, stale and unassessed
 * tokens, reads at most 11 rows, and never changes the list of the Scanner screen.
 */
@Tag("discovery")
class MarketSelectionQueryIT extends AbstractPostgresIT {

    private static final List<SelectionCriterion> FILTER_V1 = List.of(
            new SelectionCriterion(SelectionField.LIQUIDITY, Bound.GTE, new BigDecimal("50000")),
            new SelectionCriterion(SelectionField.VOLUME_24H, Bound.GTE, new BigDecimal("100000")),
            new SelectionCriterion(SelectionField.HOLDERS, Bound.GTE, new BigDecimal("200")),
            new SelectionCriterion(SelectionField.AGE_MINUTES, Bound.GTE, new BigDecimal("60")),
            new SelectionCriterion(SelectionField.RISK_SCORE, Bound.LTE, new BigDecimal("69")));

    @Autowired
    private JdbcMarketListingQuery listing;

    private DiscoveryRows rows;
    private String source;
    private Instant now;

    @BeforeEach
    void start() {
        rows = new DiscoveryRows(jdbc);
        rows.clearResolved();
        source = rows.source("OK");
        now = clock.instant();
    }

    @Test
    void gteAndLteBoundsAreInclusiveInTheDatabase() {
        TokenId edge = seed("50000", "100000", "200", now.minus(Duration.ofMinutes(60)), 69);
        TokenId riskAbove = seed("900000", "900000", "900", now.minus(Duration.ofDays(1)), 70);
        TokenId tooYoung = seed("900000", "900000", "900", now.minus(Duration.ofSeconds(3599)), 10);
        TokenId belowLiquidity = seed("49999.99", "900000", "900", now.minus(Duration.ofDays(1)), 10);

        List<TokenId> selected = mints(listing.select(new SelectionRequest(now, FILTER_V1, 11)));

        assertThat(selected).contains(edge).doesNotContain(riskAbove, tooYoung, belowLiquidity);
    }

    @Test
    void aNullStaleOrUnassessedTokenStaysOut() {
        TokenId good = seed("700000", "900000", "900", now.minus(Duration.ofDays(1)), 10);
        TokenId unknownVolume = seed("800000", null, "900", now.minus(Duration.ofDays(1)), 10);
        TokenId unassessed = seed("750000", "900000", "900", now.minus(Duration.ofDays(1)), null);
        TokenId stale = rows.token(now);
        rows.resolved(
                stale, "760000", "900000", "900", now.minus(Duration.ofDays(1)), now.minus(Duration.ofMinutes(6)));
        rows.assessment(stale, 10, now);

        List<ListedToken> selected = listing.select(new SelectionRequest(now, FILTER_V1, 11));

        assertThat(mints(selected)).containsExactly(good).doesNotContain(unknownVolume, unassessed, stale);
        assertThat(selected.getFirst().fields().get(MarketField.LIQUIDITY).value())
                .isInstanceOf(MarketValue.Known.class);
    }

    @Test
    void atMostElevenRowsByLiquidityDescendingThenMint() {
        List<TokenId> seeded = new ArrayList<>();
        for (int i = 0; i < 13; i++) {
            seeded.add(seed(String.valueOf(100000 + i * 1000), "900000", "900", now.minus(Duration.ofDays(1)), 10));
        }

        List<TokenId> selected = mints(listing.select(new SelectionRequest(now, FILTER_V1, 11)));

        assertThat(selected).hasSize(11);
        assertThat(selected.getFirst()).isEqualTo(seeded.get(12));
        assertThat(selected).doesNotContain(seeded.get(0), seeded.get(1));
    }

    @Test
    void theListOfTheScannerScreenDoesNotReadTheResolvedModel() {
        TokenId observed = rows.token(now);
        rows.passingObservations(observed, source, "65000", now);
        rows.clearResolved();

        MarketListingQuery.ListingResult page = listing.list(new MarketListingQuery.ListingRequest(
                now,
                MarketListingQuery.Filters.none(),
                MarketListingQuery.SortField.LIQUIDITY,
                MarketListingQuery.SortOrder.DESC,
                Optional.empty(),
                100));

        assertThat(page.total()).isPositive();
        assertThat(listing.select(new SelectionRequest(now, FILTER_V1, 11))).isEmpty();
    }

    private TokenId seed(String liquidity, String volume, String holders, Instant createdAt, Integer risk) {
        TokenId token = rows.token(now);
        rows.passingObservations(token, source, liquidity == null ? "1" : liquidity, now);
        rows.resolved(token, liquidity, volume, holders, createdAt, now);
        rows.assessment(token, risk, now);
        return token;
    }

    private static List<TokenId> mints(List<ListedToken> tokens) {
        return tokens.stream().map(ListedToken::token).toList();
    }
}
