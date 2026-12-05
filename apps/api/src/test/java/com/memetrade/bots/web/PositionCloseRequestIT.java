package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.realexecution.api.PositionExitGuard;
import com.memetrade.testsupport.OutboxEvents;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 9, written BEFORE the code (rules.md BR1.1 to BR1.5, BR1.10, BR4.3;
 * functional-spec.md F1 and F3; security-design.md SD-1; NFR3.1, NFR3.2, NFR3.10): {@code POST} and {@code GET} of
 * {@code /api/v1/bots/{botId}/position-close-requests} for a REAL bot, through the whole filter chain.
 */
class PositionCloseRequestIT extends AbstractRealCloseRoutesIT {

    @Test
    void aStoppedRealBotWithAPositionAnswers202WithTheRequestItsItemsAndTheNewVersion() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        long before = version(stopped.botId());

        MockHttpServletResponse response = requestClose(bearer, stopped.botId());

        assertThat(response.getStatus()).isEqualTo(202);
        JsonNode request = body(response);
        assertThat(request.get("status").asText()).isEqualTo("OPEN");
        assertThat(request.get("positions")).hasSize(1);
        assertThat(request.get("positions").get(0).get("mint").asText()).isEqualTo(stopped.mint());
        assertThat(request.get("positions").get(0).get("status").asText()).isEqualTo("CLOSING");
        assertThat(request.get("botVersion").asLong()).isEqualTo(before + 1);
        assertThat(version(stopped.botId())).isEqualTo(before + 1);
        assertThat(requests(stopped.botId())).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_CLOSE_REQUESTED", "bot:" + stopped.botId()))
                .isEqualTo(1);
        UUID requestId = UUID.fromString(request.get("requestId").asText());
        JsonNode read = body(closeStatus(bearer, stopped.botId(), requestId));
        assertThat(read.get("requestId").asText()).isEqualTo(requestId.toString());
        assertThat(read.get("positions").get(0).get("status").asText()).isEqualTo("CLOSING");
    }

    @Test
    void aRealBotThatIsNotStoppedOrAPaperBotAnswers409BotStateForbidsClose() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        state(stopped.botId(), "ACTIVE");

        assertThat(problemCode(requestClose(bearer, stopped.botId()))).isEqualTo("409 BOT_STATE_FORBIDS_CLOSE");

        state(stopped.botId(), "PAUSED");
        assertThat(problemCode(requestClose(bearer, stopped.botId()))).isEqualTo("409 BOT_STATE_FORBIDS_CLOSE");

        UUID paper = paperBotRow(stopped.tenantId(), stopped.userId(), "STOPPED");
        assertThat(problemCode(requestClose(bearer, paper))).isEqualTo("409 BOT_STATE_FORBIDS_CLOSE");
        assertThat(requests(stopped.botId())).isZero();
        assertThat(requests(paper)).isZero();
        assertThat(eventually(() -> OutboxEvents.count(jdbc, "REAL_CLOSE_REQUEST_REFUSED", "bot:" + stopped.botId())))
                .as("the refusals are audited (limited to one per hour per person, bot and reason)")
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    void eitherFlagOffAnswers409RealDisabledWithoutWriting() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse closeOff = withProperty(
                "memetrade.real.close-requests.enabled", "false", () -> requestClose(bearer, stopped.botId()));
        MockHttpServletResponse realOff =
                withProperty("memetrade.real.enabled", "false", () -> requestClose(bearer, stopped.botId()));

        assertThat(problemCode(closeOff)).isEqualTo("409 REAL_DISABLED");
        assertThat(problemCode(realOff)).isEqualTo("409 REAL_DISABLED");
        assertThat(requests(stopped.botId())).isZero();
    }

    @Test
    void aSecondRequestWhileOneIsOpenAnswers409CloseRequestAlreadyOpen() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        assertThat(requestClose(bearer, stopped.botId()).getStatus()).isEqualTo(202);

        assertThat(problemCode(requestClose(bearer, stopped.botId()))).isEqualTo("409 CLOSE_REQUEST_ALREADY_OPEN");
        assertThat(requests(stopped.botId())).isEqualTo(1);
    }

    /**
     * Review iteration 1, finding 3 (F6 "Ver encerramento" after a reload): the open request is named by the read of
     * the bot and by the 409 of a second request; once it ends, the bot names none.
     */
    @Test
    void theOpenRequestIsNamedByTheReadOfTheBotAndByThe409UntilItEnds() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        assertThat(bot(bearer, stopped.botId()).get("openCloseRequestId").isNull())
                .as("no request yet: the field is sent as null")
                .isTrue();
        JsonNode created = body(requestClose(bearer, stopped.botId()));
        String requestId = created.get("requestId").asText();
        assertThat(created.get("positions").get(0).get("plannedBaseUnits").isTextual())
                .isTrue();
        assertThat(created.get("positions").get(0).get("plannedBaseUnits").asText())
                .isEqualTo(Long.toString(UNITS));

        MockHttpServletResponse again = requestClose(bearer, stopped.botId());

        assertThat(problemCode(again)).isEqualTo("409 CLOSE_REQUEST_ALREADY_OPEN");
        assertThat(body(again).get("requestId").asText()).isEqualTo(requestId);
        assertThat(bot(bearer, stopped.botId()).get("openCloseRequestId").asText())
                .isEqualTo(requestId);
        assertThat(body(closeStatus(bearer, stopped.botId(), UUID.fromString(requestId)))
                        .get("positions")
                        .get(0)
                        .get("plannedBaseUnits")
                        .asText())
                .isEqualTo(Long.toString(UNITS));

        // The item ends (nothing left to sell): the request is no longer open, and the bot names none.
        jdbc.sql("update real_close_item set ended_at = now(), end_reason = 'NOTHING_TO_SELL' where request_id = :r")
                .param("r", UUID.fromString(requestId))
                .update();
        assertThat(bot(bearer, stopped.botId()).get("openCloseRequestId").isNull())
                .isTrue();
    }

    @Test
    void theOtherRefusalsNeverCarryARequestIdAndAPaperBotNeverNamesARequest() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        UUID paper = paperBotRow(stopped.tenantId(), stopped.userId(), "STOPPED");

        MockHttpServletResponse none = requestClose(bearer, stopped.botId());

        assertThat(problemCode(none)).isEqualTo("409 NO_OPEN_POSITIONS");
        assertThat(body(none).has("requestId")).isFalse();
        assertThat(bot(bearer, paper).get("openCloseRequestId").isNull()).isTrue();
    }

    private JsonNode bot(String bearer, UUID botId) throws Exception {
        MockHttpServletResponse response = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/bots/" + botId)
                                .header("Authorization", bearer))
                .andReturn()
                .getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        return body(response);
    }

    @Test
    void anOrderOfTheBotInProgressAnswers409OrderInProgress() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        com.memetrade.realexecution.CloseRequestRows.order(
                jdbc,
                stopped.setup(),
                stopped.botId(),
                "BOT",
                null,
                com.memetrade.testsupport.SyntheticIds.mint(),
                "PROPOSED");

        assertThat(problemCode(requestClose(bearer, stopped.botId()))).isEqualTo("409 ORDER_IN_PROGRESS");
        assertThat(requests(stopped.botId())).isZero();
    }

    @Test
    void aBotWithoutPositionsAnswers409NoOpenPositions() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());

        assertThat(problemCode(requestClose(bearer, stopped.botId()))).isEqualTo("409 NO_OPEN_POSITIONS");
        assertThat(requests(stopped.botId())).isZero();
    }

    @Test
    void anUnavailableReadOfThePositionsAnswers503WithoutWriting() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse response = withHoldingsUnavailable(() -> requestClose(bearer, stopped.botId()));

        assertThat(problemCode(response)).isEqualTo("503 POSITIONS_UNAVAILABLE");
        assertThat(requests(stopped.botId())).isZero();
    }

    @Test
    void theSameKeyReturnsTheSameAnswerWithoutASecondRequest() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        String key = UUID.randomUUID().toString();

        MockHttpServletResponse first = requestClose(bearer, stopped.botId(), key);
        MockHttpServletResponse again = requestClose(bearer, stopped.botId(), key);

        assertThat(again.getStatus()).isEqualTo(202);
        assertThat(body(again).get("requestId")).isEqualTo(body(first).get("requestId"));
        assertThat(requests(stopped.botId())).isEqualTo(1);
    }

    @Test
    void theBotOfAnotherAccountIs404AuditedAndItsRequestIsNeverRead() throws Exception {
        Stopped mine = stoppedWith(UNITS);
        Stopped theirs = stoppedWith(UNITS);
        String bearer = bearer(mine.setup());
        String theirBearer = bearer(theirs.setup());
        UUID theirRequest = UUID.fromString(
                body(requestClose(theirBearer, theirs.botId())).get("requestId").asText());

        MockHttpServletResponse post = requestClose(bearer, theirs.botId());
        MockHttpServletResponse read = closeStatus(bearer, theirs.botId(), theirRequest);
        MockHttpServletResponse otherBot = closeStatus(theirBearer, UUID.randomUUID(), theirRequest);
        MockHttpServletResponse otherRequest = closeStatus(theirBearer, theirs.botId(), UUID.randomUUID());

        assertThat(post.getStatus()).isEqualTo(404);
        assertThat(read.getStatus()).isEqualTo(404);
        assertThat(otherBot.getStatus()).isEqualTo(404);
        assertThat(otherRequest.getStatus()).isEqualTo(404);
        assertThat(post.getContentAsString()).doesNotContain(theirs.mint());
        assertThat(requests(theirs.botId())).isEqualTo(1);
        assertThat(eventually(() -> OutboxEvents.count(jdbc, "TENANT_MISMATCH", "bot:" + theirs.botId())))
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    void tryingAgainAfterAPartialFailureCreatesANewRequestWithWhatIsLeft() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        UUID first = UUID.fromString(
                body(requestClose(bearer, stopped.botId())).get("requestId").asText());
        // The REAL switched off in the worker: the item waits and ends after 10 minutes with REAL_DISABLED.
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        PositionExitGuard ready = (tenant, user, mint) -> PositionExitGuard.ExitRelease.READY;
        job(source, false, ready, "job-a").runOnce();
        clock.advance(Duration.ofMinutes(10));
        job(source, false, ready, "job-a").runOnce();
        assertThat(body(closeStatus(bearer, stopped.botId(), first))
                        .get("status")
                        .asText())
                .isEqualTo("PARTIALLY_FAILED");

        JsonNode again = body(requestClose(bearer, stopped.botId()));

        assertThat(again.get("requestId").asText()).isNotEqualTo(first.toString());
        assertThat(again.get("status").asText()).isEqualTo("OPEN");
        assertThat(again.get("positions").get(0).get("mint").asText()).isEqualTo(stopped.mint());
        assertThat(requests(stopped.botId())).isEqualTo(2);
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
