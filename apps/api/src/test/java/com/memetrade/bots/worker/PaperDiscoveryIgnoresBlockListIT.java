package com.memetrade.bots.worker;

import static com.memetrade.testsupport.U5Cycles.buySignal;
import static com.memetrade.testsupport.U5Cycles.orders;
import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.riskcontrol.api.RealRiskGate;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 12 of 261201-bot-delete-discovery U3 (BR2.5; NFR2.1; security-design.md SD-3; team.md "separação entre REAL e
 * PAPER"): the cycle of a PAPER bot in discovery never reads the block list of the REAL. A mint blocked for the REAL is
 * still selected and bought in the PAPER, the record keeps {@code blocked_removed = 0} and no detail, and the summary of
 * the blocked tokens of the PAPER never moves above 0.
 */
class PaperDiscoveryIgnoresBlockListIT extends AbstractU5WorkerIT {

    private static final Instant SLOT = Instant.parse("2026-10-28T12:05:00Z");

    @Autowired
    private CycleRunner cycles;

    @Autowired
    private RealRiskGate gate;

    @Autowired
    private MeterRegistry meters;

    @Test
    void aPaperDiscoveryCycleNeverReadsTheBlockListOfTheReal() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        TokenId token = newToken();
        gate.blockToken(token.chain(), token.mint(), "bloqueado só para o REAL", UUID.randomUUID());
        clock.set(SLOT.plusSeconds(60));
        buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));
        double blockedBefore = blockedSummary("PAPER");

        CycleResult result = cycles.run(new BotRef(botId, TenantScope.of(person)), SLOT);

        assertThat(result.outcome()).contains("FILLED");
        assertThat(orders(jdbc, botId)).isEqualTo(1);
        Map<String, Object> record = jdbc.sql("select outcome, selected_count, blocked_removed, unavailable_detail"
                        + " from cycle_selection_record where bot_id = :b")
                .param("b", botId)
                .query()
                .singleRow();
        assertThat(record.get("outcome")).isEqualTo("SELECTED");
        assertThat(((Number) record.get("selected_count")).intValue()).isEqualTo(1);
        assertThat(((Number) record.get("blocked_removed")).intValue()).isZero();
        assertThat(record.get("unavailable_detail")).isNull();
        assertThat(blockedSummary("PAPER") - blockedBefore)
                .as("the PAPER never counts a blocked token")
                .isZero();
    }

    private double blockedSummary(String mode) {
        return meters.get("discovery_blocked_removed")
                .tag("mode", mode)
                .summary()
                .totalAmount();
    }
}
