package com.memetrade.realexecution.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.memetrade.bots.application.RealDecisionStep;
import com.memetrade.botwallet.api.RealChain;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.realexecution.AbstractRealExecutionIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.TestStandings;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U4, Step 10, written before the code (BR5.1, BR5.3, BR5.4, BR5.6 to BR5.8; NFR4.3, NFR4.4,
 * NFR7.6, NFR8.4, NFR8.10; SD-5): a REAL buy of an account whose registration is refused at each point between the
 * barrier and the network. Nothing is bought after the refusal, the reserve comes back, and what was already sent is
 * followed as before.
 */
@Import(CountingDataSourceConfig.class)
class AccountRestrictedRealIT extends AbstractRealExecutionIT {

    private static final long BUY = 50_000_000L;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private MeterRegistry registry;

    @MockitoSpyBean
    private AccountStandings standings;

    @AfterEach
    void readable() {
        reset(standings);
    }

    @Test
    void theBarrierRefusesTheBuyWithoutAReservation() {
        Setup setup = realBot("AUTO_FULL");
        refuse(setup);

        assertThat(submitBuy(setup).result()).isEqualTo("REJECTED");

        assertThat(jdbc.sql("select code || '/' || detail from real_risk_evaluation where user_id = :u")
                        .param("u", setup.userId())
                        .query(String.class)
                        .list())
                .containsExactly("ACCOUNT_RESTRICTED/NONE");
        assertThat(jdbc.sql("select count(*) from real_risk_reservation where user_id = :u")
                        .param("u", setup.userId())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    /** F5: only the signature of the person needs the registration; the bot that signs alone goes on. */
    @Test
    void aPendingAccountBuysWithTheAutomaticSignature() {
        Setup setup = realBot("AUTO_FULL");
        TestStandings.makePending(jdbc, setup.userId());

        UUID order = proposedBuy(setup);
        driver.runOnce();

        assertThat(state(order)).isEqualTo("SENT");
    }

    @Test
    void theQueueDiscardsTheDecisionAndTheReservationComesBack() {
        Setup setup = realBot("AUTO_FULL");
        UUID request = pendingBuy(setup, BUY);
        double expired =
                registry.get("real_risk_reservations_expired").counter().count();
        refuse(setup);

        consumer.runOnce();

        assertDiscarded(setup, request);
        assertThat(registry.get("real_risk_reservations_expired").counter().count())
                .as("a restricted account is not an expired reservation")
                .isEqualTo(expired);
    }

    /** BR5.8: the buyer that waited for a refusal in progress sees it. */
    @Test
    void theQueueThatWaitedForARefusalInProgressDiscardsTheDecision() {
        Setup setup = realBot("AUTO_FULL");
        UUID request = pendingBuy(setup, BUY);

        whileARefusalIsInProgress(setup, consumer::runOnce);

        assertDiscarded(setup, request);
    }

    @Test
    void theOrderIsCancelledBeforeTheSignatureIsAsked() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        refuse(setup);

        driver.runOnce();

        assertCancelled(order);
        assertThat(signer.swapCalls.get()).isZero();
    }

    @Test
    void theOrderIsCancelledBeforeTheSignatureIsRepeated() {
        Setup setup = realBot("SIGNED");
        UUID order = proposedBuy(setup);
        driver.runOnce();
        // The person signed, the api claimed the order and died before the answer of the TxSigner.
        jdbc.sql("update real_order set signing_claimed_at = quote_at, signed_transaction = unsigned_message,"
                        + " quote_at = quote_at + interval '20 seconds' where real_order_id = :id")
                .param("id", order)
                .update();
        refuse(setup);
        clock.advance(java.time.Duration.ofSeconds(16));

        deadlines.runOnce();

        assertCancelled(order);
        assertThat(signer.swapCalls.get()).isZero();
    }

    @Test
    void anOrderRefusedWhileItWasBeingSignedIsNeverSent() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        signer.whileSigning = () -> refuse(setup);

        driver.runOnce();

        assertCancelled(order);
        assertThat(signer.swapSignatures.get()).isEqualTo(1);
    }

    /** BR5.8: the same at the last point, in the transaction that records SENT. */
    @Test
    void theSendThatWaitedForARefusalInProgressCancelsTheOrder() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        crashes.crashAt("signed");
        driver.runOnce();
        assertThat(state(order)).isEqualTo("SIGNED");
        leaseExpired(order);

        whileARefusalIsInProgress(setup, driver::runOnce);

