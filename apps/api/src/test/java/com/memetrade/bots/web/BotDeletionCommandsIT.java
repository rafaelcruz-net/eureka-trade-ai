package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U2, Step 12 (BR4.3; SD-1; NFR3.5; AC2.1.4): no command changes a bot marked as deleted:
 * {@code PUT /draft}, {@code POST /commands/{command}}, {@code POST /limits} and {@code PUT /selection} answer
 * {@code 409 BOT_CONFLICT} under the lock of the bot, write nothing and send no event.
 */
class BotDeletionCommandsIT extends AbstractSelectionRoutesIT {

    @Test
    void everyCommandOnAMarkedBotIs409BotConflictAndWritesNothing() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        body(call(guest, idem(delete("/api/v1/bots/" + botId))));
        long version = version(botId);
        long events = events(botId);

        assertConflict(call(guest, json(put("/api/v1/bots/" + botId + "/draft"), stepOne(DISCOVERY))));
        assertConflict(call(guest, idem(post("/api/v1/bots/" + botId + "/commands/start"))));
        assertConflict(call(guest, json(post("/api/v1/bots/" + botId + "/limits"), """
                        {"maxOrderSize":"100.000000","maxTokenExposure":"200.000000","maxTotalExposure":"500.000000",
                        "maxDailyLoss":"50.000000","maxDrawdown":"10.0000","maxSlippage":"2.0000",
                        "minLiquidity":"10000.000000","minIntervalSeconds":240}""")));
        assertConflict(selection(guest, botId, tokens("So1anaSynthMint1111111111111111111111111111")));

        assertThat(version(botId)).isEqualTo(version);
        assertThat(events(botId)).isEqualTo(events);
        assertThat(jdbc.sql("select state from bot where bot_id = cast(:b as uuid)")
                        .param("b", botId)
                        .query(String.class)
                        .single())
                .isEqualTo("VALIDATED");
    }

    @Test
    void aStoppedMarkedBotCannotBeStartedAgain() throws Exception {
        Guest guest = signIn();
        String botId = stopped(guest, DISCOVERY);
        body(call(guest, idem(delete("/api/v1/bots/" + botId))));

        MockHttpServletResponse resume = call(guest, idem(post("/api/v1/bots/" + botId + "/commands/resume")));

        assertConflict(resume);
    }

    @Test
    void afterTheUndoTheCommandsWorkAgain() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        body(call(guest, idem(delete("/api/v1/bots/" + botId))));
        body(call(guest, idem(post("/api/v1/bots/" + botId + "/deletion/undo"))));

        JsonNode started = body(call(guest, idem(post("/api/v1/bots/" + botId + "/commands/start"))));

        assertThat(started.get("state").asText()).isEqualTo("ACTIVE");
    }

    private void assertConflict(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(409);
        assertThat(problem(response).get("code").asText()).isEqualTo("BOT_CONFLICT");
    }

    private long events(String botId) {
        return jdbc.sql("select count(*) from audit_outbox where payload->>'targetRef' = :t")
                .param("t", "bot:" + botId)
                .query(Long.class)
                .single();
    }
}
