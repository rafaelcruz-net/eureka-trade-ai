package com.memetrade.realexecution.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.memetrade.bots.application.RealDecisionStep;
import com.memetrade.bots.web.AbstractRealCloseRoutesIT;
import com.memetrade.botwallet.api.RealChain;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.TestStandings;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U7, Step 6, written before the code (BR3.3, BR3.4; NFR5.4, NFR8.2): the REAL buys of an
 * account blocked at each point between the barrier and the network, and its exits. Here with the registration on; {@link
 * AccountBlockedRealOffIT} repeats everything with it off.
 */
class AccountBlockedRealIT extends AbstractRealCloseRoutesIT {

    private static final long BUY = 50_000_000L;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    @Test
    void theBarrierRefusesTheBuyAndTheQueueDiscardsTheOneItHad() {
        Setup setup = realBot("AUTO_FULL");
        UUID request = pendingBuy(setup, BUY);
        block(setup);

        assertThat(submitBuy(setup)).isEqualTo("REJECTED");
        consumer.runOnce();

        assertThat(decisionState(request)).isEqualTo("DISCARDED:ACCOUNT_RESTRICTED");
        assertThat(jdbc.sql("select state from real_risk_reservation where user_id = :u")
                        .param("u", setup.userId())
                        .query(String.class)
                        .list())
                .as("the reserve comes back and there is no other")
                .containsExactly("EXPIRED");
    }

    /** NFR8.2: the block was first; the buyer that waited for it sees it. */
    @Test
    void theQueueThatWaitedForABlockInProgressDiscardsTheDecision() {
        Setup setup = realBot("AUTO_FULL");
        UUID request = pendingBuy(setup, BUY);

        whileABlockIsInProgress(setup, consumer::runOnce);

        assertThat(decisionState(request)).isEqualTo("DISCARDED:ACCOUNT_RESTRICTED");
    }

    @Test
    void noSignatureStartsAfterTheBlock() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        block(setup);

        driver.runOnce();

