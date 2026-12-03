package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.testsupport.SyntheticIds;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 16 of 261201-bot-delete-discovery U1 (US1.2; BR1.5, BR2.8, BR5.1, BR5.3; NFR3.3): {@code GET
 * /api/v1/bots/{botId}/selection/last-cycle}. Before the first cycle the filter of the bot and no token; after an empty
 * cycle the instant and no token; after a cycle with tokens the five fields in the fixed order, KNOWN with value, source
 * and time as text, UNKNOWN written (never zero), the newest record only, and the read never crosses tenants.
 */
class LastCycleControllerIT extends AbstractSelectionRoutesIT {

    private static final Instant CYCLE = Instant.parse("2026-10-28T12:05:00Z");
    private static final long CREATED = CYCLE.minusSeconds(90 * 60 + 30).getEpochSecond();

    @Test
    void beforeTheFirstCycleTheFilterOfTheBotAndNoToken() throws Exception {
        Guest guest = signIn();
        String discovery = validated(guest, DISCOVERY);
        String own = validated(guest, customRules("60000"));

        JsonNode first = read(guest, discovery);
        JsonNode second = read(guest, own);

        assertThat(first.get("filterKind").asText()).isEqualTo("DEFAULT");
        assertThat(first.get("cycleAt").isNull()).isTrue();
        assertThat(first.get("filterVersion").isNull()).isTrue();
        assertThat(first.get("outcome").isNull()).isTrue();
        assertThat(first.get("tokens")).isEmpty();
        assertThat(second.get("filterKind").asText()).isEqualTo("CUSTOM_RULES");
    }

    @Test
    void anEmptyCycleHasItsInstantAndNoToken() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        record(guest, botId, CYCLE, "[]", "SELECTED");

        JsonNode last = read(guest, botId);

        assertThat(last.get("cycleAt").asText()).isEqualTo("2026-10-28T12:05:00Z");
        assertThat(last.get("filterVersion").asInt()).isEqualTo(1);
        assertThat(last.get("outcome").asText()).isEqualTo("SELECTED");
        assertThat(last.get("tokens")).isEmpty();
    }

    @Test
    void theTokensCarryTheFiveFieldsInTheFixedOrderAndUnknownIsNeverZero() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        String known = SyntheticIds.mint();
        String partial = SyntheticIds.mint();
        record(guest, botId, CYCLE.minusSeconds(60), "[]", "SELECTED");
        record(guest, botId, CYCLE, "[" + token(known, true) + "," + token(partial, false) + "]", "SELECTED");

        JsonNode last = read(guest, botId);
        JsonNode first = last.get("tokens").get(0);
        JsonNode second = last.get("tokens").get(1);

        assertThat(last.get("cycleAt").asText()).isEqualTo("2026-10-28T12:05:00Z");
        assertThat(last.get("tokens")).hasSize(2);
        assertThat(first.get("mint").asText()).isEqualTo(known);
        assertThat(first.get("symbol").asText()).isEqualTo("DISC");
        List<String> order = new ArrayList<>();
        first.get("fields").forEach(field -> order.add(field.get("field").asText()));
        assertThat(order).containsExactly("LIQUIDITY", "VOLUME_24H", "HOLDERS", "AGE_MINUTES", "RISK_SCORE");
        JsonNode liquidity = first.get("fields").get(0);
        assertThat(liquidity.get("status").asText()).isEqualTo("KNOWN");
        assertThat(liquidity.get("value").isTextual()).isTrue();
        assertThat(liquidity.get("value").asText()).isEqualTo("80000.5");
        assertThat(liquidity.get("source").asText()).isEqualTo("Simulada");
        assertThat(liquidity.get("observedAt").asText()).isEqualTo("2026-10-28T12:04:00Z");
        assertThat(first.get("fields").get(3).get("value").asText()).isEqualTo("90");
        assertThat(first.get("fields").get(4).get("value").asText()).isEqualTo("40");
        JsonNode holders = second.get("fields").get(2);
        assertThat(holders.get("status").asText()).isEqualTo("UNKNOWN");
        assertThat(holders.has("value")).isFalse();
        assertThat(second.get("fields").get(4).get("status").asText()).isEqualTo("UNKNOWN");
    }

    @Test
    void aCycleThatOnlyEvaluatedExitsSaysWhy() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        record(guest, botId, CYCLE, "[]", "LISTING_UNAVAILABLE");

        JsonNode last = read(guest, botId);

        assertThat(last.get("outcome").asText()).isEqualTo("LISTING_UNAVAILABLE");
        assertThat(last.get("tokens")).isEmpty();
    }

    @Test
    void anotherTenantAndNoSessionNeverSeeTheRecord() throws Exception {
        Guest owner = signIn();
        Guest stranger = signIn();
        String botId = validated(owner, DISCOVERY);
        String mint = SyntheticIds.mint();
        record(owner, botId, CYCLE, "[" + token(mint, true) + "]", "SELECTED");

        MockHttpServletResponse foreign = call(stranger, get("/api/v1/bots/" + botId + "/selection/last-cycle"));
        MockHttpServletResponse anonymous = mvc.perform(get("/api/v1/bots/" + botId + "/selection/last-cycle"))
                .andReturn()
                .getResponse();
        MockHttpServletResponse invalidId = call(owner, get("/api/v1/bots/not-a-uuid/selection/last-cycle"));

        assertThat(foreign.getStatus()).isEqualTo(404);
        assertThat(foreign.getContentAsString()).doesNotContain(mint).doesNotContain(botId);
        assertThat(anonymous.getStatus()).isEqualTo(401);
        assertThat(invalidId.getStatus()).isIn(400, 404);
        assertThat(call(owner, get("/api/v1/bots/" + botId + "/selection/last-cycle"))
                        .getHeader("Cache-Control"))
                .contains("no-store");
    }

    // ----- helpers -----

    private JsonNode read(Guest guest, String botId) throws Exception {
        return body(call(guest, get("/api/v1/bots/" + botId + "/selection/last-cycle")));
    }

    /** A record written the way the decision module writes it: decimals as text, unknown as {@code unknown: true}. */
    private void record(Guest guest, String botId, Instant at, String selected, String outcome) {
        jdbc.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                            filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints)
                        values (:id, :bot, :tenant, 'PAPER', :at, 'DEFAULT', 1, 69, :outcome,
                            jsonb_array_length(cast(:selected as jsonb)), cast(:selected as jsonb), '[]'::jsonb)""")
                .param("id", UUID.randomUUID())
                .param("bot", UUID.fromString(botId))
                .param("tenant", guest.principal().tenantId())
                .param("at", Timestamp.from(at))
                .param("outcome", outcome)
                .param("selected", selected)
                .update();
    }

    private static String token(String mint, boolean complete) {
        String observed = "\"observedAt\":\"2026-10-28T12:04:00Z\",\"source\":\"Simulada\"";
        String holders = complete ? "{\"value\":\"350\"," + observed + "}" : "{\"unknown\":true}";
        String risk = complete ? ",\"riskScore\":40" : "";
        return """
                {"chain":"solana","mint":"%s","symbol":"DISC"%s,"fields":{
                "LIQUIDITY":{"value":"80000.5",%s},"VOLUME_24H":{"value":"150000",%s},"HOLDERS":%s,
                "CREATED_AT":{"value":"%d",%s}}}""".formatted(mint, risk, observed, observed, holders, CREATED, observed);
    }
}
