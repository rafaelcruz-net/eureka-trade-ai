package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.MarketListingQuery.Bound;
import com.memetrade.marketdata.api.MarketListingQuery.CandidateSelection;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionCriterion;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionField;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionRequest;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.DiscoveryRows;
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
 * Step 9 of 261201-bot-delete-discovery U3, written BEFORE the code (US4.2; BR2.2, BR2.8; performance-design.md PD-1;
 * NFR3.9, NFR4.5): the candidates of a REAL bot in discovery leave the blocked mints out IN THE DATABASE, before the
 * order by liquidity and the cut of 11, so a blocked token never takes one of the places; the same statement counts how
 * many tokens that pass the rules are blocked. Without exclusion the query is the one of the U1 and the count is 0.
 */
@Tag("discovery")
class CandidatesExcludedMintsIT extends AbstractPostgresIT {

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

    @BeforeEach
    void start() {
        rows = new DiscoveryRows(jdbc);
        rows.clearResolved();
        source = rows.source("OK");
        now = clock.instant();
    }

    /**
     * BR2.2 (Q1): 15 tokens pass the filter and the 6 most liquid are blocked: the 11 best of the 9 left come back, none
     * blocked, and the count is 6.
     */
    @Test
    void theBlockedLeaveBeforeTheCutAndAreCounted() {
        List<TokenId> seeded = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            seeded.add(seed(String.valueOf(100000 + i * 1000), 10));
        }
        Set<String> blocked = new HashSet<>();
        for (TokenId token : seeded.subList(9, 15)) {
            blocked.add(token.mint());
        }

        CandidateSelection selection = select(blocked);

        assertThat(selection.tokens()).hasSize(9);
        assertThat(mintsOf(selection.tokens())).doesNotContainAnyElementsOf(blocked);
        assertThat(selection.tokens().getFirst().token()).isEqualTo(seeded.get(8));
        assertThat(selection.excludedCount()).isEqualTo(6);
    }

    /** BR2.2: with more than 11 left after the exclusion the cut still reads 11, all of them not blocked. */
    @Test
    void theCutOfElevenCountsOnlyTheTokensThatAreNotBlocked() {
        List<TokenId> seeded = new ArrayList<>();
        for (int i = 0; i < 17; i++) {
            seeded.add(seed(String.valueOf(200000 + i * 1000), 10));
        }
        Set<String> blocked = Set.of(
                seeded.get(16).mint(),
                seeded.get(15).mint(),
                seeded.get(14).mint(),
                seeded.get(13).mint(),
                seeded.get(12).mint(),
                seeded.get(11).mint());

        CandidateSelection selection = select(blocked);

        assertThat(selection.tokens()).hasSize(11);
        assertThat(mintsOf(selection.tokens())).doesNotContainAnyElementsOf(blocked);
        assertThat(selection.excludedCount()).isEqualTo(6);
    }

    /** PD-1: without exclusion the query is the one of today: the same rows, in the same order, and a count of 0. */
    @Test
    void withoutExclusionTheQueryIsTheOneOfTheU1() {
        for (int i = 0; i < 13; i++) {
            seed(String.valueOf(300000 + i * 1000), 10);
        }

        CandidateSelection counted = select(Set.of());
        List<ListedToken> today =
                transactions.execute(status -> listing.select(new SelectionRequest(now, FILTER_V1, 11)));

        assertThat(mints(counted.tokens())).containsExactlyElementsOf(mints(today));
        assertThat(counted.excludedCount()).isZero();
    }

    /** BR2.2: a blocked token that does not pass the rules (an unknown field, a risk above) is never counted. */
    @Test
    void aBlockedTokenOutsideTheRulesIsNotCounted() {
        TokenId passing = seed("400000", 10);
        TokenId riskAbove = seed("410000", 90);
        TokenId unknownVolume = rows.token(now);
        rows.passingObservations(unknownVolume, source, "420000", now);
        rows.resolved(unknownVolume, "420000", null, "900", now.minus(Duration.ofDays(1)), now);
        rows.assessment(unknownVolume, 10, now);

        CandidateSelection selection = select(Set.of(riskAbove.mint(), unknownVolume.mint()));

        assertThat(mints(selection.tokens())).containsExactly(passing);
        assertThat(selection.excludedCount()).isZero();
    }

    /** NFR3.9: a blocked token never comes back, also when it is the only one, and an unknown never comes back either. */
    @Test
    void aBlockedTokenNeverComesBackEvenAlone() {
        TokenId only = seed("500000", 10);

        CandidateSelection selection = select(Set.of(only.mint()));

        assertThat(selection.tokens()).isEmpty();
        assertThat(selection.excludedCount()).isEqualTo(1);
    }

    private CandidateSelection select(Set<String> excluded) {
        return transactions.execute(
                status -> listing.selectCounted(new SelectionRequest(now, FILTER_V1, 11, excluded)));
    }

    private TokenId seed(String liquidity, Integer risk) {
        TokenId token = rows.token(now);
        rows.passingObservations(token, source, liquidity, now);
        rows.resolved(token, liquidity, "900000", "900", now.minus(Duration.ofDays(1)), now);
        rows.assessment(token, risk, now);
        return token;
    }

    private static List<TokenId> mints(List<ListedToken> tokens) {
        return tokens.stream().map(ListedToken::token).toList();
    }

    private static List<String> mintsOf(List<ListedToken> tokens) {
        return tokens.stream().map(token -> token.token().mint()).toList();
    }
}
