package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.decision.api.SelectionResult;
import com.memetrade.decision.domain.DiscoverySelection;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import com.memetrade.testsupport.U5Cycles;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 15 of 261201-bot-delete-discovery U1 (BR1.3, BR2.7; NFR2.1 to NFR2.3; security-design.md SD-5), with the DEFAULT
 * configuration (REAL off): a REAL bot with its own rules goes through the new read of the selection, its open
 * positions outside the selection are EXIT_ONLY, and nothing of the REAL is decided, signed nor sent.
 */
class DiscoveryRealRulesIT extends AbstractU5WorkerIT {

    private static final Instant SLOT = Instant.parse("2026-10-28T12:05:00Z");
    private static final String RULES = "{\"kind\":\"CUSTOM_RULES\",\"tokens\":[],"
            + "\"rules\":[{\"field\":\"LIQUIDITY\",\"operator\":\"GTE\",\"value\":\"50000\"}]}";

    @Autowired
    private CycleRunner cycles;

    @Test
    void aRealBotWithRulesReadsTheNewPathAndNothingOfTheRealRunsWithTheDefaultConfiguration() {
        Principal person = newPerson();
        UUID botId = activeRealBot(person);
        TokenId token = newToken();
        clock.set(SLOT.plusSeconds(60));
        U5Cycles.buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));

        CycleResult result = cycles.run(new BotRef(botId, TenantScope.of(person)), SLOT);

        assertThat(listing.selects()).isEqualTo(1);
        assertThat(result.kind()).isEqualTo(CycleResult.Kind.SKIPPED);
        assertThat(result.skipReason()).contains("REAL_UNAVAILABLE");
        assertThat(count("select count(*) from real_decision_request where bot_id = :b", botId))
                .isZero();
        assertThat(count("select count(*) from paper_order where bot_id = :b", botId))
                .isZero();
        assertThat(faults.gateCalls()).isZero();
        assertThat(faults.executionCalls()).isZero();
    }

    /**
     * 261201-bot-delete-discovery U3, Step 11 (written before the code; AC4.2.4, BR2.9, NFR3.10; team.md "REAL
     * desligado por padrão"): a REAL bot in DISCOVERY with the default configuration reads its selection (the block list
     * included) and then skips with REAL_UNAVAILABLE: no bot wallet is created, nothing is decided, signed nor sent, and
     * no signature is asked.
     */
    @Test
    void aRealDiscoveryBotRunsNothingOfTheRealWithTheDefaultConfiguration() {
        Principal person = newPerson();
        UUID botId = RealDiscoveryRows.activeRealDiscoveryBot(jdbc, person);
        TokenId token = newToken();
        clock.set(SLOT.plusSeconds(60));
        U5Cycles.buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));

        CycleResult result = cycles.run(new BotRef(botId, TenantScope.of(person)), SLOT);

        assertThat(listing.selects()).isEqualTo(1);
        assertThat(result.kind()).isEqualTo(CycleResult.Kind.SKIPPED);
        assertThat(result.skipReason()).contains("REAL_UNAVAILABLE");
        assertThat(count("select count(*) from real_decision_request where bot_id = :b", botId))
                .isZero();
        assertThat(count("select count(*) from real_order where bot_id = :b", botId))
                .isZero();
        assertThat(count("select count(*) from paper_order where bot_id = :b", botId))
                .isZero();
        assertThat(jdbc.sql("select count(*) from bot_wallet_account where tenant_id = :t")
                        .param("t", person.tenantId())
                        .query(Long.class)
                        .single())
                .as("no bot wallet is created")
                .isZero();
        assertThat(faults.gateCalls()).isZero();
        assertThat(faults.executionCalls()).isZero();
    }

    @Test
    void theOpenPositionsOfARealBotOutsideItsSelectionAreExitOnly() {
        Principal person = newPerson();
        UUID botId = activeRealBot(person);
        TokenId held = newToken();
        TokenId chosen = newToken();
        var bot = fixtures.bot(person, botId);
        SelectionSnapshot read = new SelectionSnapshot.Read(
                SelectionSnapshot.Fingerprint.of(bot.selection()),
                java.util.Optional.empty(),
                java.util.Optional.empty(),
                bot.selection().rules(),
                List.of(DiscoveryFixtures.passing(chosen, "900000", clock.instant())),
                clock.instant());

        SelectionResult result = DiscoverySelection.select(CycleRunner.selectionInput(bot, read, List.of(held)));

        assertThat(bot.real()).isTrue();
        assertThat(result.marks())
                .containsEntry(chosen, SelectionResult.Mark.SELECTED)
                .containsEntry(held, SelectionResult.Mark.EXIT_ONLY);
    }

    /** An ACTIVE REAL bot with its own rules, written directly (the default configuration refuses a REAL creation). */
    private UUID activeRealBot(Principal person) {
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        UUID botId = UUID.randomUUID();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, mode, market, name, template_id,
                            template_version, parameters, token_selection, state, pause_reasons, draft_step,
                            activated_at, active_since, created_at, updated_at)
                        values (:bot, :t, :u, 'PAPER', 'REAL', 'Bot real sintético', 'MOMENTUM_VOLUME', 'v1',
                            cast(:params as jsonb), cast(:selection as jsonb), 'ACTIVE', '', 4, now(), now(), now(),
                            now())""")
                .param("bot", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param(
                        "params",
                        "{\"windowMinutes\":\"15\",\"volumeGrowthMinPct\":\"20.0000\","
                                + "\"priceRiseMinPct\":\"2.0000\",\"takeProfitPct\":\"10.0000\",\"stopLossPct\":\"5.0000\","
                                + "\"maxHoldMinutes\":\"240\",\"buyFractionPct\":\"10.0000\"}")
                .param("selection", RULES)
                .update();
        return botId;
    }

    private long count(String sql, UUID botId) {
        return jdbc.sql(sql).param("b", botId).query(Long.class).single();
    }
}
