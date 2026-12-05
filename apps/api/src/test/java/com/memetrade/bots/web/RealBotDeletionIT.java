package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 9, written BEFORE the code (rules.md BR4.1 to BR4.3; functional-spec.md F4;
 * reliability-design.md RD-4; team.md mandatory tests "bot REAL só é excluído parado e sem posição aberta" and "só o
 * rascunho que nunca operou é apagado de verdade"): {@code DELETE /api/v1/bots/{botId}} of a REAL bot.
 */
class RealBotDeletionIT extends AbstractRealCloseRoutesIT {

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "PAUSED", "CLOSING_PENDING"})
    void aRealBotThatIsNotStoppedIsRefusedWithTheReasonOfItsStateOfTheU2(String state) throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        state(stopped.botId(), state);

        JsonNode problem = refused(deleteBot(bearer, stopped.botId()));

        assertThat(problem.get("code").asText()).isEqualTo("BOT_DELETE_NOT_ALLOWED");
        assertThat(problem.get("reason").asText()).isEqualTo("STATE_" + state);
        assertThat(problem.get("state").asText()).isEqualTo(state);
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void aStoppedRealBotWithAnOpenPositionIsRefusedWithOpenPosition() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        JsonNode problem = refused(deleteBot(bearer, stopped.botId()));

        assertThat(problem.get("code").asText()).isEqualTo("BOT_DELETE_NOT_ALLOWED");
        assertThat(problem.get("reason").asText()).isEqualTo("OPEN_POSITION");
        assertThat(problem.get("openPositions").asInt()).isEqualTo(1);
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void aBotWhosePositionsAreBeingClosedIsRefusedWithClosePending() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        assertThat(requestClose(bearer, stopped.botId()).getStatus()).isEqualTo(202);

        JsonNode problem = refused(deleteBot(bearer, stopped.botId()));

        assertThat(problem.get("reason").asText()).isEqualTo("CLOSE_PENDING");
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void aBotWithAnOrderInProgressIsRefusedWithOrderInProgress() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        com.memetrade.realexecution.CloseRequestRows.order(
                jdbc,
                stopped.setup(),
                stopped.botId(),
                "BOT",
                null,
                com.memetrade.testsupport.SyntheticIds.mint(),
                "QUOTED");

        JsonNode problem = refused(deleteBot(bearer, stopped.botId()));

        assertThat(problem.get("reason").asText()).isEqualTo("ORDER_IN_PROGRESS");
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void anUnavailableReadOfThePositionsIs503WithoutTheMark() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse response = withHoldingsUnavailable(() -> deleteBot(bearer, stopped.botId()));

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(body(response).get("code").asText()).isEqualTo("POSITIONS_UNAVAILABLE");
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void aStoppedRealBotWithoutPositionIsMarkedAsDeleted() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());

        MockHttpServletResponse response = deleteBot(bearer, stopped.botId());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).get("outcome").asText()).isEqualTo("MARKED");
        assertThat(marks(stopped.botId())).isEqualTo(1);
    }

    @Test
    void aStoppedRealBotWhoseClosingCompletedIsMarked() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());
        UUID requestId = UUID.fromString(
                body(requestClose(bearer, stopped.botId())).get("requestId").asText());
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        job(source).runOnce();
        settle(orderOf(requestId, stopped.mint()), UNITS);
        job(source).runOnce();
        assertThat(body(closeStatus(bearer, stopped.botId(), requestId))
                        .get("status")
                        .asText())
                .isEqualTo("COMPLETED");

        MockHttpServletResponse response = deleteBot(bearer, stopped.botId());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(marks(stopped.botId())).isEqualTo(1);
    }

    @Test
    void aRealDraftWithoutLimitsAndWithoutOrdersIsReallyDeleted() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        UUID draft = realBotRow(stopped.tenantId(), stopped.userId());
        state(draft, "DRAFT");

        MockHttpServletResponse response = deleteBot(bearer, draft);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).get("outcome").asText()).isEqualTo("HARD_DELETED");
        assertThat(jdbc.sql("select count(*) from bot where bot_id = :b")
                        .param("b", draft)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void realDeleteNotAvailableIsNeverAnsweredAgain() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        for (String state : new String[] {"STOPPED", "VALIDATED", "ACTIVE"}) {
            state(stopped.botId(), state);
            MockHttpServletResponse response = deleteBot(bearer, stopped.botId());
            assertThat(response.getContentAsString())
                    .doesNotContain("REAL_DELETE_NOT_AVAILABLE")
                    .doesNotContain("REAL_NOT_AVAILABLE");
        }
    }

    private JsonNode refused(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(409);
        return body(response);
    }
}
