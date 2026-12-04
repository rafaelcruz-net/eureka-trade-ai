package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.decision.domain.StrategyId;
import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.marketdata.api.MarketListingQuery;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.SourceStatus;
import com.memetrade.marketdata.api.TokenId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Step 15 of 261201-bot-delete-discovery U1 (NFR4.5, NFR4.6, NFR5.7; performance-design.md PD-2, PD-5): the read before
 * the cycle reads the default filter and the candidates only when the kind needs them, and turns a failure or the
 * deadline into {@code Unavailable} with its reason, never an exception.
 */
class DiscoverySelectionReaderTest {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");
    private static final SelectionRule LIQUIDITY =
            new SelectionRule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, new BigDecimal("1"));
    private static final TokenId MINT = new TokenId("solana", "DiscRead111111111111111111111111111111111");

    private final AtomicInteger filterReads = new AtomicInteger();
    private final AtomicInteger listingReads = new AtomicInteger();
    private RuntimeException filterFailure;
    private RuntimeException listingFailure;

    /** PD-5: DISCOVERY reads the filter once and the candidates once. */
    @Test
    void aDiscoveryBotReadsTheFilterAndTheCandidatesOnce() {
        SelectionSnapshot snapshot = reader().read(bot(TokenSelection.empty()));

        assertThat(filterReads).hasValue(1);
        assertThat(listingReads).hasValue(1);
        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Read.class, read -> {
            assertThat(read.filterVersion()).contains(1);
            assertThat(read.riskScoreMax()).contains(69);
            assertThat(read.rules()).hasSize(5);
            assertThat(read.snapshotAt()).isEqualTo(NOW);
        });
    }

    /** PD-5: CUSTOM_RULES reads the candidates only. */
    @Test
    void aCustomRulesBotReadsOnlyTheCandidates() {
        reader().read(bot(new TokenSelection(SelectionKind.CUSTOM_RULES, List.of(), List.of(LIQUIDITY))));

        assertThat(filterReads).hasValue(0);
        assertThat(listingReads).hasValue(1);
    }

    /** PD-5, NFR4.6: TOKENS without rules reads nothing; TOKENS with rules reads only the candidates. */
    @Test
    void aTokensBotReadsTheCandidatesOnlyWhenItHasRules() {
        reader().read(bot(new TokenSelection(SelectionKind.TOKENS, List.of(MINT), List.of())));
        assertThat(filterReads).hasValue(0);
        assertThat(listingReads).hasValue(0);

        reader().read(bot(new TokenSelection(SelectionKind.TOKENS, List.of(MINT), List.of(LIQUIDITY))));
        assertThat(filterReads).hasValue(0);
        assertThat(listingReads).hasValue(1);
    }

    /** NFR5.7: the filter past its deadline is FILTER_UNAVAILABLE and the candidates are not read. */
    @Test
    void aFilterPastItsDeadlineIsFilterUnavailable() {
        filterFailure = new QueryTimeoutException("statement timeout");

        SelectionSnapshot snapshot = reader().read(bot(TokenSelection.empty()));

        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Unavailable.class, unavailable -> assertThat(
                        unavailable.reason())
                .isEqualTo(SelectionStatus.FILTER_UNAVAILABLE));
        assertThat(listingReads).hasValue(0);
    }

    /** NFR5.7: a failed listing is LISTING_UNAVAILABLE, with the print of the selection kept for the comparison. */
    @Test
    void aFailedListingIsListingUnavailable() {
        listingFailure = new QueryTimeoutException("statement timeout");
        TokenSelection selection = new TokenSelection(SelectionKind.CUSTOM_RULES, List.of(), List.of(LIQUIDITY));

        SelectionSnapshot snapshot = reader().read(bot(selection));

        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Unavailable.class, unavailable -> {
            assertThat(unavailable.reason()).isEqualTo(SelectionStatus.LISTING_UNAVAILABLE);
            assertThat(unavailable.fingerprint()).isEqualTo(SelectionSnapshot.Fingerprint.of(selection));
        });
    }

    /** RD-1: the print of a selection compares kind, rules and mints, never the version of the row. */
    @Test
    void thePrintComparesKindRulesAndMintsOnly() {
        TokenSelection a = new TokenSelection(SelectionKind.CUSTOM_RULES, List.of(), List.of(LIQUIDITY));
        TokenSelection b = new TokenSelection(SelectionKind.CUSTOM_RULES, List.of(), List.of(LIQUIDITY));

        assertThat(SelectionSnapshot.Fingerprint.of(a)).isEqualTo(SelectionSnapshot.Fingerprint.of(b));
        assertThat(SelectionSnapshot.Fingerprint.of(a))
                .isNotEqualTo(SelectionSnapshot.Fingerprint.of(TokenSelection.empty()));
    }

    private DiscoverySelectionReader reader() {
        DefaultFilterQuery filters = () -> {
            filterReads.incrementAndGet();
            if (filterFailure != null) {
                throw filterFailure;
            }
            return new DefaultFilterQuery.DefaultFilter(
                    1,
                    1,
                    List.of(
                            rule(DefaultFilterQuery.Field.LIQUIDITY, DefaultFilterQuery.Operator.GTE, "50000"),
                            rule(DefaultFilterQuery.Field.VOLUME_24H, DefaultFilterQuery.Operator.GTE, "100000"),
                            rule(DefaultFilterQuery.Field.HOLDERS, DefaultFilterQuery.Operator.GTE, "200"),
                            rule(DefaultFilterQuery.Field.AGE_MINUTES, DefaultFilterQuery.Operator.GTE, "60"),
                            rule(DefaultFilterQuery.Field.RISK_SCORE, DefaultFilterQuery.Operator.LTE, "69")));
        };
        MarketListingQuery listing = new MarketListingQuery() {
            @Override
            public ListingResult list(ListingRequest request) {
                throw new AssertionError("The cycle never reads the screen list");
            }

            @Override
            public List<ListedToken> select(SelectionRequest request) {
                listingReads.incrementAndGet();
                if (listingFailure != null) {
                    throw listingFailure;
                }
                return List.of();
            }

            @Override
            public List<SourceStatus> sources() {
                return List.of();
            }
        };
        return new DiscoverySelectionReader(
                mock(JdbcBotRepository.class),
                filters,
                new CycleMarketReader(null, listing, null),
                // 261201-bot-delete-discovery U3: these bots are PAPER and never read the block list of the REAL.
                null,
                mock(JdbcClient.class, RETURNS_DEEP_STUBS),
                Clock.fixed(NOW, ZoneOffset.UTC),
                mock(PlatformTransactionManager.class),
                Duration.ofSeconds(1));
    }

    private static DefaultFilterQuery.Rule rule(
            DefaultFilterQuery.Field field, DefaultFilterQuery.Operator operator, String value) {
        return new DefaultFilterQuery.Rule(field, operator, new BigDecimal(value));
    }

    private static Bot bot(TokenSelection selection) {
        return new Bot(
                UUID.randomUUID(),
                new TenantScope(UUID.randomUUID(), UUID.randomUUID()),
                "Bot de teste",
                StrategyId.MOMENTUM_VOLUME,
                "v1",
                Map.of(),
                selection,
                Optional.empty(),
                BotStatus.of(BotState.ACTIVE),
                0,
                4,
                Optional.of(1),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                NOW,
                NOW,
                0,
                BotMarket.PAPER);
    }
}
