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
import com.memetrade.marketdata.api.SourceStatus;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.riskcontrol.api.BlockedToken;
import com.memetrade.riskcontrol.api.GateDecision;
import com.memetrade.riskcontrol.api.HandOverResult;
import com.memetrade.riskcontrol.api.OrderIntent;
import com.memetrade.riskcontrol.api.RealRiskGate;
import com.memetrade.riskcontrol.api.UnblockResult;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Step 9 of 261201-bot-delete-discovery U3, written BEFORE the code from the business rules (US4.2; BR2.1, BR2.2,
 * BR2.4, BR2.5, BR2.8; reliability-design.md RD-1; security-design.md SD-3): the read before the cycle of a REAL bot
 * in discovery reads the default filter, then the block list (only the mints of solana), then the candidates without
 * the blocked mints, and stops at the first step that fails with the state of that step. Every other bot never reads
 * the list. Doubles only: a fake {@link RealRiskGate} that returns mints or fails, and a listing that records what it
 * was asked.
 */
class RealDiscoverySelectionReaderTest {

    private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");
    private static final SelectionRule LIQUIDITY =
            new SelectionRule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, new BigDecimal("1"));
    private static final String BLOCKED_A = "BlockA1111111111111111111111111111111111";
    private static final String BLOCKED_B = "BlockB1111111111111111111111111111111111";

    private final List<String> steps = new CopyOnWriteArrayList<>();
    private final List<Set<String>> excludedAsked = new ArrayList<>();
    private RuntimeException filterFailure;
    private RuntimeException listFailure;
    private RuntimeException listingFailure;
    private int excludedCount;

    /** BR2.1, BR2.4: the order filter, list, candidates for a REAL bot in discovery. */
    @Test
    void aRealDiscoveryBotReadsTheFilterThenTheListThenTheCandidates() {
        reader().read(bot(BotMarket.REAL, TokenSelection.empty()));

        assertThat(steps).containsExactly("filter", "blockList", "candidates");
    }

    /** BR2.2: the blocked mints go to the request of the candidates, and the count of the database to the snapshot. */
    @Test
    void theBlockedMintsGoToTheRequestAndTheCountToTheSnapshot() {
        excludedCount = 2;

        SelectionSnapshot snapshot = reader().read(bot(BotMarket.REAL, TokenSelection.empty()));

        assertThat(excludedAsked).containsExactly(Set.of(BLOCKED_A, BLOCKED_B));
        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Read.class, read -> {
            assertThat(read.blockedRemoved()).isEqualTo(2);
            assertThat(read.filterVersion()).contains(1);
        });
    }

    /** BR2.5, NFR2.1: a PAPER bot in discovery never reads the list; nothing is excluded and the count is 0. */
    @Test
    void aPaperDiscoveryBotNeverReadsTheList() {
        excludedCount = 5;

        SelectionSnapshot snapshot = reader().read(bot(BotMarket.PAPER, TokenSelection.empty()));

        assertThat(steps).containsExactly("filter", "candidates");
        assertThat(excludedAsked).containsExactly(Set.of());
        assertThat(snapshot)
                .isInstanceOfSatisfying(SelectionSnapshot.Read.class, read -> assertThat(read.blockedRemoved())
                        .isZero());
    }

    /** BR2.5: a REAL bot with its own rules or chosen tokens keeps the read of the U1, without the list. */
    @Test
    void aRealBotOutsideTheDiscoveryNeverReadsTheList() {
        reader().read(bot(
                BotMarket.REAL, new TokenSelection(SelectionKind.CUSTOM_RULES, List.of(), List.of(LIQUIDITY))));
        reader().read(bot(
                BotMarket.REAL,
                new TokenSelection(
                        SelectionKind.TOKENS,
                        List.of(new TokenId("solana", "Chosen111111111111111111111111111111111")),
                        List.of(LIQUIDITY))));

        assertThat(steps).containsExactly("candidates", "candidates");
        assertThat(excludedAsked).allSatisfy(excluded -> assertThat(excluded).isEmpty());
    }

    /** BR2.4, Q3: the list not read (failure or the deadline) is BLOCKLIST_UNAVAILABLE; the candidates are not read. */
    @Test
    void aFailedListIsBlocklistUnavailableAndTheCandidatesAreNotRead() {
        listFailure = new QueryTimeoutException("statement timeout");
        TokenSelection selection = TokenSelection.empty();

        SelectionSnapshot snapshot = reader().read(bot(BotMarket.REAL, selection));

        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Unavailable.class, unavailable -> {
            assertThat(unavailable.reason()).isEqualTo(SelectionStatus.BLOCKLIST_UNAVAILABLE);
            assertThat(unavailable.fingerprint()).isEqualTo(SelectionSnapshot.Fingerprint.of(selection));
        });
        assertThat(steps).containsExactly("filter", "blockList");
    }

    /** BR2.4: the filter and the list failing together is FILTER_UNAVAILABLE (the first step); the list is not read. */
    @Test
    void theFilterAndTheListFailingTogetherIsFilterUnavailable() {
        filterFailure = new IllegalStateException("filter down");
        listFailure = new IllegalStateException("list down");

        SelectionSnapshot snapshot = reader().read(bot(BotMarket.REAL, TokenSelection.empty()));

        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Unavailable.class, unavailable -> assertThat(
                        unavailable.reason())
                .isEqualTo(SelectionStatus.FILTER_UNAVAILABLE));
        assertThat(steps).containsExactly("filter");
    }

    /** BR2.2, BR2.4: the candidates (or their count) not read after the list is LISTING_UNAVAILABLE, as today. */
    @Test
    void failedCandidatesAfterTheListAreListingUnavailable() {
        listingFailure = new QueryTimeoutException("statement timeout");

        SelectionSnapshot snapshot = reader().read(bot(BotMarket.REAL, TokenSelection.empty()));

        assertThat(snapshot).isInstanceOfSatisfying(SelectionSnapshot.Unavailable.class, unavailable -> assertThat(
                        unavailable.reason())
                .isEqualTo(SelectionStatus.LISTING_UNAVAILABLE));
        assertThat(steps).containsExactly("filter", "blockList", "candidates");
    }

    /** BR2.4, BR2.6: BLOCKLIST_UNAVAILABLE reaches the decision as the status of the input, without candidates. */
    @Test
    void theStatusReachesTheDecisionWithoutCandidatesAndWithTheOpenPositions() {
        listFailure = new IllegalStateException("list down");
        Bot bot = bot(BotMarket.REAL, TokenSelection.empty());
        TokenId held = new TokenId("solana", BLOCKED_A);

        SelectionSnapshot snapshot = reader().read(bot);
        var input = CycleRunner.selectionInput(bot, snapshot, List.of(held));
        var result = com.memetrade.decision.domain.DiscoverySelection.select(input);

        assertThat(input.status()).isEqualTo(SelectionStatus.BLOCKLIST_UNAVAILABLE);
        assertThat(input.candidates()).isEmpty();
        assertThat(result.selected()).isEmpty();
        assertThat(result.exitOnly()).containsExactly(held);
    }

    /** NFR3.8 (OD-2): the failure of the list is logged with the bot, the state and the class only, never its text. */
    @Test
    void theFailureOfTheListNeverLogsAMintAReasonNorAnAuthor() {
        listFailure = new IllegalStateException("blocked " + BLOCKED_A + " by admin-42 because rug pull");
        ch.qos.logback.classic.Logger logger =
                (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(DiscoverySelectionReader.class);
        ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent> appender =
                new ch.qos.logback.core.read.ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            reader().read(bot(BotMarket.REAL, TokenSelection.empty()));
        } finally {
            logger.detachAppender(appender);
        }

        assertThat(appender.list).singleElement().satisfies(event -> assertThat(event.getFormattedMessage())
                .contains("BLOCKLIST_UNAVAILABLE")
                .contains("IllegalStateException")
                .doesNotContain(BLOCKED_A)
                .doesNotContain("admin-42")
                .doesNotContain("rug pull"));
    }

    private DiscoverySelectionReader reader() {
        DefaultFilterQuery filters = () -> {
            steps.add("filter");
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
            public CandidateSelection selectCounted(SelectionRequest request) {
                steps.add("candidates");
                excludedAsked.add(request.excludedMints());
                if (listingFailure != null) {
                    throw listingFailure;
                }
                return new CandidateSelection(List.of(), request.excludedMints().isEmpty() ? 0 : excludedCount);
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
                gate(),
                mock(JdbcClient.class, RETURNS_DEEP_STUBS),
                Clock.fixed(NOW, ZoneOffset.UTC),
                mock(PlatformTransactionManager.class),
                Duration.ofSeconds(1));
    }

    /** A REAL barrier that only answers the block list: two mints, or a failure. */
    private RealRiskGate gate() {
        return new RealRiskGate() {
            @Override
            public Set<String> blockedSolanaMints() {
                steps.add("blockList");
                if (listFailure != null) {
                    throw listFailure;
                }
                return Set.of(BLOCKED_A, BLOCKED_B);
            }

            @Override
            public GateDecision evaluate(OrderIntent intent) {
                throw new AssertionError("the read never evaluates an order");
            }

            @Override
            public HandOverResult handOver(UUID tenantId, UUID approvalId) {
                throw new AssertionError("never");
            }

            @Override
            public <T> T withPersonLock(UUID tenantId, UUID userId, Supplier<T> action) {
                throw new AssertionError("never");
            }

            @Override
            public BlockedToken blockToken(String chain, String mint, String reason, UUID adminId) {
                throw new AssertionError("never");
            }

            @Override
            public UnblockResult unblockToken(String chain, String mint, UUID adminId) {
                throw new AssertionError("never");
            }

            @Override
            public List<BlockedToken> blockedTokens() {
                throw new AssertionError("the read takes only the mints, never the reason nor the author (SD-3)");
            }
        };
    }

    private static DefaultFilterQuery.Rule rule(
            DefaultFilterQuery.Field field, DefaultFilterQuery.Operator operator, String value) {
        return new DefaultFilterQuery.Rule(field, operator, new BigDecimal(value));
    }

    private static Bot bot(BotMarket market, TokenSelection selection) {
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
                market);
    }
}