        assertCancelled(order);
        assertThat(signer.swapCalls.get()).isZero();
    }

    /** BR3.3: a signature that had started may end, but what it signed is never sent. */
    @Test
    void whatWasBeingSignedIsNeverSent() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        signer.whileSigning = () -> block(setup);

        driver.runOnce();

        assertCancelled(order);
        assertThat(signer.swapSignatures.get()).isEqualTo(1);
    }

    /** NFR8.2: the same at the last point, in the transaction that records SENT. */
    @Test
    void theSendThatWaitedForABlockInProgressCancelsTheOrder() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        crashes.crashAt("signed");
        driver.runOnce();
        leaseExpired(order);

        whileABlockIsInProgress(setup, driver::runOnce);

        assertCancelled(order);
    }

    /** BR3.3: the network may have it already. */
    @Test
    void anOrderAlreadySentIsFollowedToItsEnd() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        driver.runOnce();
        block(setup);
        chain.effect(txSignature(order), new RealChain.SwapEffect(-50_008_457L, 1_000_000L, 8_457L, true));
        chain.finalize(txSignature(order));

        confirmation.runOnce();

        assertThat(state(order)).isEqualTo("CONFIRMED");
    }

    /** NFR5.4: the sale of a bot, the closing, the sale of everything and the withdrawal, with the account held. */
    @Test
    void noExitWaitsForABlockInProgress() throws Exception {
        Setup selling = realBot("AUTO_FULL");
        position(wallet(selling), selling.mint(), 5_000L, 1_000_000L);
        whileABlockHoldsTheAccount(selling, () -> {
            UUID sale = sale(selling);
            driver.runOnce();
            assertThat(state(sale)).isEqualTo("SENT");
        });

        Stopped stopped = stoppedWith(UNITS);
        String ofTheStopped = bearer(stopped.setup());
        whileABlockHoldsTheAccount(stopped.setup(), () -> assertThat(
                        requestClose(ofTheStopped, stopped.botId()).getStatus())
                .isEqualTo(202));

        for (String exit : new String[] {"/api/v1/real/liquidations", "/api/v1/real/bot-wallet/withdrawals"}) {
            Setup leaving = realBot("AUTO_FULL");
            String bearer = bearer(leaving);
            String body = exit.endsWith("withdrawals") ? "{\"amount\":{\"lamports\":\"100000000\"}}" : "";
            whileABlockHoldsTheAccount(leaving, () -> assertThat(call(
                                    bearer,
                                    UUID.randomUUID().toString(),
                                    post(exit).content(body))
                            .getStatus())
                    .as(exit)
                    .isEqualTo(202));
        }
    }

    /**
     * Step 7 (BR4.4; NFR5.2): a blocked person stops, closes, sells everything and withdraws in the three modes.
     * With the kill switch on, each way out answers what it answers to an active person.
     */
    @ParameterizedTest
    @CsvSource({"SIGNED", "AUTO_EXITS", "AUTO_FULL"})
    void aBlockedPersonUsesEveryWayOut(String mode) throws Exception {
        List<Integer> blocked = waysOut(mode, true);
        assertThat(blocked).containsExactly(200, 200, 202, 202, 202);

        jdbc.sql("update real_kill_switch set active = true, activated_at = now(), activated_by = :a, reason ="
                        + " 'synthetic', version = version + 1, updated_at = now()")
                .param("a", UUID.randomUUID())
                .update();
        try {
            assertThat(waysOut(mode, true)).isEqualTo(waysOut(mode, false)).contains(200, 202);
        } finally {
            jdbc.sql("update real_kill_switch set active = false, activated_at = null, activated_by = null, reason ="
                            + " null, version = version + 1, updated_at = now()")
                    .update();
        }
    }

    /** See the positions, stop the bot, close, sell everything, withdraw. */
    private List<Integer> waysOut(String mode, boolean blocked) throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        Setup setup = stopped.setup();
        jdbc.sql("update real_preferences set operation_mode = :mode where bot_wallet_id = :w")
                .param("mode", mode)
                .param("w", setup.botWalletId())
                .update();
        UUID running = realBotRow(setup.tenantId(), setup.userId());
        String bearer = bearer(setup);
        if (blocked) {
            block(setup);
        }
        List<Integer> statuses = new ArrayList<>();
        statuses.add(way(bearer, get("/api/v1/real/positions")));
        statuses.add(way(bearer, post("/api/v1/bots/" + running + "/commands/stop")));
        statuses.add(requestClose(bearer, stopped.botId()).getStatus());
        statuses.add(way(bearer, post("/api/v1/real/liquidations")));
        statuses.add(way(
                bearer,
                post("/api/v1/real/bot-wallet/withdrawals").content("{\"amount\":{\"lamports\":\"100000000\"}}")));
        return statuses;
    }

    private int way(String bearer, MockHttpServletRequestBuilder request) throws Exception {
        return call(bearer, UUID.randomUUID().toString(), request).getStatus();
    }

    // ----- helpers -----

    private void block(Setup setup) {
        TestStandings.block(jdbc, setup.tenantId(), setup.userId());
    }

    private UUID proposedBuy(Setup setup) {
        UUID request = pendingBuy(setup, BUY);
        consumer.runOnce();
        return orderOf(request);
    }

    private String submitBuy(Setup setup) {
        return transactions
                .execute(status -> decisionStep.submit(RealDecisionStep.Candidate.buy(
                        setup.tenantId(),
                        setup.userId(),
                        setup.botId(),
                        UUID.randomUUID(),
                        setup.mint(),
                        BUY,
                        "sinal de compra")))
                .result();
    }

    private UUID sale(Setup setup) {
        RealDecisionStep.Outcome outcome =
                transactions.execute(status -> decisionStep.submit(RealDecisionStep.Candidate.sell(
                        setup.tenantId(),
                        setup.userId(),
                        setup.botId(),
                        UUID.randomUUID(),
                        setup.mint(),
                        5_000L,
                        "stop")));
        consumer.runOnce();
        return orderOf(outcome.decisionRequestId().orElseThrow());
    }

    /** Runs {@code job} while a block holds the account, and commits the block once the job waits for it. */
    private void whileABlockIsInProgress(Setup setup, Runnable job) {
        CompletableFuture<Void> running;
        try (HeldAccount block = HeldAccount.nothingYet(transactionManager, jdbc)) {
            block.run(() -> TestStandings.blockHoldingTheAccount(jdbc, setup.tenantId(), setup.userId()));
            running = CompletableFuture.runAsync(job);
            block.awaitAWaiter();
        }
        running.join();
    }

    private interface Exit {
        void run() throws Exception;
    }

    /** The block is committed only after the exit ended, so an exit that waited for it would fail. */
    private void whileABlockHoldsTheAccount(Setup setup, Exit exit) throws Exception {
        try (HeldAccount block = HeldAccount.nothingYet(transactionManager, jdbc)) {
            block.run(() -> TestStandings.blockHoldingTheAccount(jdbc, setup.tenantId(), setup.userId()));
            exit.run();
        }
    }

    private String decisionState(UUID requestId) {
        return jdbc.sql("select state || coalesce(':' || discard_reason, '') from real_decision_request"
                        + " where decision_request_id = :id")
                .param("id", requestId)
                .query(String.class)
                .single();
    }

    private void assertCancelled(UUID order) {
        assertThat(state(order)).isEqualTo("CANCELLED");
        assertThat(failureCode(order)).isEqualTo("ACCOUNT_RESTRICTED");
        assertThat(entries(order)).containsEntry("RESERVE_RELEASE", BUY);
        assertThat(chain.totalSends()).isZero();
    }
}
