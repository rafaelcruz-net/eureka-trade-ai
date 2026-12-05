package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.realexecution.api.CloseQuantitySource.Quantity;
import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.PositionClose;
import com.memetrade.realexecution.api.PositionExitGuard;
import com.memetrade.testsupport.OutboxEvents;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 7, written BEFORE the code (rules.md BR1.6 to BR1.9; reliability-design.md RD-1
 * to RD-3; security-design.md SD-2; NFR3.4, NFR3.5, NFR4.13, NFR4.15): the job of the closing creates one sale per item
 * with the key {@code requestId:mint}, never a second one, sells at most the quantity of the bot, makes every item end
 * (each wait ends after 10 minutes with its reason) and sells one mint at a time, in the order of the mint.
 */
class CloseRequestJobIT extends AbstractRealCloseIT {

    private static final PositionExitGuard READY = (tenant, user, mint) -> PositionExitGuard.ExitRelease.READY;

    @Test
    void oneSalePerItemWithTheKeyOfTheRequestAndTheMintAndNeverASecondOne() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);

        job(source).runOnce();
        job(source).runOnce();

        List<Map<String, Object>> orders = orders(requestId);
        assertThat(orders).hasSize(1);
        assertThat(orders.getFirst())
                .containsEntry("idempotency_key", requestId + ":" + stopped.mint())
                .containsEntry("origin", "CLOSE_REQUEST")
                .containsEntry("bot_id", stopped.botId())
                .containsEntry("close_request_id", requestId)
                .containsEntry("input_base_units", UNITS);
        assertThat(source.insideTransaction).hasValue(0);
    }

    @Test
    void theQuantityIsThePlannedOneLimitedByWhatTheBotHasNow() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);

        job(new CountingSource().available(stopped.mint(), UNITS / 4)).runOnce();

        assertThat(orders(requestId).getFirst()).containsEntry("input_base_units", UNITS / 4);
    }

    @Test
    void theClosingOfOneBotNeverSellsTheTokensOfAnotherBotOfThePersonInTheSameMint() {
        Stopped stopped = stoppedWith(UNITS);
        UUID other = realBotRow(stopped.setup().tenantId(), stopped.setup().userId());
        stopped.seed().buy(other, stopped.mint(), 3 * UNITS, 300_000_000L, 5_000);
        UUID requestId = request(stopped, UNITS);

        job(new CountingSource().available(stopped.mint(), UNITS)).runOnce();

        assertThat(orders(requestId).getFirst())
                .as("the wallet holds 4x, the bot only 1x")
                .containsEntry("input_base_units", UNITS);
    }

    @Test
    void aQuantityOfZeroEndsTheItemAsNothingToSellAndTheRequestCompletes() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);

        job(new CountingSource().available(stopped.mint(), 0)).runOnce();

        assertThat(orders(requestId)).isEmpty();
        assertThat(item(requestId, stopped.mint())).isEqualTo("true|NOTHING_TO_SELL|false|-");
        assertThat(status(stopped, requestId).status()).isEqualTo(CloseRequestStatus.RequestStatus.COMPLETED);
        assertThat(outcomes(requestId)).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_CLOSE_FINISHED", "real-close-request:" + requestId))
                .isEqualTo(1);
    }

    @Test
    void theGuardOfTheExitsReadyButNothingLeftInTheWalletEndsTheItemAsNothingToSell() {
        Stopped stopped = stoppedWith(0);
        UUID requestId = request(stopped, UNITS);

        job(new CountingSource().available(stopped.mint(), UNITS)).runOnce();

        assertThat(orders(requestId)).isEmpty();
        assertThat(item(requestId, stopped.mint())).startsWith("true|NOTHING_TO_SELL");
    }

    @Test
    void theRealSwitchedOffMakesTheItemWaitAndAfter10MinutesItEndsWithRealDisabled() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);

        job(source, false, READY, "job-a").runOnce();
        assertThat(item(requestId, stopped.mint())).isEqualTo("false|-|true|REAL_DISABLED");
        clock.advance(Duration.ofMinutes(9));
        job(source, false, READY, "job-a").runOnce();
        assertThat(item(requestId, stopped.mint())).startsWith("false|");
        clock.advance(Duration.ofMinutes(1));
        job(source, false, READY, "job-a").runOnce();

        assertThat(item(requestId, stopped.mint())).isEqualTo("true|REAL_DISABLED|true|REAL_DISABLED");
        assertThat(orders(requestId)).isEmpty();
        assertThat(source.calls).as("with the REAL off nothing is read").hasValue(0);
        CloseRequestStatus status = status(stopped, requestId);
        assertThat(status.status()).isEqualTo(CloseRequestStatus.RequestStatus.PARTIALLY_FAILED);
        assertThat(status.positions().getFirst().failureReason()).contains("REAL_DISABLED");
    }

    @Test
    void anUnavailableReadOfThePositionsWaitsAndEndsWithPositionsUnavailable() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source =
                new CountingSource().answer(stopped.mint(), new Quantity.Unavailable("BUDGET_EXCEEDED"));

        job(source).runOnce();
        clock.advance(Duration.ofMinutes(10));
        job(source).runOnce();

        assertThat(item(requestId, stopped.mint())).startsWith("true|POSITIONS_UNAVAILABLE");
        assertThat(orders(requestId)).isEmpty();
    }

    @Test
    void anotherOrderOfTheBotMakesTheItemWaitAndEndWithBotOrderInProgress() {
        Stopped stopped = stoppedWith(UNITS);
        CloseRequestRows.order(
                jdbc,
                stopped.setup(),
                stopped.botId(),
                "BOT",
                null,
                com.memetrade.testsupport.SyntheticIds.mint(),
                "QUOTED");
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);

        job(source).runOnce();
        assertThat(item(requestId, stopped.mint())).isEqualTo("false|-|true|BOT_ORDER_IN_PROGRESS");
        clock.advance(Duration.ofMinutes(10));
        job(source).runOnce();

        assertThat(item(requestId, stopped.mint())).startsWith("true|BOT_ORDER_IN_PROGRESS");
        assertThat(orders(requestId)).isEmpty();
    }

    @Test
    void anotherSaleOfTheSameTokenOfThePersonMakesTheItemWaitAndEndWithOtherSaleInProgress() {
        Stopped stopped = stoppedWith(UNITS);
        UUID other = realBotRow(stopped.setup().tenantId(), stopped.setup().userId());
        CloseRequestRows.order(jdbc, stopped.setup(), other, "BOT", null, stopped.mint(), "QUOTED");
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);

        job(source).runOnce();
        assertThat(item(requestId, stopped.mint())).isEqualTo("false|-|true|OTHER_SALE_IN_PROGRESS");
        clock.advance(Duration.ofMinutes(10));
        job(source).runOnce();

        assertThat(item(requestId, stopped.mint())).startsWith("true|OTHER_SALE_IN_PROGRESS");
    }

    @Test
    void theGuardOfTheExitsAnsweringWaitMakesTheItemWaitAndEndWithExitGuardWait() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        PositionExitGuard waiting = (tenant, user, mint) -> PositionExitGuard.ExitRelease.WAIT;

        job(source, true, waiting, "job-a").runOnce();
        assertThat(item(requestId, stopped.mint())).isEqualTo("false|-|true|EXIT_GUARD_WAIT");
        clock.advance(Duration.ofMinutes(10));
        job(source, true, waiting, "job-a").runOnce();

        assertThat(item(requestId, stopped.mint())).startsWith("true|EXIT_GUARD_WAIT");
        assertThat(orders(requestId)).isEmpty();
    }

    @Test
    void anEndedItemNeverGetsASaleLater() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        job(source, false, READY, "job-a").runOnce();
        clock.advance(Duration.ofMinutes(10));
        job(source, false, READY, "job-a").runOnce();

        job(source).runOnce();

        assertThat(orders(requestId)).isEmpty();
    }

    @Test
    void theSalesGoOneAtATimeInTheOrderOfTheMint() {
        Stopped stopped = stoppedWith(UNITS);
        String second = token("0.0002", 6, 5);
        stopped.seed().buy(stopped.botId(), second, UNITS, 100_000_000L, 5_000);
        String low = stopped.mint().compareTo(second) < 0 ? stopped.mint() : second;
        String high = low.equals(second) ? stopped.mint() : second;
        UUID requestId = request(
                stopped.setup(),
                stopped.botId(),
                List.of(new PositionClose.Item(high, UNITS), new PositionClose.Item(low, UNITS)));
        CountingSource source = new CountingSource().available(low, UNITS).available(high, UNITS);

        job(source).runOnce();

        assertThat(orders(requestId)).hasSize(1);
        assertThat(orders(requestId).getFirst()).containsEntry("idempotency_key", requestId + ":" + low);
        assertThat(item(requestId, high))
                .as("the sale of this request in progress is not a wait of the next item")
                .isEqualTo("false|-|false|-");

        settle(orderOf(requestId, low), UNITS);
        job(source).runOnce();

        assertThat(orders(requestId)).hasSize(2);
        assertThat(orders(requestId).get(1)).containsEntry("idempotency_key", requestId + ":" + high);
    }

    @Test
    void anAmbiguousSaleIsNeverRepeatedAndKeepsThePositionClosing() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        job(source).runOnce();
        driver.runOnce();
        assertThat(state(orderOf(requestId, stopped.mint()))).isEqualTo("SENT");
        jdbc.sql("update real_order set state = 'AMBIGUOUS' where close_request_id = :r")
                .param("r", requestId)
                .update();

        job(source).runOnce();
        clock.advance(Duration.ofMinutes(15));
        job(source).runOnce();

        assertThat(orders(requestId)).hasSize(1);
        CloseRequestStatus status = status(stopped, requestId);
        assertThat(status.status()).isEqualTo(CloseRequestStatus.RequestStatus.OPEN);
        assertThat(status.positions().getFirst().status()).isEqualTo(CloseRequestStatus.PositionStatus.CLOSING);
    }

    @Test
    void aConfirmedSaleCompletesTheRequestOnceWithOneFinishedEvent() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        job(source).runOnce();

        settle(orderOf(requestId, stopped.mint()), UNITS);
        job(source).runOnce();
        job(source).runOnce();

        assertThat(status(stopped, requestId).status()).isEqualTo(CloseRequestStatus.RequestStatus.COMPLETED);
        assertThat(outcomes(requestId)).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_CLOSE_FINISHED", "real-close-request:" + requestId))
                .isEqualTo(1);
    }

    @Test
    void aSaleCancelledByTheLiquidationLeavesThePositionFailedWithItsCode() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        job(source).runOnce();

        port.cancelUnsent(
                com.memetrade.realexecution.api.CancelScope.user(
                        stopped.setup().tenantId(), stopped.setup().userId()),
                com.memetrade.realexecution.api.RealFailureCode.LIQUIDATION);
        job(source).runOnce();

        CloseRequestStatus status = status(stopped, requestId);
        assertThat(status.positions().getFirst())
                .isEqualTo(new CloseRequestStatus.Position(
                        stopped.mint(),
                        CloseRequestStatus.PositionStatus.FAILED,
                        java.util.Optional.of("LIQUIDATION"),
                        UNITS));
        assertThat(status.status()).isEqualTo(CloseRequestStatus.RequestStatus.PARTIALLY_FAILED);
        assertThat(orders(requestId)).as("a cancelled sale is never repeated").hasSize(1);
    }

    /**
     * SD-3 "TxSigner" (BR3.3; NFR3.8): the policy of the TxSigner does not change for a close request. A sale whose
     * minimum output is below the quote minus the slippage is refused by the TxSigner (here its double answers the
     * refusal of its policy): the order ends FAILED with SIGNING_REFUSED, nothing is sent, and the position is FAILED.
     */
    @Test
    void aSaleRefusedByThePolicyOfTheTxSignerEndsFailedSigningRefusedWithoutAnySend() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        job(new CountingSource().available(stopped.mint(), UNITS)).runOnce();
        signer.swapRefusal = "MIN_OUT_BELOW_QUOTE";

        driver.runOnce();

        UUID order = orderOf(requestId, stopped.mint());
        assertThat(state(order)).isEqualTo("FAILED");
        assertThat(failureCode(order)).isEqualTo("SIGNING_REFUSED");
        assertThat(chain.totalSends()).isZero();
        assertThat(status(stopped, requestId).positions().getFirst())
                .isEqualTo(new CloseRequestStatus.Position(
                        stopped.mint(),
                        CloseRequestStatus.PositionStatus.FAILED,
                        java.util.Optional.of("SIGNING_REFUSED"),
                        UNITS));
    }

    private CloseRequestStatus status(Stopped stopped, UUID requestId) {
        return positionClose
                .status(stopped.setup().tenantId(), stopped.botId(), requestId)
                .orElseThrow();
    }
}
