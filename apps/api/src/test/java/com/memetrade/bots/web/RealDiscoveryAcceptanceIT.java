package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.memetrade.testsupport.OutboxEvents;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 5 of 261201-bot-delete-discovery U3, written BEFORE the change of the service from the business rules (US4.1;
 * BR1.1 to BR1.10; NFR3.1 to NFR3.4, NFR3.6; security-design.md SD-1): the acceptance of a REAL bot in discovery on the
 * existing routes, through the whole filter chain. The validation of the draft (step 3), the edit of the selection and
 * the activation refuse without it with {@code 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED} and change nothing; with it, one
 * row per accepted write (origin, tenant and person of the token) and one {@code REAL_DISCOVERY_ACCEPTED}. The REAL bots
 * are written as rows (the default configuration refuses a REAL creation); synthetic ids only.
 */
class RealDiscoveryAcceptanceIT extends AbstractSelectionRoutesIT {

    /** BR1.1, BR1.8: step 3 of a REAL draft in discovery without the acceptance is 422; the draft stays as it was. */
    @Test
    void theValidationOfARealDraftInDiscoveryWithoutTheAcceptanceIsRefused() throws Exception {
        Guest guest = signIn();
        String botId = realDiscoveryDraft(guest);

        MockHttpServletResponse refused = call(guest, json(put(draftPath(botId)), VALIDATE));
        MockHttpServletResponse refusedFalse =
                call(guest, json(put(draftPath(botId)), "{\"step\":3,\"realDiscoveryAccepted\":false}"));

        assertThat(refused.getStatus()).isEqualTo(422);
        assertThat(problem(refused).get("code").asText()).isEqualTo("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
        assertThat(refusedFalse.getStatus()).isEqualTo(422);
        assertThat(state(botId)).isEqualTo("DRAFT");
        assertThat(acceptances(botId)).isZero();
        assertThat(eventually(() -> OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTANCE_MISSING", "bot:" + botId)))
                .as("the refusal is audited after the rollback, once per hour for the same person, bot and route")
                .isEqualTo(1);
    }

    /** BR1.1, BR1.3, BR1.8: with the acceptance the bot is VALIDATED, with one WIZARD_VALIDATE row and its event. */
    @Test
    void theValidationWithTheAcceptanceRecordsItWithTheTenantAndThePersonOfTheToken() throws Exception {
        Guest guest = signIn();
        String botId = realDiscoveryDraft(guest);

        ok(call(guest, json(put(draftPath(botId)), VALIDATE_ACCEPTED)));

        assertThat(state(botId)).isEqualTo("VALIDATED");
        assertThat(rows(botId))
                .containsExactly("WIZARD_VALIDATE|" + guest.principal().tenantId() + "|"
                        + guest.principal().userId());
        assertThat(OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTED", "bot:" + botId))
                .isEqualTo(1);
        String payload = OutboxEvents.payloads(jdbc, "REAL_DISCOVERY_ACCEPTED").stream()
                .filter(event -> event.contains(botId))
                .findFirst()
                .orElseThrow();
        assertThat(payload).contains("WIZARD_VALIDATE").doesNotContain("Bot real");
    }

    /** BR1.7: step 1 keeps the discovery of a REAL draft without any acceptance. */
    @Test
    void stepOneSavesTheDiscoveryOfARealDraftWithoutTheAcceptance() throws Exception {
        Guest guest = signIn();
        String botId = realDiscoveryDraft(guest);

        assertThat(storedSelection(botId)).contains("\"DISCOVERY\"");
        assertThat(state(botId)).isEqualTo("DRAFT");
        assertThat(acceptances(botId)).isZero();
    }

    /** BR1.2: the edit to the discovery without the acceptance is 422 and the bot does not change. */
    @Test
    void theEditToTheDiscoveryWithoutTheAcceptanceIsRefused() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        String before = storedSelection(botId);
        long version = version(botId);

        MockHttpServletResponse refused = selection(guest, botId, DISCOVERY);

        assertThat(refused.getStatus()).isEqualTo(422);
        assertThat(problem(refused).get("code").asText()).isEqualTo("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
        assertThat(storedSelection(botId)).isEqualTo(before);
        assertThat(version(botId)).isEqualTo(version);
        assertThat(acceptances(botId)).isZero();
    }

    /** BR1.2, BR1.3: with the acceptance the selection changes and one EDIT_SELECTION row is written with both events. */
    @Test
    void theEditToTheDiscoveryWithTheAcceptanceRecordsIt() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        long version = version(botId);

        ok(selection(guest, botId, ACCEPTED_DISCOVERY));

        assertThat(storedSelection(botId)).contains("\"DISCOVERY\"");
        assertThat(version(botId)).isEqualTo(version + 1);
        assertThat(rows(botId)).singleElement().asString().startsWith("EDIT_SELECTION|");
        assertThat(OutboxEvents.count(jdbc, "BOT_SELECTION_CHANGED", "bot:" + botId))
                .isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTED", "bot:" + botId))
                .isEqualTo(1);
    }

    /** BR1.4: "Salvar" again without a change records only the acceptance; the version of the bot does not move. */
    @Test
    void savingTheDiscoveryAgainRecordsOnlyTheAcceptance() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        ok(selection(guest, botId, ACCEPTED_DISCOVERY));
        long version = version(botId);

        MockHttpServletResponse again = selection(guest, botId, ACCEPTED_DISCOVERY);
        MockHttpServletResponse withoutIt = selection(guest, botId, DISCOVERY);

        assertThat(again.getStatus()).isEqualTo(200);
        assertThat(version(botId)).isEqualTo(version);
        assertThat(acceptances(botId)).isEqualTo(2);
        assertThat(OutboxEvents.count(jdbc, "BOT_SELECTION_CHANGED", "bot:" + botId))
                .isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTED", "bot:" + botId))
                .isEqualTo(2);
        assertThat(withoutIt.getStatus()).as("each write asks again (Q2)").isEqualTo(422);
    }

    /** BR1.5, BR1.6: own rules and tokens never ask; leaving the discovery keeps the earlier acceptances. */
    @Test
    void ownRulesAndTokensNeverAskAndKeepTheEarlierAcceptances() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        ok(selection(guest, botId, ACCEPTED_DISCOVERY));

        MockHttpServletResponse own = selection(guest, botId, customRules("70000"));
        MockHttpServletResponse chosen = selection(guest, botId, tokens(com.memetrade.testsupport.SyntheticIds.mint()));

        assertThat(own.getStatus()).isEqualTo(200);
        assertThat(chosen.getStatus()).isEqualTo(200);
        assertThat(acceptances(botId)).isEqualTo(1);
    }

    /** BR1.9: a REAL bot in discovery whose acceptances were removed by force is not activated (422). */
    @Test
    void theActivationWithoutAnyAcceptanceIsRefused() throws Exception {
        Guest guest = signIn();
        String botId = realDiscoveryDraft(guest);
        ok(call(guest, json(put(draftPath(botId)), VALIDATE_ACCEPTED)));
        connect(OWNER)
                .sql("delete from bot_real_discovery_acceptance where bot_id = :b")
                .param("b", UUID.fromString(botId))
                .update();

        MockHttpServletResponse start = call(guest, idem(post("/api/v1/bots/" + botId + "/commands/start")));

        assertThat(start.getStatus()).isEqualTo(422);
        assertThat(problem(start).get("code").asText()).isEqualTo("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
        assertThat(state(botId)).isEqualTo("VALIDATED");
    }

    /** NFR3.2: a bot of another tenant is 404 like an unknown id, before any check of the acceptance; nothing written. */
    @Test
    void aBotOfAnotherTenantIsNotFoundAndRecordsNoAcceptance() throws Exception {
        Guest owner = signIn();
        Guest stranger = signIn();
        String botId = realValidated(owner, customRules("60000"));

        MockHttpServletResponse foreign = selection(stranger, botId, ACCEPTED_DISCOVERY);
        MockHttpServletResponse foreignDraft = call(stranger, json(put(draftPath(botId)), VALIDATE_ACCEPTED));

        assertThat(foreign.getStatus()).isEqualTo(404);
        assertThat(foreignDraft.getStatus()).isEqualTo(404);
        assertThat(acceptances(botId)).isZero();
    }

    /** NFR3.1: the tenant never comes from the body: an undeclared tenantId is refused and nothing is written. */
    @Test
    void aTenantIdInTheBodyIsRefusedAndRecordsNothing() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));

