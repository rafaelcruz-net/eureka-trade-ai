package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.SyntheticIds;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 16 of 261201-bot-delete-discovery U1 (US1.1, US1.4; BR1.2, BR1.3, BR4.1 to BR4.4; NFR3.1, NFR3.3, NFR3.7, NFR3.8,
 * NFR5.10; security-design.md SD-1, SD-4): {@code PUT /api/v1/bots/{botId}/selection} through the whole filter chain.
 * The states that allow the edit and the ones that refuse it, the conditional write on the version, the replay of the
 * {@code Idempotency-Key}, the event only when the selection really changes, the 404 of another tenant equal to an
 * unknown id, and a {@code tenantId} in the body.
 */
class SelectionControllerIT extends AbstractSelectionRoutesIT {

    /** BR4.3, BR4.2: a VALIDATED bot moves to its own filters and back to the default one, without changing state. */
    @Test
    void aValidatedBotChangesItsSelectionAndKeepsItsState() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);

        MockHttpServletResponse own = selection(guest, botId, customRules("75000"));
        JsonNode afterOwn = body(call(guest, get("/api/v1/bots/" + botId)));
        MockHttpServletResponse back = selection(guest, botId, DISCOVERY);
        JsonNode afterBack = body(call(guest, get("/api/v1/bots/" + botId)));

        assertThat(own.getStatus()).isEqualTo(200);
        assertThat(body(own).get("state").asText()).isEqualTo("VALIDATED");
        assertThat(afterOwn.get("tokenSelection").get("kind").asText()).isEqualTo("CUSTOM_RULES");
        assertThat(afterOwn.get("tokenSelection").get("rules")).hasSize(2);
        assertThat(afterOwn.get("limitsVersion").asInt()).isEqualTo(1);
        assertThat(back.getStatus()).isEqualTo(200);
        assertThat(afterBack.get("tokenSelection").get("kind").asText()).isEqualTo("DISCOVERY");
        assertThat(afterBack.get("tokenSelection").get("rules")).isEmpty();
        assertThat(afterBack.get("tokenSelection").get("tokens")).isEmpty();
        assertThat(afterBack.get("state").asText()).isEqualTo("VALIDATED");
        assertThat(afterBack.get("version").asLong())
                .isEqualTo(afterOwn.get("version").asLong() + 1);
    }

    /** BR4.3: PAUSED and STOPPED accept the edit. */
    @Test
    void pausedAndStoppedBotsAcceptTheEdit() throws Exception {
        Guest guest = signIn();
        String paused = paused(guest, DISCOVERY);
        String stopped = stopped(guest, DISCOVERY);

        assertThat(selection(guest, paused, customRules("60000")).getStatus()).isEqualTo(200);
        assertThat(selection(guest, stopped, customRules("60000")).getStatus()).isEqualTo(200);
        assertThat(body(call(guest, get("/api/v1/bots/" + paused))).get("state").asText())
                .isEqualTo("PAUSED");
        assertThat(body(call(guest, get("/api/v1/bots/" + stopped)))
                        .get("state")
                        .asText())
                .isEqualTo("STOPPED");
    }

    /** BR4.3: ACTIVE, CLOSING_PENDING and DRAFT refuse with 409 BOT_STATE_FORBIDS_EDIT; nothing is written. */
    @Test
    void activeClosingAndDraftBotsRefuseTheEdit() throws Exception {
        Guest guest = signIn();
        String active = active(guest, DISCOVERY);
        String closing = active(guest, DISCOVERY);
        jdbc.sql("update bot set state = 'CLOSING_PENDING' where bot_id = :b")
                .param("b", UUID.fromString(closing))
                .update();
        String draft = draft(guest);

        for (String botId : List.of(active, closing, draft)) {
            String before = storedSelection(botId);
            long version = version(botId);

            MockHttpServletResponse refused = selection(guest, botId, customRules("60000"));

            assertThat(refused.getStatus()).isEqualTo(409);
            assertThat(problem(refused).get("code").asText()).isEqualTo("BOT_STATE_FORBIDS_EDIT");
            assertThat(storedSelection(botId)).isEqualTo(before);
            assertThat(version(botId)).isEqualTo(version);
        }
        assertThat(problem(selection(guest, active, customRules("60000")))
                        .get("detail")
                        .asText())
                .isEqualTo("Pause o bot para editar a seleção.");
        assertThat(OutboxEvents.count(jdbc, "BOT_SELECTION_CHANGED", "bot:" + active))
                .isZero();
    }

    /** NFR5.10: an If-Match with an old version is 409 BOT_CONFLICT and writes nothing; the current one passes. */
    @Test
    void anOldVersionIsAConflict() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        long current =
                body(call(guest, get("/api/v1/bots/" + botId))).get("version").asLong();

        MockHttpServletResponse stale = call(
                guest,
                json(put("/api/v1/bots/" + botId + "/selection"), customRules("60000"))
                        .header("If-Match", "\"" + (current - 1) + "\""));
        String afterStale = storedSelection(botId);
        MockHttpServletResponse fresh = call(
                guest,
                json(put("/api/v1/bots/" + botId + "/selection"), customRules("60000"))
                        .header("If-Match", String.valueOf(current)));
        MockHttpServletResponse malformed = call(
                guest,
                json(put("/api/v1/bots/" + botId + "/selection"), customRules("70000"))
                        .header("If-Match", "v1"));

        assertThat(stale.getStatus()).isEqualTo(409);
        assertThat(problem(stale).get("code").asText()).isEqualTo("BOT_CONFLICT");
        assertThat(afterStale).contains("\"DISCOVERY\"");
        assertThat(fresh.getStatus()).isEqualTo(200);
        assertThat(version(botId)).isEqualTo(current + 1);
        assertThat(malformed.getStatus()).isEqualTo(400);
        assertThat(problem(malformed).get("fields").get(0).get("field").asText())
                .isEqualTo("If-Match");
    }

    /** NFR3.8: the same key and body replays the stored answer with one event; the same key with another body is 409. */
    @Test
    void theIdempotencyKeyReplaysWithoutASecondWrite() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        String key = UUID.randomUUID().toString();

        MockHttpServletResponse first = call(guest, keyed(botId, key, customRules("60000")));
        long afterFirst = version(botId);
        MockHttpServletResponse replay = call(guest, keyed(botId, key, customRules("60000")));
        MockHttpServletResponse other = call(guest, keyed(botId, key, customRules("90000")));

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(replay.getStatus()).isEqualTo(200);
        assertThat(replay.getContentAsString()).isEqualTo(first.getContentAsString());
        assertThat(version(botId)).isEqualTo(afterFirst);
        assertThat(OutboxEvents.count(jdbc, "BOT_SELECTION_CHANGED", "bot:" + botId))
                .isEqualTo(1);
        assertThat(other.getStatus()).isEqualTo(409);
        assertThat(problem(other).get("code").asText()).isEqualTo("IDEMPOTENCY_CONFLICT");
    }

    /**
     * SD-4: the event goes only when the selection changes, a swap of mints included; it carries the kinds, the rules
     * without values and the mints added and removed. The same selection again (other key) writes nothing.
     */
    @Test
    void theEventGoesOnlyWhenTheSelectionChanges() throws Exception {
        Guest guest = signIn();
        String first = SyntheticIds.mint();
        String second = SyntheticIds.mint();
        String botId = validated(guest, tokens(first));

        assertThat(selection(guest, botId, tokens(first)).getStatus()).isEqualTo(200);
        long unchanged = OutboxEvents.count(jdbc, "BOT_SELECTION_CHANGED", "bot:" + botId);
        assertThat(selection(guest, botId, tokens(second)).getStatus()).isEqualTo(200);
        assertThat(selection(guest, botId, customRules("75000.000000")).getStatus())
                .isEqualTo(200);
        long beforeSameValue = version(botId);
        assertThat(selection(guest, botId, customRules("75000")).getStatus()).isEqualTo(200);

        assertThat(unchanged).isZero();
        assertThat(version(botId)).isEqualTo(beforeSameValue);
        List<JsonNode> events = OutboxEvents.payloads(jdbc, "BOT_SELECTION_CHANGED").stream()
                .map(this::tree)
                .filter(event -> event.get("targetRef").asText().equals("bot:" + botId))
                .toList();
        assertThat(events).hasSize(2);
        JsonNode swap = events.stream()
                .filter(event -> event.get("details").get("kindAfter").asText().equals("TOKENS"))
                .findFirst()
                .orElseThrow()
                .get("details");
        assertThat(swap.get("kindBefore").asText()).isEqualTo("TOKENS");
        // The audit refuses a whole 32-byte Base58 word (a possible wallet): the mints go abbreviated.
        assertThat(swap.get("mintsAdded").asText())
                .isEqualTo(second.substring(0, 4) + "..." + second.substring(second.length() - 4));
        assertThat(swap.get("mintsRemoved").asText())
                .isEqualTo(first.substring(0, 4) + "..." + first.substring(first.length() - 4));
        assertThat(swap.toString()).doesNotContain(first).doesNotContain(second);
        JsonNode rules = events.stream()
                .filter(event -> event.get("details").get("kindAfter").asText().equals("CUSTOM_RULES"))
                .findFirst()
                .orElseThrow()
                .get("details");
        assertThat(rules.get("rulesAfter").asText()).isEqualTo("LIQUIDITY:GTE,RISK_SCORE:LTE");
        assertThat(rules.toString()).doesNotContain("75000");
    }

    /** NFR3.3: a bot of another tenant answers exactly like an unknown id, on both routes, and never the data. */
    @Test
    void aBotOfAnotherTenantIsNotFoundLikeAnUnknownId() throws Exception {
        Guest owner = signIn();
        Guest stranger = signIn();
        String botId = validated(owner, DISCOVERY);
        String before = storedSelection(botId);

        MockHttpServletResponse foreign = selection(stranger, botId, customRules("60000"));
        MockHttpServletResponse unknown = selection(stranger, UUID.randomUUID().toString(), customRules("60000"));
        MockHttpServletResponse foreignRead = call(stranger, get("/api/v1/bots/" + botId + "/selection/last-cycle"));

        assertThat(foreign.getStatus()).isEqualTo(404);
        assertThat(unknown.getStatus()).isEqualTo(404);
        assertThat(problem(foreign).get("code").asText())
                .isEqualTo(problem(unknown).get("code").asText());
        assertThat(problem(foreign).get("title").asText())
                .isEqualTo(problem(unknown).get("title").asText());
        assertThat(foreign.getContentAsString()).doesNotContain(botId);
        assertThat(foreignRead.getStatus()).isEqualTo(404);
        assertThat(foreignRead.getContentAsString()).doesNotContain(botId);
        assertThat(storedSelection(botId)).isEqualTo(before);
    }

    /** NFR3.1, NFR3.7: a tenantId in the body is 422 BOT_SELECTION_INVALID naming the field; nothing is written. */
    @Test
    void aTenantIdInTheBodyIs422() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        long version = version(botId);

        MockHttpServletResponse response = selection(
                guest,
                botId,
                "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[],\"tenantId\":\"" + UUID.randomUUID() + "\"}");

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(problem(response).get("code").asText()).isEqualTo("BOT_SELECTION_INVALID");
        assertThat(problem(response).get("fields").get(0).get("field").asText()).isEqualTo("tenantId");
        assertThat(version(botId)).isEqualTo(version);
    }

    /** BR4.1, BR1.2: a malformed selection is 422 BOT_SELECTION_INVALID with the field in errors. */
    @Test
    void aMalformedSelectionIs422WithTheField() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);

        MockHttpServletResponse repeated = selection(guest, botId, """
                {"kind":"CUSTOM_RULES","tokens":[],"rules":[{"field":"LIQUIDITY","operator":"GTE","value":"1"},
                {"field":"LIQUIDITY","operator":"LTE","value":"9"}]}""");
        MockHttpServletResponse discoveryWithTokens = selection(
                guest,
                botId,
                "{\"kind\":\"DISCOVERY\",\"tokens\":[{\"chain\":\"solana\",\"mint\":\"" + SyntheticIds.mint()
                        + "\"}],\"rules\":[]}");

        assertThat(repeated.getStatus()).isEqualTo(422);
        assertThat(problem(repeated).get("code").asText()).isEqualTo("BOT_SELECTION_INVALID");
        assertThat(problem(repeated).get("fields").get(0).get("field").asText())
                .isEqualTo("tokenSelection.rules[1].field");
        assertThat(discoveryWithTokens.getStatus()).isEqualTo(422);
        assertThat(problem(discoveryWithTokens)
                        .get("fields")
                        .get(0)
                        .get("field")
                        .asText())
                .isEqualTo("tokenSelection.tokens");
    }

    /**
     * BR1.3 of the U1, replaced by the U3 (BR1.2, BR1.7): a REAL bot in discovery without the acceptance is refused with
     * 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED (no longer BOT_SELECTION_INVALID); its own filters never ask.
     */
    @Test
    void aRealBotUsesTheDiscoveryOnlyWithTheAcceptance() throws Exception {
        Guest guest = signIn();
        UUID realBot = realBotRow(guest);

        MockHttpServletResponse discovery = selection(guest, realBot.toString(), DISCOVERY);
        MockHttpServletResponse own = selection(guest, realBot.toString(), customRules("60000"));

        assertThat(discovery.getStatus()).isEqualTo(422);
        assertThat(problem(discovery).get("code").asText()).isEqualTo("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
        assertThat(own.getStatus()).isEqualTo(200);
        assertThat(storedSelection(realBot.toString())).contains("\"CUSTOM_RULES\"");
    }

    /** BR1.1, BR1.2, BR1.4: the wizard saves DISCOVERY with no token nor rule and validation records the fact once. */
    @Test
    void theWizardValidatesADiscoveryBotAndRecordsItsCreationFact() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);

        JsonNode detail = body(call(guest, get("/api/v1/bots/" + botId)));
        assertThat(detail.get("state").asText()).isEqualTo("VALIDATED");
        assertThat(detail.get("tokenSelection").get("kind").asText()).isEqualTo("DISCOVERY");
        ok(call(guest, json(put("/api/v1/bots/" + botId + "/draft"), stepOne(customRules("60000")))));
        ok(call(guest, json(put("/api/v1/bots/" + botId + "/draft"), "{\"step\":3}")));

        List<String> kinds = jdbc.sql("""
                        select f.selection_kind_at_creation || '|' || (f.created_at = b.created_at)
                        from bot_creation_fact f join bot b on b.bot_id = f.bot_id
                        where f.bot_id = :b""")
                .param("b", UUID.fromString(botId))
                .query(String.class)
                .list();
        assertThat(kinds).containsExactly("DISCOVERY|true");
    }

    // ----- helpers -----

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder keyed(
            String botId, String key, String body) {
        return put("/api/v1/bots/" + botId + "/selection")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private JsonNode tree(String text) {
        try {
            return json.readTree(text);
        } catch (com.fasterxml.jackson.core.JsonProcessingException failure) {
            throw new IllegalStateException("An audit payload could not be read", failure);
        }
    }

    /** A VALIDATED REAL bot of the person, written as the U4 writes it (market fixed at creation, no limits). */
    private UUID realBotRow(Guest guest) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", guest.principal().tenantId())
                .param("u", guest.principal().userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'robo real', 'MOMENTUM_VOLUME', 'v1', 'VALIDATED', now(), now(), 'REAL')""")
                .param("b", botId)
                .param("t", guest.principal().tenantId())
                .param("u", guest.principal().userId())
                .update();
        return botId;
    }
}
