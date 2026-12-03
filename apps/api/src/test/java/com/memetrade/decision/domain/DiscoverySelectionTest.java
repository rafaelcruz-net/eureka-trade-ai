package com.memetrade.decision.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.decision.api.SelectionInput;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionResult;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketListingQuery.ListedRisk;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.MarketListingQuery.Position;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.SourceRef;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.UnknownReason;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Step 5 of 261201-bot-delete-discovery U1, written BEFORE the code from the business rules (US1.3, US1.5; BR2.1, BR2.2,
 * BR2.3, BR2.7, BR2.8, BR2.9; NFR5.6, NFR5.7, NFR5.8). The candidates come from a recorded fixture
 * ({@code discovery/listing-v1.json}, synthetic mints only); the rules are the default filter v1 (BR3.1).
 */
class DiscoverySelectionTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final SourceRef SOURCE = new SourceRef("simulated", "Simulada", true);

    private static final List<SelectionRule> FILTER_V1 = List.of(
            rule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, "50000"),
            rule(SelectionRule.Field.VOLUME_24H, SelectionRule.Operator.GTE, "100000"),
            rule(SelectionRule.Field.HOLDERS, SelectionRule.Operator.GTE, "200"),
            rule(SelectionRule.Field.AGE_MINUTES, SelectionRule.Operator.GTE, "60"),
            rule(SelectionRule.Field.RISK_SCORE, SelectionRule.Operator.LTE, "69"));

    private final Fixture fixture = Fixture.load("/discovery/listing-v1.json");

    /** BR2.1: every rule with inclusive bounds; the token exactly on every bound passes, one cent below does not. */
    @Test
    void everyRuleOfTheFilterHasInclusiveBounds() {
        SelectionResult result = DiscoverySelection.select(discovery(fixture.tokens(), List.of()));

        assertThat(mints(result))
                .contains("DiscEdge1111111111111111111111111111111111")
                .doesNotContain(
                        "DiscLowLiq11111111111111111111111111111111",
                        "DiscHighRisk111111111111111111111111111111",
                        "DiscYoung11111111111111111111111111111111");
    }

    /** BR2.3: unknown, stale, divergent or unassessed: the token stays out of the discovery. */
    @Test
    void unknownStaleDivergentOrUnassessedTokensStayOut() {
        SelectionResult result = DiscoverySelection.select(discovery(fixture.tokens(), List.of()));

        assertThat(mints(result))
                .containsExactly(
                        "DiscGood0111111111111111111111111111111111", "DiscEdge1111111111111111111111111111111111");
        assertThat(result.selected())
                .allSatisfy(token -> assertThat(token.fields().values())
                        .allMatch(field -> field.value() instanceof MarketValue.Known known && !known.stale()));
    }

    /** BR2.2: at most 10, by liquidity descending and the mint as tie-breaker. */
    @Test
    void atMostTenByLiquidityDescendingThenMint() {
        List<ListedToken> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            String liquidity = i < 2 ? "300000" : String.valueOf(100000 + i * 1000);
            many.add(good("DiscMany" + (char) ('A' + i) + "111111111111111111111111111111111", liquidity));
        }

        SelectionResult result = DiscoverySelection.select(discovery(many, List.of()));

        assertThat(result.selected()).hasSize(DiscoverySelection.MAX_SELECTED);
        assertThat(mints(result).subList(0, 3))
                .containsExactly(
                        "DiscManyA111111111111111111111111111111111",
                        "DiscManyB111111111111111111111111111111111",
                        "DiscManyL111111111111111111111111111111111");
        assertThat(mints(result)).doesNotContain("DiscManyC111111111111111111111111111111111");
    }

    /** BR2.7, US1.5: an open position outside the selection is evaluated for exit only; inside it, once as SELECTED. */
    @Test
    void openPositionsOutsideTheSelectionAreExitOnly() {
        TokenId outside = token("DiscHeld01111111111111111111111111111111111");
        TokenId inside = token("DiscGood0111111111111111111111111111111111");

        SelectionResult result = DiscoverySelection.select(discovery(fixture.tokens(), List.of(outside, inside)));

        assertThat(result.exitOnly()).containsExactly(outside);
        assertThat(result.marks()).containsEntry(inside, SelectionResult.Mark.SELECTED);
        assertThat(result.marks()).containsEntry(outside, SelectionResult.Mark.EXIT_ONLY);
        assertThat(result.tokens()).doesNotHaveDuplicates().endsWith(outside);
    }

    /** NFR5.8: a BUY for an EXIT_ONLY mint is discarded before the barrier and counted. */
    @Test
    void aBuyForAnExitOnlyMintIsDiscardedAndCounted() {
        TokenId held = token("DiscHeld01111111111111111111111111111111111");
        SelectionResult result = DiscoverySelection.select(discovery(List.of(), List.of(held)));
        DecisionOutcome buy = new DecisionOutcome(
                DecisionAction.BUY,
                Optional.of(held),
                Optional.empty(),
                Optional.empty(),
                Optional.of(BigDecimal.ONE),
                List.of(),
                "compra",
                fixture.snapshotAt().plusSeconds(300));

        DiscoverySelection.Guarded guarded = DiscoverySelection.guard(buy, result);

        assertThat(guarded.buyDiscarded()).isTrue();
        assertThat(guarded.outcome().action()).isEqualTo(DecisionAction.NO_TRADE);
        assertThat(guarded.outcome().isOrder()).isFalse();
    }

    /** NFR5.8: a SELL of an EXIT_ONLY mint and a BUY of a SELECTED mint pass unchanged. */
    @Test
    void aSellOfAnExitOnlyMintAndABuyOfASelectedMintPass() {
        TokenId held = token("DiscHeld01111111111111111111111111111111111");
        TokenId good = token("DiscGood0111111111111111111111111111111111");
        SelectionResult result = DiscoverySelection.select(discovery(fixture.tokens(), List.of(held)));

        assertThat(DiscoverySelection.guard(order(DecisionAction.SELL, held), result)
                        .buyDiscarded())
                .isFalse();
        DiscoverySelection.Guarded buy = DiscoverySelection.guard(order(DecisionAction.BUY, good), result);
        assertThat(buy.buyDiscarded()).isFalse();
        assertThat(buy.outcome().action()).isEqualTo(DecisionAction.BUY);
    }

    /** NFR5.6: a candidate of the database the domain refuses is counted as a divergence, never selected. */
    @Test
    void aCandidateTheDomainRefusesIsCountedAsADivergence() {
        SelectionResult result = DiscoverySelection.select(discovery(fixture.tokens(), List.of()));

        assertThat(result.mismatches()).isEqualTo(fixture.tokens().size() - 2);
    }

    /** NFR5.7: an unavailable read or a changed selection gives only exits, whatever the candidates. */
    @Test
    void anUnavailableReadOrAChangedSelectionGivesOnlyExits() {
        TokenId held = token("DiscHeld01111111111111111111111111111111111");
        for (SelectionStatus status : List.of(
                SelectionStatus.FILTER_UNAVAILABLE,
                SelectionStatus.LISTING_UNAVAILABLE,
                SelectionStatus.SELECTION_CHANGED)) {
            SelectionInput input = new SelectionInput(
                    SelectionKind.DISCOVERY,
                    status,
                    Optional.empty(),
                    FILTER_V1,
                    List.of(),
                    fixture.tokens(),
                    List.of(held),
                    fixture.snapshotAt());

            SelectionResult result = DiscoverySelection.select(input);

            assertThat(result.status()).isEqualTo(status);
            assertThat(result.selected()).isEmpty();
            assertThat(result.tokens()).containsExactly(held);
        }
    }

    /** BR2.8: no candidate passes and no position: nothing to evaluate, so no buy. */
    @Test
    void anEmptySelectionEvaluatesNoTokenAndNeverBuys() {
        SelectionResult result = DiscoverySelection.select(discovery(List.of(), List.of()));

        assertThat(result.selected()).isEmpty();
        assertThat(result.tokens()).isEmpty();
        assertThat(new DecisionEngine().decide(request(List.of())).action()).isEqualTo(DecisionAction.NO_TRADE);
    }

    /** BR4.4: a TOKENS bot keeps the behaviour of today (explicit tokens first, rules as the complement). */
    @Test
    void aTokensBotKeepsTheResolverOfToday() {
        TokenId explicit = token("DiscExplicit111111111111111111111111111111");
        SelectionInput input = new SelectionInput(
                SelectionKind.TOKENS,
                SelectionStatus.READ,
                Optional.empty(),
                List.of(rule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, "450000")),
                List.of(explicit),
                fixture.tokens(),
                List.of(),
                fixture.snapshotAt());

        SelectionResult result = DiscoverySelection.select(input);

        assertThat(result.tokens()).first().isEqualTo(explicit);
        assertThat(result.tokens()).contains(token("DiscYoung11111111111111111111111111111111"));
    }

    // ----- helpers -----

    private SelectionInput discovery(List<ListedToken> candidates, List<TokenId> positions) {
        return new SelectionInput(
                SelectionKind.DISCOVERY,
                SelectionStatus.READ,
                Optional.of(1),
                FILTER_V1,
                List.of(),
                candidates,
                positions,
                fixture.snapshotAt());
    }

    private DecisionOutcome order(DecisionAction action, TokenId token) {
        return new DecisionOutcome(
                action,
                Optional.of(token),
                Optional.empty(),
                action == DecisionAction.SELL ? Optional.of(ExitReason.TAKE_PROFIT) : Optional.empty(),
                Optional.of(BigDecimal.ONE),
                List.of(),
                "ordem",
                fixture.snapshotAt().plusSeconds(300));
    }

    private DecisionRequest request(List<TokenInputs> tokens) {
        return new DecisionRequest(
                StrategyId.MOMENTUM_VOLUME,
                "1",
                Map.of("windowMinutes", new BigDecimal("15"), "buyFractionPct", new BigDecimal("10")),
                1,
                new BigDecimal("100"),
                new BigDecimal("1000"),
                tokens,
                List.of(),
                fixture.snapshotAt(),
                fixture.snapshotAt());
    }

    private ListedToken good(String mint, String liquidity) {
        Map<MarketField, ResolvedField> fields = new EnumMap<>(MarketField.class);
        fields.put(MarketField.LIQUIDITY, known(liquidity, false));
        fields.put(MarketField.VOLUME_24H, known("900000", false));
        fields.put(MarketField.HOLDERS, known("900", false));
        fields.put(MarketField.CREATED_AT, known("1790000000", false));
        return listed(mint, fields, Optional.of(10));
    }

    private static List<String> mints(SelectionResult result) {
        return result.selected().stream().map(t -> t.token().mint()).toList();
    }

    private static TokenId token(String mint) {
        return new TokenId("solana", mint);
    }

    private static SelectionRule rule(SelectionRule.Field field, SelectionRule.Operator operator, String value) {
        return new SelectionRule(field, operator, new BigDecimal(value));
    }

    private ResolvedField known(String value, boolean stale) {
        return ResolvedField.of(new MarketValue.Known(new BigDecimal(value), SOURCE, fixture.snapshotAt(), stale));
    }

    private static ListedToken listed(String mint, Map<MarketField, ResolvedField> fields, Optional<Integer> risk) {
        ListedRisk listedRisk = risk.isPresent()
                ? new ListedRisk(Optional.of("AVAILABLE"), risk, Optional.of("LOW"), Optional.empty(), Optional.of(1))
                : new ListedRisk(
                        Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
        return new ListedToken(
                token(mint), "DSC", "Disc", fields, listedRisk, new Position(Optional.empty(), mint, "solana"));
    }

    /** The recorded candidates of {@code discovery/listing-v1.json}. */
    private record Fixture(Instant snapshotAt, List<ListedToken> tokens) {

        static Fixture load(String resource) {
            try (InputStream in = DiscoverySelectionTest.class.getResourceAsStream(resource)) {
                JsonNode root = JSON.readTree(in);
                Instant at = Instant.parse(root.get("snapshotAt").asText());
                List<ListedToken> tokens = new ArrayList<>();
                root.get("tokens").forEach(node -> tokens.add(token(node, at)));
                return new Fixture(at, List.copyOf(tokens));
            } catch (IOException failure) {
                throw new IllegalStateException("The recorded fixture could not be read", failure);
            }
        }

        private static ListedToken token(JsonNode node, Instant at) {
            Set<String> stale = names(node.get("stale"));
            Set<String> divergent = names(node.get("divergent"));
            Map<MarketField, ResolvedField> fields = new EnumMap<>(MarketField.class);
            field(fields, MarketField.LIQUIDITY, node.get("liquidity"), stale, divergent, at);
            field(fields, MarketField.VOLUME_24H, node.get("volume24h"), stale, divergent, at);
            field(fields, MarketField.HOLDERS, node.get("holders"), stale, divergent, at);
            field(fields, MarketField.CREATED_AT, node.get("createdAt"), stale, divergent, at);
            JsonNode risk = node.get("risk");
            Optional<Integer> score = risk == null || risk.isNull() ? Optional.empty() : Optional.of(risk.asInt());
            return listed(node.get("mint").asText(), fields, score);
        }

        private static void field(
                Map<MarketField, ResolvedField> fields,
                MarketField field,
                JsonNode value,
                Set<String> stale,
                Set<String> divergent,
                Instant at) {
            if (value == null || value.isNull()) {
                fields.put(
                        field,
                        ResolvedField.of(new MarketValue.Unknown(UnknownReason.NOT_PROVIDED, Optional.of(SOURCE))));
                return;
            }
            MarketValue.Known known =
                    new MarketValue.Known(new BigDecimal(value.asText()), SOURCE, at, stale.contains(field.name()));
            fields.put(field, new ResolvedField(known, divergent.contains(field.name()), List.of(known)));
        }

        private static Set<String> names(JsonNode array) {
            Set<String> names = new HashSet<>();
            if (array != null) {
                array.forEach(name -> names.add(name.asText()));
            }
            return names;
        }
    }
}
