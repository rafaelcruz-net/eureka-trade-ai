package com.memetrade.bots.worker;

import static com.memetrade.testsupport.U5Cycles.buySignal;
import static com.memetrade.testsupport.U5Cycles.decisions;
import static com.memetrade.testsupport.U5Cycles.orders;
import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.identity.api.Principal;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import com.memetrade.testsupport.U5Faults;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 15 of 261201-bot-delete-discovery U1 (US1.3, US1.5; BR2.4, BR2.5, BR2.8; NFR4.8, NFR5.7, NFR5.9): the cycle of a
 * PAPER bot in discovery with the real barrier and execution, the scanner candidates scripted.
 */
class DiscoveryCycleIT extends AbstractU5WorkerIT {

    private static final Instant SLOT = Instant.parse("2026-10-28T12:05:00Z");

    @Autowired
    private CycleRunner cycles;

    /** BR2.4: a selected token is bought through the barrier with the key order:<decisionId>, and the cycle recorded. */
    @Test
    void aDiscoveryCycleBuysTheSelectedTokenThroughTheBarrierAndRecordsTheSelection() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        TokenId token = newToken();
        atCycle();
        buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));

        CycleResult result = cycles.run(ref(person, botId), SLOT);

        assertThat(result.outcome()).contains("FILLED");
        assertThat(orders(jdbc, botId)).isEqualTo(1);
        assertThat(faults.gateCalls()).isEqualTo(1);
        UUID decisionId = jdbc.sql("select decision_id from decision where bot_id = :b")
                .param("b", botId)
                .query(UUID.class)
                .single();
        assertThat(jdbc.sql("select idempotency_key from paper_order where bot_id = :b")
                        .param("b", botId)
                        .query(String.class)
                        .single())
                .contains(decisionId.toString());
        Map<String, Object> record = record(botId);
        assertThat(((Number) record.get("selected_count")).intValue()).isEqualTo(1);
        assertThat(record.get("filter_kind")).isEqualTo("DEFAULT");
        assertThat(record.get("filter_version")).isEqualTo(1);
        assertThat(record.get("outcome")).isEqualTo("SELECTED");
        assertThat(record.get("tenant_id")).isEqualTo(person.tenantId());
    }

    /** BR2.8: nothing passes: the record has an empty list and no order is sent. */
    @Test
    void anEmptyCycleRecordsAnEmptyListAndNeverBuys() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        atCycle();
        listing.tokens(List.of());

        cycles.run(ref(person, botId), SLOT);

        assertThat(orders(jdbc, botId)).isZero();
        assertThat(faults.gateCalls()).isZero();
        assertThat(((Number) record(botId).get("selected_count")).intValue()).isZero();
        assertThat(decisions(jdbc, botId)).isEqualTo(1);
    }

    /** NFR5.7: a selection read beyond 1 s is LISTING_UNAVAILABLE; the write transaction is not aborted by it. */
    @Test
    void aSlowSelectionIsListingUnavailableWithoutAbortingTheCycle() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        TokenId token = newToken();
        atCycle();
        buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));
        listing.beforeSelect(() -> jdbc.sql("select pg_sleep(2)").query().listOfRows());

        CycleResult result = cycles.run(ref(person, botId), SLOT);

        assertThat(result.kind()).isEqualTo(CycleResult.Kind.COMPLETED);
        assertThat(orders(jdbc, botId)).isZero();
        assertThat(record(botId).get("outcome")).isEqualTo("LISTING_UNAVAILABLE");
    }

    /** NFR5.7 (Q2): the selection changed between the read and the lock: only exits, SELECTION_CHANGED. */
    @Test
    void aSelectionChangedBeforeTheLockGivesOnlyExits() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        TokenId token = newToken();
        atCycle();
        buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));
        // A concurrent edit, committed on its own connection while the read before the cycle is open.
        listing.beforeSelect(() -> AbstractPostgresIT.connect(AbstractPostgresIT.APP)
                .sql("update bot set token_selection = cast(:s as jsonb) where bot_id = :b")
                .param(
                        "s",
                        "{\"kind\":\"CUSTOM_RULES\",\"tokens\":[],"
                                + "\"rules\":[{\"field\":\"LIQUIDITY\",\"operator\":\"GTE\",\"value\":\"1\"}]}")
                .param("b", botId)
                .update());

        cycles.run(ref(person, botId), SLOT);

        assertThat(orders(jdbc, botId)).isZero();
        assertThat(record(botId).get("outcome")).isEqualTo("SELECTION_CHANGED");
    }

    /** NFR5.9: a failure of the cycle transaction rolls the record back with everything else. */
    @Test
    void aFailedCycleLeavesNoSelectionRecord() {
        Principal person = newPerson();
        UUID botId = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        TokenId token = newToken();
        atCycle();
        buySignal(market, assessments, token, SLOT);
        listing.tokens(List.of(DiscoveryFixtures.passing(token, "900000", clock.instant())));
        faults.arm(U5Faults.Point.EXECUTION);

        CycleResult result = cycles.run(ref(person, botId), SLOT);

        assertThat(result.kind()).isEqualTo(CycleResult.Kind.FAILED);
        assertThat(jdbc.sql("select count(*) from cycle_selection_record where bot_id = :b")
                        .param("b", botId)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    private void atCycle() {
        clock.set(SLOT.plusSeconds(60));
    }

    private Map<String, Object> record(UUID botId) {
        return jdbc.sql("select * from cycle_selection_record where bot_id = :b order by cycle_at desc limit 1")
                .param("b", botId)
                .query()
                .singleRow();
    }

    private static BotRef ref(Principal person, UUID botId) {
        return new BotRef(botId, TenantScope.of(person));
    }
}
