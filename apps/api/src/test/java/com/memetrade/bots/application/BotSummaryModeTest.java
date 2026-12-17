package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.StrategyTemplate;
import com.memetrade.bots.domain.StrategyTemplates;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.marketdata.api.TokenId;
import io.swagger.v3.oas.annotations.media.Schema;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * 261121-paper-real-unico U1, Step 14 (BR1.3, ADR-009, AC2.4.1 to AC2.4.3): the deprecated {@code mode} of every
 * answer that carries a bot is always its {@code market}, for PAPER and REAL; {@code mode} stays present.
 */
class BotSummaryModeTest {

    private static final Instant NOW = Instant.parse("2026-11-21T12:00:00Z");

    @ParameterizedTest
    @EnumSource(BotMarket.class)
    void theModeOfTheSummaryIsTheMarketOfTheBot(BotMarket market) {
        BotSummaryView summary = BotSummaryView.of(bot(market, BotState.DRAFT), NOW);

        assertThat(summary.mode()).isEqualTo(market.name());
        assertThat(summary.market()).isEqualTo(market.name());
    }

    @Test
    void aRealBotIsNeverReportedAsPaper() {
        BotSummaryView summary = BotSummaryView.of(bot(BotMarket.REAL, BotState.ACTIVE), NOW);

        assertThat(summary.mode()).isEqualTo("REAL").isNotEqualTo("PAPER");
    }

    @Test
    void theModeStaysPresentInTheSummary() {
        assertThat(Arrays.stream(BotSummaryView.class.getRecordComponents()).map(RecordComponent::getName))
                .contains("mode", "market");
    }

    @Test
    void aRealBotWithoutLimitsHasNoLimitsVersionInItsSummary() {
        BotSummaryView summary = BotSummaryView.of(bot(BotMarket.REAL, BotState.VALIDATED), NOW);

        assertThat(summary.limitsVersion()).isNull();
        assertThat(summary.state()).isEqualTo(BotState.VALIDATED);
    }

    @Test
    void theStateOfTheBotIsCarriedWhateverTheMarket() {
        assertThat(BotSummaryView.of(bot(BotMarket.PAPER, BotState.ACTIVE), NOW).state())
                .isEqualTo(BotState.ACTIVE);
        assertThat(BotSummaryView.of(bot(BotMarket.REAL, BotState.STOPPED), NOW).state())
                .isEqualTo(BotState.STOPPED);
    }

    /** 261213-canvas-fidelity U3 (BR1.8): the summary carries the kind of the selection the bot already has. */
    @ParameterizedTest
    @EnumSource(BotMarket.class)
    void theSelectionKindIsTheKindOfTheSelectionOfTheBot(BotMarket market) {
        TokenId token = new TokenId("solana", "TokenMint1111111111111111111111111111111111");
        SelectionRule rule =
                new SelectionRule(SelectionRule.Field.LIQUIDITY, SelectionRule.Operator.GTE, new BigDecimal("1000"));

        assertThat(summaryWith(market, new TokenSelection(SelectionKind.DISCOVERY, List.of(), List.of()))
                        .selectionKind())
                .isEqualTo("DISCOVERY");
        assertThat(summaryWith(market, new TokenSelection(SelectionKind.CUSTOM_RULES, List.of(), List.of(rule)))
                        .selectionKind())
                .isEqualTo("CUSTOM_RULES");
        assertThat(summaryWith(market, new TokenSelection(SelectionKind.TOKENS, List.of(token), List.of()))
                        .selectionKind())
                .isEqualTo("TOKENS");
    }

    @Test
    void aNewDraftIsSummarisedAsDiscovery() {
        BotSummaryView summary = BotSummaryView.of(bot(BotMarket.PAPER, BotState.DRAFT), NOW);

        assertThat(summary.selectionKind()).isEqualTo("DISCOVERY");
    }

    /** 261216-web-canvas-fidelity U2 (C1, BR2.4): only the list fills lastOrder; every other summary omits it. */
    @Test
    void theSummaryOmitsTheLastOrderAndOnlyTheListAddsIt() {
        BotSummaryView summary = BotSummaryView.of(bot(BotMarket.REAL, BotState.ACTIVE), NOW);

        assertThat(summary.lastOrder()).isNull();
        assertThat(summary.withLastOrder(BotLastOrderView.at(NOW)).lastOrder())
                .isEqualTo(new BotLastOrderView.At("AT", NOW));
        assertThat(summary.withLastOrder(BotLastOrderView.NONE))
                .usingRecursiveComparison()
                .ignoringFields("lastOrder")
                .isEqualTo(summary);
    }

    @Test
    void aSelectionReadWithoutAKindIsSummarisedByTheDerivedKind() {
        TokenId token = new TokenId("solana", "TokenMint1111111111111111111111111111111111");

        assertThat(summaryWith(BotMarket.PAPER, new TokenSelection(List.of(token), List.of()))
                        .selectionKind())
                .isEqualTo("TOKENS");
    }

    @Test
    void theAllowableValuesOfTheSelectionKindAreExactlyTheKindsOfTheDomain() throws Exception {
        // 261216-web-canvas-fidelity U2 (C1): lastOrder came after selectionKind, the last component of the record.
        assertThat(Arrays.stream(BotSummaryView.class.getRecordComponents()).map(RecordComponent::getName))
                .endsWith("selectionKind", "lastOrder");
        Schema schema = BotSummaryView.class.getDeclaredField("selectionKind").getAnnotation(Schema.class);

        assertThat(schema).isNotNull();
        assertThat(schema.allowableValues())
                .containsExactlyInAnyOrder(
                        Arrays.stream(SelectionKind.values()).map(Enum::name).toArray(String[]::new));
        assertThat(schema.requiredMode()).isNotEqualTo(Schema.RequiredMode.REQUIRED);
    }

    private static BotSummaryView summaryWith(BotMarket market, TokenSelection selection) {
        Bot base = bot(market, BotState.ACTIVE);
        return BotSummaryView.of(base.toBuilder().selection(selection).build(), NOW);
    }

    private static Bot bot(BotMarket market, BotState state) {
        StrategyTemplate template = StrategyTemplates.ALL.getFirst();
        return new Bot(
                UUID.randomUUID(),
                new TenantScope(UUID.randomUUID(), UUID.randomUUID()),
                "Robo",
                template.templateId(),
                template.version(),
                template.defaults(),
                TokenSelection.empty(),
                Optional.empty(),
                BotStatus.of(state),
                0,
                1,
                Optional.empty(),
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
