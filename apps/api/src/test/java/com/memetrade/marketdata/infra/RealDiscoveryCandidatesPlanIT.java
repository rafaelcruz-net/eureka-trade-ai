package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.MarketListingQuery.Bound;
import com.memetrade.marketdata.api.MarketListingQuery.CandidateSelection;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionCriterion;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionField;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionRequest;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.DiscoveryRows;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 14 of 261201-bot-delete-discovery U3 (performance-design.md PD-1; NFR4.7, NFR4.8): a measure WITHOUT a gate of
 * time. The plan of the candidates with 1,000 and with 1,001 excluded mints (a list above the size the design measured)
 * is registered: the scan of the candidates with a filter of an array, never a join per mint. With 1,001 the selection
 * still never answers a blocked token. The seed (the 30 candidates and the generated mints) is in the test itself.
 */
@Tag("discovery")
class RealDiscoveryCandidatesPlanIT extends AbstractPostgresIT {

    private static final List<SelectionCriterion> FILTER_V1 = List.of(
            new SelectionCriterion(SelectionField.LIQUIDITY, Bound.GTE, new BigDecimal("50000")),
            new SelectionCriterion(SelectionField.VOLUME_24H, Bound.GTE, new BigDecimal("100000")),
            new SelectionCriterion(SelectionField.HOLDERS, Bound.GTE, new BigDecimal("200")),
            new SelectionCriterion(SelectionField.AGE_MINUTES, Bound.GTE, new BigDecimal("60")),
            new SelectionCriterion(SelectionField.RISK_SCORE, Bound.LTE, new BigDecimal("69")));

    @Autowired
    private JdbcMarketListingQuery listing;

    @Autowired
    private TransactionTemplate transactions;

    private DiscoveryRows rows;
    private String source;
    private Instant now;
    private final List<TokenId> candidates = new ArrayList<>();

    @BeforeEach
    void seed() {
        rows = new DiscoveryRows(jdbc);
        rows.clearResolved();
        source = rows.source("OK");
        now = clock.instant();
        candidates.clear();
        for (int i = 0; i < 30; i++) {
            TokenId token = rows.token(now);
            String liquidity = String.valueOf(100000 + i * 1000);
            rows.passingObservations(token, source, liquidity, now);
            rows.resolved(token, liquidity, "900000", "900", now.minus(Duration.ofDays(1)), now);
            rows.assessment(token, 10, now);
            candidates.add(token);
        }
    }

    @Test
    void thePlanWithAThousandMintsIsAFilterOfAnArrayNeverAJoinPerMint() {
        Set<String> excluded = excluded(1000, 20);

        String plan = listing.explainSelect(new SelectionRequest(now, FILTER_V1, 11, excluded), true);
        System.out.println("RealDiscoveryCandidatesPlanIT 1000 mints:\n" + plan);

        assertThat(plan).contains("ALL").doesNotContainIgnoringCase("real_blocked_token");
        assertThat(plan.toLowerCase(java.util.Locale.ROOT)).doesNotContain("nested loop anti join");
    }

    @Test
    void withAThousandAndOneMintsTheSelectionStillLeavesEveryBlockedTokenOut() {
        Set<String> excluded = excluded(1001, 25);

        String plan = listing.explainSelect(new SelectionRequest(now, FILTER_V1, 11, excluded), true);
        System.out.println("RealDiscoveryCandidatesPlanIT 1001 mints:\n" + plan);
        CandidateSelection selection = transactions.execute(
                status -> listing.selectCounted(new SelectionRequest(now, FILTER_V1, 11, excluded)));

        assertThat(selection.tokens()).hasSize(5);
        assertThat(selection.tokens()).allSatisfy(token -> assertThat(excluded)
                .doesNotContain(token.token().mint()));
        assertThat(selection.excludedCount()).isEqualTo(25);
    }

    /** {@code size} mints: the {@code fromCandidates} most liquid candidates and generated synthetic mints. */
    private Set<String> excluded(int size, int fromCandidates) {
        Set<String> mints = new HashSet<>();
        for (int i = 0; i < fromCandidates; i++) {
            mints.add(candidates.get(candidates.size() - 1 - i).mint());
        }
        while (mints.size() < size) {
            mints.add(SyntheticIds.mint());
        }
        return mints;
    }
}
