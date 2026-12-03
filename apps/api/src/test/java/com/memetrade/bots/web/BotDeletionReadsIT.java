package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U2, Step 12 (BR4.1, BR4.2; NFR3.5; US3.2): the product reads do not show nor count a bot
 * marked as deleted: the list, its counts (matching and total) and the reads of the bot by its id answer the 404 of an
 * unknown bot, without any audit of another tenant. The undo brings it back.
 */
class BotDeletionReadsIT extends AbstractSelectionRoutesIT {

    @Test
    void theListAndItsCountsLeaveTheMarkedBotOut() throws Exception {
        Guest guest = signIn();
        String kept = validated(guest, DISCOVERY);
        String deleted = validated(guest, DISCOVERY);

        body(call(guest, idem(delete("/api/v1/bots/" + deleted))));
        JsonNode page = body(call(guest, get("/api/v1/bots")));

        assertThat(ids(page)).contains(kept).doesNotContain(deleted);
        assertThat(page.get("totalCount").asLong()).isEqualTo(1);
        assertThat(page.get("matchingCount").asLong()).isEqualTo(1);
        JsonNode validatedOnly = body(call(guest, get("/api/v1/bots?state=VALIDATED")));
        assertThat(validatedOnly.get("matchingCount").asLong()).isEqualTo(1);
        assertThat(ids(validatedOnly)).doesNotContain(deleted);
    }

    @Test
    void theReadsOfTheMarkedBotByItsIdAreA404WithoutAudit() throws Exception {
        Guest guest = signIn();
        String deleted = validated(guest, DISCOVERY);
        body(call(guest, idem(delete("/api/v1/bots/" + deleted))));

        for (String route : List.of(
                "/api/v1/bots/" + deleted,
                "/api/v1/bots/" + deleted + "/selection/last-cycle",
                "/api/v1/bots/" + deleted + "/decisions")) {
            assertThat(call(guest, get(route)).getStatus()).as(route).isEqualTo(404);
        }
        assertThat(jdbc.sql("select count(*) from audit_outbox where payload->>'action' = 'TENANT_MISMATCH'"
                                + " and payload->>'actor' = :actor")
                        .param("actor", guest.principal().userId().toString())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void theUndoBringsTheBotBackToTheListAndToItsRead() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        body(call(guest, idem(delete("/api/v1/bots/" + botId))));

        body(call(guest, idem(post("/api/v1/bots/" + botId + "/deletion/undo"))));

        assertThat(ids(body(call(guest, get("/api/v1/bots"))))).contains(botId);
        assertThat(call(guest, get("/api/v1/bots/" + botId)).getStatus()).isEqualTo(200);
    }

    @Test
    void theActiveCountIsNeverChangedByAMarkedBot() throws Exception {
        Guest guest = signIn();
        active(guest, DISCOVERY);
        String stopped = stopped(guest, DISCOVERY);

        body(call(guest, idem(delete("/api/v1/bots/" + stopped))));
        JsonNode page = body(call(guest, get("/api/v1/bots")));

        assertThat(page.get("activeCount").asLong()).isEqualTo(1);
        assertThat(page.get("totalCount").asLong()).isEqualTo(1);
    }

    private static List<String> ids(JsonNode page) {
        List<String> ids = new ArrayList<>();
        page.get("items").forEach(item -> ids.add(item.get("botId").asText()));
        return ids;
    }
}
