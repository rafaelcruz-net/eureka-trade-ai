package com.memetrade.realexecution.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.memetrade.bots.application.RealDecisionStep;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.realexecution.AbstractRealExecutionIT;
import com.memetrade.realexecution.domain.solana.WireTransaction;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.TestStandings;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U4, Step 11, written before the code (BR5.5, BR5.6, BR5.8; NFR4.4, NFR5.2, NFR7.6; SD-5): the
 * signature of the person in a REAL buy needs an active account, when the session opens and in the transaction that
 * takes the order. A refusal here never changes the order, whose deadline stays as today. Refusing the buy and signing
 * a sale never ask.
 */
@Import(CountingDataSourceConfig.class)
class AccountRestrictedSigningIT extends AbstractRealExecutionIT {

    @Autowired
    private SigningSessionService sessions;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private AccountStandings standings;

    @AfterEach
    void readable() {
        reset(standings);
        TestStandings.noBlocks(jdbc);
    }

    @ParameterizedTest
    @CsvSource({"PENDING,REGISTRATION_REQUIRED", "REFUSED,REGISTRATION_REFUSED", "BLOCKED,ACCOUNT_BLOCKED"})
    void aBuyIsNeitherOpenedNorSigned(String standing, ErrorCode expected) {
        Setup setup = realBot("SIGNED");
        UUID order = openBuy(setup);
        String signed = signed(setup, order);
        String before = photo(order);
        restrict(setup, standing);

        assertRefused(expected, () -> sessions.session(person(setup), order));
        assertRefused(expected, () -> sessions.submit(person(setup), order, signed));

        assertThat(photo(order)).isEqualTo(before);
        assertThat(signer.swapCalls.get()).isZero();
    }

    /** BR5.8: the signature that waited for a refusal in progress sees it. */
    @Test
    void aSignatureThatWaitedForARefusalInProgressIsRefused() {
        Setup setup = realBot("SIGNED");
        UUID order = openBuy(setup);
        String signed = signed(setup, order);
        String before = photo(order);
        CompletableFuture<Void> submitting;
        try (HeldAccount refusal = HeldAccount.nothingYet(transactionManager, jdbc)) {
            refusal.run(() -> TestStandings.refuseHoldingTheAccount(jdbc, setup.tenantId(), setup.userId()));
            submitting = CompletableFuture.runAsync(() -> sessions.submit(person(setup), order, signed));
            refusal.awaitAWaiter();
        }

        assertThatThrownBy(submitting::join)
                .cause()
                .asInstanceOf(type(ApiException.class))
                .extracting(ApiException::code)
                .isEqualTo(ErrorCode.REGISTRATION_REFUSED);
        assertThat(photo(order)).isEqualTo(before);
    }

    @Test
    void withoutAnAnswerTheBuyIsNotSignedAndTheOrderStays() {
        Setup setup = realBot("SIGNED");
        UUID order = openBuy(setup);
        String signed = signed(setup, order);
        String before = photo(order);
        AccountStandings real = AopTestUtils.getUltimateTargetObject(standings);
        doThrow(new AccountStandingUnavailable("synthetic")).when(real).standing(any(), any());

        assertRefused(ErrorCode.SERVICE_UNAVAILABLE, () -> sessions.session(person(setup), order));
        assertRefused(ErrorCode.SERVICE_UNAVAILABLE, () -> sessions.submit(person(setup), order, signed));

        assertThat(photo(order)).isEqualTo(before);
        assertThat(signer.swapCalls.get()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"PENDING", "REFUSED", "BLOCKED"})
    void refusingTheBuyIsAlwaysPossible(String standing) {
        Setup setup = realBot("SIGNED");
        UUID order = openBuy(setup);
        restrict(setup, standing);

        sessions.reject(person(setup), order);

        assertThat(failureCode(order)).isEqualTo("USER_REJECTED");
    }

    @ParameterizedTest
    @CsvSource({"PENDING", "REFUSED", "BLOCKED"})
    void aSaleIsOpenedSignedAndSent(String standing) {
        Setup setup = realBot("SIGNED");
        position(wallet(setup), setup.mint(), 5_000L, 1_000_000L);
        restrict(setup, standing);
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
        driver.runOnce();
        UUID order = orderOf(outcome.decisionRequestId().orElseThrow());

        sessions.submit(person(setup), order, signed(setup, order));
        driver.runOnce();

        assertThat(state(order)).isEqualTo("SENT");
    }

    /** NFR7.6, PD-3: opening 1, taking the order 2, sending 2; with the cycle and the reservation, nine. */
    @Test
    void theSignatureOfThePersonMakesFiveTripsUntilTheSend() {
        Setup setup = realBot("SIGNED");
        UUID order = openBuy(setup);

        CountingDataSourceConfig.LOG.clear();
        String signed = signed(setup, order);
        assertThat(trips()).as("opening").isEqualTo(1);
        sessions.submit(person(setup), order, signed);
        assertThat(trips()).as("taking the order").isEqualTo(3);
        driver.runOnce();
        assertThat(trips()).as("sending").isEqualTo(5);
        assertThat(state(order)).isEqualTo("SENT");
    }

    // ----- helpers -----

    private static long trips() {
        return CountingDataSourceConfig.LOG.count("app_user u");
    }

    private static Principal person(Setup setup) {
        return new Principal(setup.tenantId(), setup.userId(), Role.BETA_USER);
    }

    private void restrict(Setup setup, String standing) {
        if (standing.equals("PENDING")) {
            TestStandings.makePending(jdbc, setup.userId());
        } else if (standing.equals("BLOCKED")) {
            TestStandings.block(jdbc, setup.tenantId(), setup.userId());
        } else {
            TestStandings.makeRefused(jdbc, setup.tenantId(), setup.userId());
        }
    }

    private UUID openBuy(Setup setup) {
        UUID request = pendingBuy(setup, 50_000_000L);
        consumer.runOnce();
        driver.runOnce();
        UUID order = orderOf(request);
        assertThat(state(order)).isEqualTo("QUOTED");
        return order;
    }

    private String signed(Setup setup, UUID order) {
        WireTransaction unsigned = WireTransaction.decodeBase64(
                sessions.session(person(setup), order).transactionBase64());
        return unsigned.withSignature(0, setup.main().signBytes(unsigned.messageBytes()))
                .toBase64();
    }

    /** The whole row of the order: nothing of it may change with a refusal. */
    private String photo(UUID order) {
        return jdbc.sql("select row_to_json(o)::text from real_order o where real_order_id = :id")
                .param("id", order)
                .query(String.class)
                .single();
    }

    private static void assertRefused(ErrorCode expected, Runnable call) {
        assertThatThrownBy(call::run)
                .asInstanceOf(type(ApiException.class))
                .extracting(ApiException::code)
                .isEqualTo(expected);
    }
}
