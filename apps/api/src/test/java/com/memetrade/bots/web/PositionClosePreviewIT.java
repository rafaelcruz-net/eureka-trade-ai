package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.testsupport.OutboxEvents;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, review iteration 1, finding 2 (functional-spec.md F6 item 1; rules.md BR5.2, BR2.1;
 * security-design.md SD-1): {@code GET /api/v1/bots/{botId}/position-close-requests/preview}, the open REAL positions
 * of a stopped bot with the quantity of the bot available now, read as the request reads them, through the whole filter
 * chain. A read: nothing is written.
 */
class PositionClosePreviewIT extends AbstractRealCloseRoutesIT {

    @Test
    void aStoppedRealBotListsEachTokenWithItsAvailableQuantityAsTextWithoutWriting() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        long before = version(stopped.botId());

        MockHttpServletResponse response = preview(bearer, stopped.botId());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        JsonNode positions = body(response).get("positions");
        assertThat(positions).hasSize(1);
        assertThat(positions.get(0).get("mint").asText()).isEqualTo(stopped.mint());
        assertThat(positions.get(0).get("availableBaseUnits").isTextual())
                .as("base units travel as text, never as a JSON number")
                .isTrue();
        assertThat(positions.get(0).get("availableBaseUnits").asText()).isEqualTo(Long.toString(UNITS));
        assertThat(requests(stopped.botId())).isZero();
        assertThat(version(stopped.botId())).isEqualTo(before);
    }

    @Test
    void aBotWithoutPositionsListsNothing() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse response = preview(bearer, stopped.botId());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).get("positions")).isEmpty();
    }

    @Test
    void theBotOfAnotherAccountIs404AndItsPositionsAreNeverRead() throws Exception {
        Stopped mine = stoppedWith(UNITS);
        Stopped theirs = stoppedWith(UNITS);
        String bearer = bearer(mine.setup());

        MockHttpServletResponse response = withHoldingsUnavailable(() -> preview(bearer, theirs.botId()));

        // With the read switched to unavailable, a read of their positions would answer 503: the 404 proves none.
        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(body(response).get("code").asText()).isEqualTo("NOT_FOUND");
        assertThat(response.getContentAsString()).doesNotContain(theirs.mint());
        assertThat(preview(bearer, UUID.randomUUID()).getStatus()).isEqualTo(404);
        assertThat(eventually(() -> OutboxEvents.count(jdbc, "TENANT_MISMATCH", "bot:" + theirs.botId())))
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    void aDeletedBotIs404() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        assertThat(deleteBot(bearer, stopped.botId()).getStatus()).isEqualTo(200);
        assertThat(marks(stopped.botId())).isEqualTo(1);

        assertThat(preview(bearer, stopped.botId()).getStatus()).isEqualTo(404);
    }

    @Test
    void aPaperBotOrARealBotThatIsNotStoppedIs409BeforeAnyReadOfPositions() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        UUID paper = paperBotRow(stopped.tenantId(), stopped.userId(), "STOPPED");

        MockHttpServletResponse paperAnswer = withHoldingsUnavailable(() -> preview(bearer, paper));
        state(stopped.botId(), "ACTIVE");
        MockHttpServletResponse active = withHoldingsUnavailable(() -> preview(bearer, stopped.botId()));

        // With the read switched to unavailable, a read would answer 503: the 409 proves that nothing was read.
        assertThat(problemCode(paperAnswer)).isEqualTo("409 BOT_STATE_FORBIDS_CLOSE");
        assertThat(problemCode(active)).isEqualTo("409 BOT_STATE_FORBIDS_CLOSE");
    }

    @Test
    void eitherFlagOffIs409RealDisabled() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse closeOff =
                withProperty("memetrade.real.close-requests.enabled", "false", () -> preview(bearer, stopped.botId()));

        assertThat(problemCode(closeOff)).isEqualTo("409 REAL_DISABLED");
    }

    @Test
    void anUnavailableReadOfThePositionsIs503() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse response = withHoldingsUnavailable(() -> preview(bearer, stopped.botId()));

        assertThat(problemCode(response)).isEqualTo("503 POSITIONS_UNAVAILABLE");
        assertThat(response.getContentAsString()).doesNotContain(stopped.mint());
        assertThat(requests(stopped.botId())).isZero();
    }

    private MockHttpServletResponse preview(String bearer, UUID botId) throws Exception {
        return mvc.perform(get("/api/v1/bots/" + botId + "/position-close-requests/preview")
                        .header("Authorization", bearer))
                .andReturn()
                .getResponse();
    }

    private String problemCode(MockHttpServletResponse response) throws Exception {
        return response.getStatus() + " " + body(response).get("code").asText();
    }

    private static long eventually(java.util.function.LongSupplier count) throws InterruptedException {
        for (int attempt = 0; attempt < 50; attempt++) {
            long value = count.getAsLong();
            if (value > 0) {
                return value;
            }
            Thread.sleep(100);
        }
        return count.getAsLong();
    }
}
