package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U2, Step 11 (C2; SD-1, SD-2; NFR3.1, NFR3.2, NFR3.5; US2.1, US2.4, US2.5): the two routes
 * of the deletion through the whole filter chain with real sessions: 401 without a session, 400 without the key, the
 * 404 of a bot of another account with the same body as a random id (the bot does not change), the 409s with their
 * extensions and the 200s of the contract.
 */
class BotDeletionControllerIT extends AbstractSelectionRoutesIT {

    @Test
    void withoutASessionBothRoutesAnswer401() throws Exception {
        String botId = UUID.randomUUID().toString();

        assertThat(mvc.perform(idem(delete("/api/v1/bots/" + botId)))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(401);
        assertThat(mvc.perform(idem(post("/api/v1/bots/" + botId + "/deletion/undo")))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(401);
    }

    @Test
    void withoutTheKeyTheDeletionAnswers400() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);

        MockHttpServletResponse response = call(guest, delete("/api/v1/bots/" + botId));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(marks(botId)).isZero();
    }

    @Test
    void aValidatedBotIsMarkedWithItsDeadlineAndDisappearsFromItsRead() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);

        JsonNode result = body(call(guest, idem(delete("/api/v1/bots/" + botId))));

        assertThat(result.get("outcome").asText()).isEqualTo("MARKED");
        assertThat(result.get("undoDeadline").asText())
                .isEqualTo(clock.instant().plusSeconds(15).toString());
        assertThat(call(guest, get("/api/v1/bots/" + botId)).getStatus()).isEqualTo(404);
    }

    @Test
    void aDraftIsReallyDeletedAndANewRequestIsA404WithoutAudit() throws Exception {
        Guest guest = signIn();
        String botId = draft(guest);

        JsonNode result = body(call(guest, idem(delete("/api/v1/bots/" + botId))));
        MockHttpServletResponse again = call(guest, idem(delete("/api/v1/bots/" + botId)));

        assertThat(result.get("outcome").asText()).isEqualTo("HARD_DELETED");
        assertThat(result.has("undoDeadline")).isTrue();
        assertThat(result.get("undoDeadline").isNull()).isTrue();
        assertThat(again.getStatus()).isEqualTo(404);
        assertThat(mismatches(guest)).isZero();
    }

    @Test
    void anActiveBotIs409WithTheReasonTheStateAndThePositions() throws Exception {
        Guest guest = signIn();
        String botId = active(guest, DISCOVERY);

        MockHttpServletResponse response = call(guest, idem(delete("/api/v1/bots/" + botId)));

        assertThat(response.getStatus()).isEqualTo(409);
        JsonNode problem = problem(response);
        assertThat(problem.get("code").asText()).isEqualTo("BOT_DELETE_NOT_ALLOWED");
        assertThat(problem.get("reason").asText()).isEqualTo("STATE_ACTIVE");
        assertThat(problem.get("state").asText()).isEqualTo("ACTIVE");
        assertThat(problem.get("openPositions").asInt()).isZero();
        assertThat(problem.get("correlationId").asText()).isNotBlank();
        assertThat(response.getContentAsString()).doesNotContain("Bot\"").doesNotContain("Idempotency");
    }

    @Test
    void aWrongIfMatchIs409BotConflict() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);

        MockHttpServletResponse response =
                call(guest, idem(delete("/api/v1/bots/" + botId)).header("If-Match", "\"0\""));

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(problem(response).get("code").asText()).isEqualTo("BOT_CONFLICT");
        assertThat(marks(botId)).isZero();
    }

    @Test
    void theUndoRestoresTheBotAndALateUndoIs409() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        body(call(guest, idem(delete("/api/v1/bots/" + botId))));

        JsonNode restored = body(call(guest, idem(post("/api/v1/bots/" + botId + "/deletion/undo"))));
        assertThat(restored.get("botId").asText()).isEqualTo(botId);
        assertThat(restored.get("deletionKind").asText()).isEqualTo("MARK");
        assertThat(call(guest, get("/api/v1/bots/" + botId)).getStatus()).isEqualTo(200);

        body(call(guest, idem(delete("/api/v1/bots/" + botId))));
        clock.advance(Duration.ofSeconds(16));
        MockHttpServletResponse late = call(guest, idem(post("/api/v1/bots/" + botId + "/deletion/undo")));
        assertThat(late.getStatus()).isEqualTo(409);
        assertThat(problem(late).get("code").asText()).isEqualTo("UNDO_WINDOW_EXPIRED");
    }

    @Test
    void theBotOfAnotherAccountIsA404WithTheBodyOfARandomIdAndDoesNotChange() throws Exception {
        Guest owner = signIn();
        Guest stranger = signIn();
        String botId = validated(owner, DISCOVERY);
        long version = version(botId);

        MockHttpServletResponse strangers = call(stranger, idem(delete("/api/v1/bots/" + botId)));
        MockHttpServletResponse random = call(stranger, idem(delete("/api/v1/bots/" + UUID.randomUUID())));
        MockHttpServletResponse strangersUndo = call(stranger, idem(post("/api/v1/bots/" + botId + "/deletion/undo")));
        MockHttpServletResponse randomUndo =
                call(stranger, idem(post("/api/v1/bots/" + UUID.randomUUID() + "/deletion/undo")));

        assertThat(strangers.getStatus()).isEqualTo(404);
        assertThat(withoutCorrelation(strangers)).isEqualTo(withoutCorrelation(random));
        assertThat(withoutCorrelation(strangersUndo)).isEqualTo(withoutCorrelation(randomUndo));
        assertThat(marks(botId)).isZero();
        assertThat(version(botId)).isEqualTo(version);
        assertThat(call(owner, get("/api/v1/bots/" + botId)).getStatus()).isEqualTo(200);
    }

    @Test
    void theListShowsTheKindOfDeletionOfEachBot() throws Exception {
        Guest guest = signIn();
        String draft = draft(guest);
        String validated = validated(guest, DISCOVERY);
        String active = active(guest, DISCOVERY);

        JsonNode page = body(call(guest, get("/api/v1/bots")));

        for (JsonNode item : page.get("items")) {
            String id = item.get("botId").asText();
            String expected = id.equals(draft) ? "HARD_DELETE" : id.equals(validated) ? "MARK" : "REFUSED";
            if (id.equals(draft) || id.equals(validated) || id.equals(active)) {
                assertThat(item.get("deletionKind").asText()).as(id).isEqualTo(expected);
            }
        }
        assertThat(body(call(guest, get("/api/v1/bots/" + validated)))
                        .get("deletionKind")
                        .asText())
                .isEqualTo("MARK");
    }

    private JsonNode withoutCorrelation(MockHttpServletResponse response) throws Exception {
        ObjectNode node = (ObjectNode) json.readTree(response.getContentAsString());
        node.remove("correlationId");
        return node;
    }

    private long marks(String botId) {
        return jdbc.sql("select count(*) from bot_deletion where bot_id = cast(:b as uuid)")
                .param("b", botId)
                .query(Long.class)
                .single();
    }

    private long mismatches(Guest guest) {
        return jdbc.sql("select count(*) from audit_outbox where payload->>'action' = 'TENANT_MISMATCH'"
                        + " and payload->>'actor' = :actor")
                .param("actor", guest.principal().userId().toString())
                .query(Long.class)
                .single();
    }
}
