package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.realexecution.AbstractRealExecutionIT;
import com.memetrade.riskcontrol.api.RealRiskGate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 11 of 261201-bot-delete-discovery U3 (US4.2; AC4.2.3; BR2.7; NFR3.9, NFR3.10): a REAL bot in discovery buys a
 * token the discovery chose through EVERY control of the REAL, without a new path: the barrier (the block list again,
 * the assessment, the limits and the authorised cap), the deduplication by the key of the decision and the execution
 * (the signing policy of the TxSigner, simulated here as in every test of the REAL execution). With the block list of
 * the read pierced by force (a mint blocked after the read), the barrier still refuses the buy with
 * {@code TOKEN_NOT_ELIGIBLE}/{@code BLOCKED}: the second defence of NFR3.9.
 */
@Tag("u4-real-execution")
class RealDiscoveryBuyThroughBarrierIT extends AbstractRealExecutionIT {

    private static final String DISCOVERY = "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[]}";

    @Autowired
    private RealRiskGate riskGate;

    /** BR2.7: the buy of a discovered token is approved by the barrier, recorded once and becomes one order. */
    @Test
    void aRealDiscoveryBotBuysADiscoveredTokenThroughTheBarrierOnce() {
        Setup setup = realDiscoveryBot();
        UUID decisionId = UUID.randomUUID();

        RealDecisionStep.Outcome first = submit(setup, decisionId);
        RealDecisionStep.Outcome repeated = submit(setup, decisionId);
        consumer.runOnce();

        assertThat(first.result()).isEqualTo("RECORDED");
        assertThat(repeated.decisionRequestId())
                .as("the same decision never makes a second request (deduplication by the key of the decision)")
                .isEqualTo(first.decisionRequestId());
        assertThat(count("select count(*) from real_decision_request where bot_id = :b", setup.botId()))
                .isEqualTo(1);
        assertThat(count(
                        "select count(*) from real_risk_evaluation where bot_id = :b and outcome = 'APPROVED'",
                        setup.botId()))
                .isEqualTo(1);
        assertThat(count("select count(*) from real_order where bot_id = :b", setup.botId()))
                .isEqualTo(1);
    }

    /** NFR3.9: a mint blocked after the read of the selection is refused by the barrier, TOKEN_NOT_ELIGIBLE/BLOCKED. */
    @Test
    void theBarrierStillRefusesABlockedTokenWhenTheListOfTheReadIsPierced() {
        Setup setup = realDiscoveryBot();
        riskGate.blockToken("solana", setup.mint(), "teste da U3", UUID.randomUUID());

        RealDecisionStep.Outcome outcome = submit(setup, UUID.randomUUID());

        assertThat(outcome.result()).isEqualTo("REJECTED");
        assertThat(outcome.decisionRequestId()).isEmpty();
        assertThat(jdbc.sql("select code || '/' || coalesce(detail::text, '') from real_risk_evaluation"
                                + " where bot_id = :b order by evaluated_at desc limit 1")
                        .param("b", setup.botId())
                        .query(String.class)
                        .single())
                .isEqualTo("TOKEN_NOT_ELIGIBLE/BLOCKED");
        assertThat(count("select count(*) from real_order where bot_id = :b", setup.botId()))
                .isZero();
    }

    private Setup realDiscoveryBot() {
        Setup setup = realBot("AUTO_FULL");
        jdbc.sql("update bot set token_selection = cast(:s as jsonb) where bot_id = :b")
                .param("s", DISCOVERY)
                .param("b", setup.botId())
                .update();
        jdbc.sql("""
                        insert into bot_real_discovery_acceptance (acceptance_id, bot_id, tenant_id, user_id, accepted_at,
                          origin)
                        values (gen_random_uuid(), :b, :t, :u, now(), 'WIZARD_VALIDATE')""")
                .param("b", setup.botId())
                .param("t", setup.tenantId())
                .param("u", setup.userId())
                .update();
        return setup;
    }

    private RealDecisionStep.Outcome submit(Setup setup, UUID decisionId) {
        return transactions.execute(status -> decisionStep.submit(RealDecisionStep.Candidate.buy(
                setup.tenantId(),
                setup.userId(),
                setup.botId(),
                decisionId,
                setup.mint(),
                50_000_000L,
                "descoberta automática")));
    }

    private long count(String sql, UUID botId) {
        return jdbc.sql(sql).param("b", botId).query(Long.class).single();
    }
}