        MockHttpServletResponse response = selection(
                guest,
                botId,
                "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[],\"realDiscoveryAccepted\":true,\"tenantId\":\""
                        + UUID.randomUUID() + "\"}");

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(problem(response).get("code").asText()).isEqualTo("BOT_SELECTION_INVALID");
        assertThat(acceptances(botId)).isZero();
    }

    /** BR1.3, BR1.10: the same Idempotency-Key repeated answers the stored response and records no second acceptance. */
    @Test
    void theSameKeyRepeatedRecordsOneAcceptance() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        String key = UUID.randomUUID().toString();

        MockHttpServletResponse first = call(guest, keyed(botId, key, ACCEPTED_DISCOVERY));
        MockHttpServletResponse replay = call(guest, keyed(botId, key, ACCEPTED_DISCOVERY));

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(replay.getStatus()).isEqualTo(200);
        assertThat(replay.getContentAsString()).isEqualTo(first.getContentAsString());
        assertThat(acceptances(botId)).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTED", "bot:" + botId))
                .isEqualTo(1);
    }

    /** BR1.10: an ignored field is normalised: sending it on a PAPER bot and repeating without it is the same content. */
    @Test
    void anIgnoredFieldDoesNotChangeTheComparisonOfTheKey() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, customRules("60000"));
        String key = UUID.randomUUID().toString();

        MockHttpServletResponse first = call(guest, keyed(botId, key, ACCEPTED_DISCOVERY));
        MockHttpServletResponse withoutField = call(guest, keyed(botId, key, DISCOVERY));

        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(withoutField.getStatus()).isEqualTo(200);
        assertThat(withoutField.getContentAsString()).isEqualTo(first.getContentAsString());
        assertThat(acceptances(botId)).isZero();
    }

    /**
     * Step 8 (NFR3.7, NFR3.8; SD-2): five refusals of the same person, bot and route within one minute write ONE event
     * of the limited audit and count five in the metric; another route of the same bot writes again.
     */
    @Test
    void fiveRefusalsInAMinuteWriteOneEventAndCountFive() throws Exception {
        Guest guest = signIn();
        String botId = realValidated(guest, customRules("60000"));
        double before = refusals("SELECTION");

        for (int i = 0; i < 5; i++) {
            assertThat(selection(guest, botId, DISCOVERY).getStatus()).isEqualTo(422);
        }
        String draft = realDiscoveryDraft(guest);
        assertThat(call(guest, json(put(draftPath(draft)), VALIDATE)).getStatus())
                .isEqualTo(422);

        assertThat(refusals("SELECTION") - before).isEqualTo(5.0);
        assertThat(eventually(() -> OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTANCE_MISSING", "bot:" + botId)))
                .isEqualTo(1);
        assertThat(eventually(() -> OutboxEvents.count(jdbc, "REAL_DISCOVERY_ACCEPTANCE_MISSING", "bot:" + draft)))
                .isEqualTo(1);
        String payload = OutboxEvents.payloads(jdbc, "REAL_DISCOVERY_ACCEPTANCE_MISSING").stream()
                .filter(event -> event.contains(botId))
                .findFirst()
                .orElseThrow();
        assertThat(json.readTree(payload).get("details").get("route").asText()).isEqualTo("SELECTION");
        assertThat(payload).doesNotContain("Bot real");
    }

    @org.springframework.beans.factory.annotation.Autowired
    private io.micrometer.core.instrument.MeterRegistry meters;

    private double refusals(String route) {
        return meters.get("bot_real_discovery_acceptance_refusals")
                .tag("route", route)
                .counter()
                .count();
    }

    // ----- helpers -----

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder keyed(
            String botId, String key, String body) {
        return put("/api/v1/bots/" + botId + "/selection")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private String state(String botId) {
        return jdbc.sql("select state from bot where bot_id = :b")
                .param("b", UUID.fromString(botId))
                .query(String.class)
                .single();
    }

    private long acceptances(String botId) {
        return jdbc.sql("select count(*) from bot_real_discovery_acceptance where bot_id = :b")
                .param("b", UUID.fromString(botId))
                .query(Long.class)
                .single();
    }

    private List<String> rows(String botId) {
        return jdbc.sql("select origin || '|' || tenant_id || '|' || user_id from bot_real_discovery_acceptance"
                        + " where bot_id = :b order by accepted_at")
                .param("b", UUID.fromString(botId))
                .query(String.class)
                .list();
    }

    /** The limited audit of a refusal is written by its own thread: waits up to 5 s for the count to settle above 0. */
    private static long eventually(java.util.function.LongSupplier count) throws InterruptedException {
        long until = System.nanoTime() + java.time.Duration.ofSeconds(5).toNanos();
        long value = count.getAsLong();
        while (value == 0 && System.nanoTime() < until) {
            Thread.sleep(50);
            value = count.getAsLong();
        }
        return value;
    }
}