        assertCancelled(order);
    }

    @Test
    void anOrderAlreadySentIsFollowedToItsEnd() {
        Setup setup = realBot("AUTO_FULL");
        UUID order = proposedBuy(setup);
        driver.runOnce();
        refuse(setup);
        chain.effect(txSignature(order), new RealChain.SwapEffect(-50_008_457L, 1_000_000L, 8_457L, true));
        chain.finalize(txSignature(order));

        confirmation.runOnce();

        assertThat(state(order)).isEqualTo("CONFIRMED");
    }

    /** BR5.6: a sale never asks; it leaves for a refused account, with the account held and with no answer. */
    @Test
    void theSaleLeavesWhileARefusalHoldsTheAccount() {
        Setup setup = realBot("AUTO_FULL");
        position(wallet(setup), setup.mint(), 5_000L, 1_000_000L);
        failTheRead();

        UUID order;
        try (HeldAccount refusal = HeldAccount.nothingYet(transactionManager, jdbc)) {
            refusal.run(() -> TestStandings.refuseHoldingTheAccount(jdbc, setup.tenantId(), setup.userId()));
            RealDecisionStep.Outcome outcome =
                    transactions.execute(status -> decisionStep.submit(RealDecisionStep.Candidate.sell(
                            setup.tenantId(),
                            setup.userId(),
                            setup.botId(),
                            UUID.randomUUID(),
                            setup.mint(),
                            5_000L,
                            "alvo")));
            consumer.runOnce();
            order = orderOf(outcome.decisionRequestId().orElseThrow());
            driver.runOnce();
        }

        assertThat(state(order)).isEqualTo("SENT");
    }

    /** RD-3: without an answer the order stays as it is, and the next round tries again. */
    @Test
    void withoutAnAnswerNothingChangesAndTheNextRoundGoesOn() {
        Setup setup = realBot("AUTO_FULL");
        UUID request = pendingBuy(setup, BUY);
        failTheRead();
        consumer.runOnce();
        assertThat(decisionState(request)).isEqualTo("PENDING");

        reset(standings);
        consumer.runOnce();
        UUID order = orderOf(request);
        failTheRead();
        driver.runOnce();
        assertThat(state(order)).isEqualTo("QUOTED");
        assertThat(signer.swapCalls.get()).isZero();

        reset(standings);
        leaseExpired(order);
        crashes.crashAt("signed");
        driver.runOnce();
        leaseExpired(order);
        failTheRead();
        driver.runOnce();
        assertThat(state(order)).isEqualTo("SIGNED");
        assertThat(chain.totalSends()).isZero();

        reset(standings);
        leaseExpired(order);
        driver.runOnce();
        assertThat(state(order)).isEqualTo("SENT");
        assertThat(chain.totalSends()).isEqualTo(1);
    }

    /** NFR7.6, PD-3: with the lock of the cycle (counted in AccountRestrictedCycleIT), seven trips until the send. */
    @Test
    void anAutomaticBuyMakesSixTripsAfterTheLockOfTheCycle() {
        Setup setup = realBot("AUTO_FULL");

        CountingDataSourceConfig.LOG.clear();
        UUID request = pendingBuy(setup, BUY);
        assertThat(trips()).as("barrier").isEqualTo(1);
        consumer.runOnce();
        assertThat(trips()).as("reservation").isEqualTo(3);
        driver.runOnce();
        assertThat(trips()).as("signature and send").isEqualTo(6);
        assertThat(state(orderOf(request))).isEqualTo("SENT");
    }

    // ----- helpers -----

    private static long trips() {
        return CountingDataSourceConfig.LOG.count("app_user u");
    }

    private void refuse(Setup setup) {
        TestStandings.makeRefused(jdbc, setup.tenantId(), setup.userId());
    }

    private UUID proposedBuy(Setup setup) {
        UUID request = pendingBuy(setup, BUY);
        consumer.runOnce();
        return orderOf(request);
    }

    private RealDecisionStep.Outcome submitBuy(Setup setup) {
        return transactions.execute(status -> decisionStep.submit(RealDecisionStep.Candidate.buy(
                setup.tenantId(),
                setup.userId(),
                setup.botId(),
                UUID.randomUUID(),
                setup.mint(),
                BUY,
                "sinal de compra")));
    }

    /** Runs {@code job} while a refusal holds the account, and commits the refusal once the job waits for it. */
    private void whileARefusalIsInProgress(Setup setup, Runnable job) {
        CompletableFuture<Void> running;
        try (HeldAccount refusal = HeldAccount.nothingYet(transactionManager, jdbc)) {
            refusal.run(() -> TestStandings.refuseHoldingTheAccount(jdbc, setup.tenantId(), setup.userId()));
            running = CompletableFuture.runAsync(job);
            refusal.awaitAWaiter();
        }
        running.join();
    }

    private void failTheRead() {
        AccountStandings real = AopTestUtils.getUltimateTargetObject(standings);
        doThrow(new AccountStandingUnavailable("synthetic")).when(real).standing(any(), any());
    }

    private String decisionState(UUID requestId) {
        return jdbc.sql("select state || coalesce(':' || discard_reason, '') from real_decision_request"
                        + " where decision_request_id = :id")
                .param("id", requestId)
                .query(String.class)
                .single();
    }

    private void assertDiscarded(Setup setup, UUID request) {
        assertThat(decisionState(request)).isEqualTo("DISCARDED:ACCOUNT_RESTRICTED");
        assertThat(jdbc.sql("select state from real_risk_reservation where user_id = :u")
                        .param("u", setup.userId())
                        .query(String.class)
                        .list())
                .containsExactly("EXPIRED");
        assertThat(jdbc.sql("select count(*) from real_order where bot_id = :b")
                        .param("b", setup.botId())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    private void assertCancelled(UUID order) {
        assertThat(state(order)).isEqualTo("CANCELLED");
        assertThat(failureCode(order)).isEqualTo("ACCOUNT_RESTRICTED");
        assertThat(entries(order)).containsEntry("RESERVE_RELEASE", BUY);
        assertThat(chain.totalSends()).isZero();
    }
}
