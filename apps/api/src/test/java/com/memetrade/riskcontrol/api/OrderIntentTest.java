package com.memetrade.riskcontrol.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.SyntheticIds;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 3, written BEFORE the code (security-design.md SD-3; rules.md BR1.6): the sale
 * of a close request is a SELL of a bot with a decision that is the same for the same request and mint, so a repeated
 * evaluation meets the recorded one ({@code uq_real_risk_evaluation_decision}).
 */
class OrderIntentTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();
    private static final UUID BOT = UUID.randomUUID();

    @Test
    void theSaleOfACloseRequestIsASellOfTheBotWithItsOrigin() {
        String mint = SyntheticIds.mint();
        UUID request = UUID.randomUUID();

        OrderIntent intent = OrderIntent.closeRequestSell(TENANT, USER, BOT, request, mint, 7);

        assertThat(intent.origin()).isEqualTo(OrderOrigin.CLOSE_REQUEST);
        assertThat(intent.side()).isEqualTo(OrderSide.SELL);
        assertThat(intent.botId()).isEqualTo(BOT);
        assertThat(intent.tokenBaseUnits()).isEqualTo(7L);
        assertThat(intent.inputLamports()).isNull();
        assertThat(intent.isBuy()).isFalse();
    }

    @Test
    void theDecisionIsDeterministicByRequestAndMint() {
        String mint = SyntheticIds.mint();
        UUID request = UUID.randomUUID();

        UUID first = OrderIntent.closeRequestSell(TENANT, USER, BOT, request, mint, 7)
                .decisionId();
        UUID again = OrderIntent.closeRequestSell(TENANT, USER, BOT, request, mint, 3)
                .decisionId();

        assertThat(first)
                .isEqualTo(again)
                .isEqualTo(UUID.nameUUIDFromBytes(
                        ("CLOSE_REQUEST:" + request + ":" + mint).getBytes(StandardCharsets.UTF_8)))
                .isEqualTo(OrderIntent.closeRequestDecision(request, mint));
        assertThat(OrderIntent.closeRequestSell(TENANT, USER, BOT, UUID.randomUUID(), mint, 7)
                        .decisionId())
                .isNotEqualTo(first);
        assertThat(OrderIntent.closeRequestSell(TENANT, USER, BOT, request, SyntheticIds.mint(), 7)
                        .decisionId())
                .isNotEqualTo(first);
    }

    @Test
    void aCloseRequestOnlySellsAndAlwaysCarriesItsBotAndItsDecision() {
        String mint = SyntheticIds.mint();

        assertThatThrownBy(() -> new OrderIntent(
                        TENANT,
                        USER,
                        BOT,
                        UUID.randomUUID(),
                        OrderOrigin.CLOSE_REQUEST,
                        OrderSide.BUY,
                        "solana",
                        mint,
                        1_000L,
                        null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OrderIntent(
                        TENANT,
                        USER,
                        null,
                        UUID.randomUUID(),
                        OrderOrigin.CLOSE_REQUEST,
                        OrderSide.SELL,
                        "solana",
                        mint,
                        null,
                        1L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OrderIntent(
                        TENANT, USER, BOT, null, OrderOrigin.CLOSE_REQUEST, OrderSide.SELL, "solana", mint, null, 1L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OrderIntent.closeRequestSell(TENANT, USER, BOT, UUID.randomUUID(), mint, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theOriginsOfTodayKeepTheirRules() {
        String mint = SyntheticIds.mint();

        assertThat(OrderIntent.userLiquidation(TENANT, USER, mint, 1).origin()).isEqualTo(OrderOrigin.USER_LIQUIDATION);
        assertThat(OrderIntent.botSell(TENANT, USER, BOT, UUID.randomUUID(), mint, 1)
                        .origin())
                .isEqualTo(OrderOrigin.BOT);
        assertThatThrownBy(() -> new OrderIntent(
                        TENANT,
                        USER,
                        null,
                        null,
                        OrderOrigin.USER_LIQUIDATION,
                        OrderSide.BUY,
                        "solana",
                        mint,
                        1L,
                        null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
