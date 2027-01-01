package com.memetrade.riskcontrol;

import static com.memetrade.riskcontrol.RiskGateFixtures.baseLimits;
import static com.memetrade.riskcontrol.RiskGateFixtures.order;
import static com.memetrade.riskcontrol.RiskGateFixtures.rejectedEvents;
import static com.memetrade.riskcontrol.RiskGateFixtures.writtenForBot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.riskcontrol.api.CandidateOrder;
import com.memetrade.riskcontrol.api.GateResult;
import com.memetrade.riskcontrol.api.GateResult.Approved;
import com.memetrade.riskcontrol.api.GateResult.Rejected;
import com.memetrade.riskcontrol.api.OrderGate;
import com.memetrade.riskcontrol.api.OrderSide;
import com.memetrade.riskcontrol.api.RejectionReason;
import com.memetrade.testsupport.AbstractU6IT;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.TestStandings;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

/**
 * 261229-cadastro-usuario U4, Step 9, written before the code (BR5.1, BR5.2, BR5.6, BR5.7; NFR4.3, NFR5.3): the PAPER
 * barrier asks for the standing of the account on a buy, and only on a buy.
 */
class AccountRestrictedGateIT extends AbstractU6IT {

    @Autowired
    private OrderGate gate;

    @MockitoSpyBean
    private AccountStandings standings;

    private Principal person;
    private TokenId token;
    private UUID bot;

    @BeforeEach
    void seed() {
        person = newPerson();
        token = newToken();
        marketNow(token, "1.000000000000", "10000.000000");
        bot = fundedBot(person, "1000.000000");
    }

    @AfterEach
    void readable() {
        reset(standings);
    }

    /** The order also breaks two limits: the only reason is the account, and no limit pauses the bot. */
    @Test
    void aBuyOfARefusedAccountIsRefusedOnlyForTheAccount() {
        TestStandings.makeRefused(jdbc, person.tenantId(), person.userId());
        CandidateOrder order = order(bot, token, OrderSide.BUY, "900.000000");

        Rejected rejected = (Rejected) inCycle(person, () -> gate.evaluate(order, baseLimits()));

        assertThat(rejected.reasons()).containsExactly(RejectionReason.ACCOUNT_RESTRICTED);
        assertThat(rejected.pauseTriggers()).isEmpty();
        assertThat(jdbc.sql("select reason, measured, limit_value, unit from rejection_reason_detail"
                                + " where rejection_id = :r")
                        .param("r", rejected.rejectionId())
                        .query()
                        .singleRow())
                .isEqualTo(Map.of(
                        "reason",
                        "ACCOUNT_RESTRICTED",
                        "measured",
                        "RESTRICTED",
                        "limit_value",
                        "ACTIVE",
                        "unit",
                        "REFERENCE"));
        assertThat(jdbc.sql("select outcome from order_evaluation where decision_id = :d")
                        .param("d", order.decisionId())
                        .query(String.class)
                        .single())
                .isEqualTo("REJECTED");
        assertThat(rejectedEvents(jdbc, bot)).isEqualTo(1);
        // Nothing says why the account is restricted.
        assertThat(OutboxEvents.payloads(jdbc, "ORDER_REJECTED"))
                .filteredOn(payload -> payload.contains(rejected.rejectionId().toString()))
                .singleElement()
                .satisfies(payload -> assertThat(payload)
                        .contains("ACCOUNT_RESTRICTED")
                        .doesNotContain("CPF")
                        .doesNotContain("UNDERAGE"));
    }

    @Test
    void aBuyOfAPendingAccountIsJudgedByTheLimitsOfToday() {
        TestStandings.makePending(jdbc, person.userId());

        CandidateOrder good = order(bot, token, OrderSide.BUY, "100.000000");
        assertThat(inCycle(person, () -> gate.evaluate(good, baseLimits()))).isEqualTo(new Approved(good));
        GateResult big =
                inCycle(person, () -> gate.evaluate(order(bot, token, OrderSide.BUY, "100.000001"), baseLimits()));
        assertThat(((Rejected) big).reasons()).containsExactly(RejectionReason.ORDER_SIZE);
    }

    /** BR5.6, NFR5.3: a sell never asks, so not even a reader that fails stops it. */
    @Test
    void aSellPassesWithoutAskingAlsoWithTheReadFailing() {
        TestStandings.makeRefused(jdbc, person.tenantId(), person.userId());
        failTheRead();
        CandidateOrder sell = order(bot, token, OrderSide.SELL, "10.000000");

        assertThat(inCycle(person, () -> gate.evaluate(sell, baseLimits()))).isEqualTo(new Approved(sell));
    }

    @Test
    void aBuyWithoutAnAnswerFailsAndWritesNothing() {
        failTheRead();

        assertThatThrownBy(() -> inCycle(
                        person, () -> gate.evaluate(order(bot, token, OrderSide.BUY, "100.000000"), baseLimits())))
                .isInstanceOf(AccountStandingUnavailable.class);

        assertThat(writtenForBot(jdbc, bot)).isZero();
    }

    /** F4: a decision evaluated before the refusal answers as repeated, as it does today. */
    @Test
    void aRepeatedDecisionAnswersAsRepeatedAndNotAsRestricted() {
        CandidateOrder order = order(bot, token, OrderSide.BUY, "100.000000");
        inCycle(person, () -> gate.evaluate(order, baseLimits()));
        TestStandings.makeRefused(jdbc, person.tenantId(), person.userId());

        GateResult again = inCycle(person, () -> gate.evaluate(order, baseLimits()));

        assertThat(((Rejected) again).reasons()).isEqualTo(List.of(RejectionReason.DUPLICATE));
    }

    /** U7 (BR3.3, BR3.4, BR3.5): a block answers the same, without a word of why, and a sell passes. */
    @Test
    void aBlockedAccountOnlySells() {
        TestStandings.block(jdbc, person.tenantId(), person.userId());
        CandidateOrder sell = order(bot, token, OrderSide.SELL, "10.000000");

        Rejected rejected = (Rejected)
                inCycle(person, () -> gate.evaluate(order(bot, token, OrderSide.BUY, "100.000000"), baseLimits()));
        GateResult sold = inCycle(person, () -> gate.evaluate(sell, baseLimits()));
        TestStandings.noBlocks(jdbc);

        assertThat(rejected.reasons()).containsExactly(RejectionReason.ACCOUNT_RESTRICTED);
        assertThat(sold).isEqualTo(new Approved(sell));
        assertThat(OutboxEvents.payloads(jdbc, "ORDER_REJECTED"))
                .filteredOn(payload -> payload.contains(rejected.rejectionId().toString()))
                .singleElement()
                .satisfies(payload -> assertThat(payload)
                        .contains("ACCOUNT_RESTRICTED")
                        .doesNotContain("BLOCKED", TestStandings.BLOCK_REASON));
    }

    private void failTheRead() {
        AccountStandings real = AopTestUtils.getUltimateTargetObject(standings);
        doThrow(new AccountStandingUnavailable("synthetic")).when(real).standing(any(), any());
    }
}
