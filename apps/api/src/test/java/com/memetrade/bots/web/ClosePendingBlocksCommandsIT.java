package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 9, written BEFORE the code (rules.md BR4.4; reliability-design.md RD-4): while a
 * close request of the bot is open, activating, resuming and editing the bot answer {@code 409 BOT_CONFLICT} with the
 * reason {@code CLOSE_PENDING}, and nothing changes; once the request ended, the edit goes through again.
 */
class ClosePendingBlocksCommandsIT extends AbstractRealCloseRoutesIT {

    @Test
    void activatingResumingAndEditingABotWithAnOpenRequestAre409ClosePending() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        assertThat(requestClose(bearer, stopped.botId()).getStatus()).isEqualTo(202);
        long version = version(stopped.botId());

        assertClosePending(command(bearer, stopped.botId(), "start"));
        assertClosePending(command(bearer, stopped.botId(), "resume"));
        assertClosePending(selection(bearer, stopped.botId()));

        assertThat(version(stopped.botId())).isEqualTo(version);
        assertThat(jdbc.sql("select state from bot where bot_id = :b")
                        .param("b", stopped.botId())
                        .query(String.class)
                        .single())
                .isEqualTo("STOPPED");
    }

    @Test
    void withoutAnOpenRequestTheEditOfAStoppedRealBotGoesThrough() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        assertThat(selection(bearer, stopped.botId()).getStatus()).isEqualTo(200);
    }

    private MockHttpServletResponse command(String bearer, UUID botId, String command) throws Exception {
        return call(bearer, UUID.randomUUID().toString(), post("/api/v1/bots/" + botId + "/commands/" + command));
    }

    private MockHttpServletResponse selection(String bearer, UUID botId) throws Exception {
        return call(
                bearer,
                UUID.randomUUID().toString(),
                put("/api/v1/bots/" + botId + "/selection").content(AbstractSelectionRoutesIT.customRules("60000")));
    }

    private void assertClosePending(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(409);
        JsonNode problem = body(response);
        assertThat(problem.get("code").asText()).isEqualTo("BOT_CONFLICT");
        assertThat(problem.get("reason").asText()).isEqualTo("CLOSE_PENDING");
    }
}
