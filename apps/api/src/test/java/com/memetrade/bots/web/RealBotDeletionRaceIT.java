package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.memetrade.botwallet.api.RealChain;
import com.memetrade.testsupport.Concurrently;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 9, written BEFORE the code (reliability-design.md RD-4; NFR4.16): the deletion
 * of a REAL bot and the close request against the commands and the sales that may change the bot at the same moment,
 * two threads behind one barrier (two connections). Every race ends with one single winner, and a bot is never marked
 * as deleted while it holds a position or has an order in progress.
 */
class RealBotDeletionRaceIT extends AbstractRealCloseRoutesIT {

    @Test
    void deletionAgainstRequestNeverMarksABotWithAPosition() throws Exception {
        Stopped stopped = stoppedWith(UNITS);
        String bearer = bearer(stopped.setup());

        List<Concurrently.Outcome<MockHttpServletResponse>> outcomes =
                Concurrently.run(() -> deleteBot(bearer, stopped.botId()), () -> requestClose(bearer, stopped.botId()));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(marks(stopped.botId())).isZero();
        assertThat(requests(stopped.botId())).isLessThanOrEqualTo(1);
    }

    @Test
    void deletionAgainstActivationHasOneSingleWinner() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        state(stopped.botId(), "VALIDATED");

        List<Concurrently.Outcome<MockHttpServletResponse>> outcomes = Concurrently.run(
                () -> deleteBot(bearer, stopped.botId()),
                () -> call(
                        bearer,
                        UUID.randomUUID().toString(),
                        post("/api/v1/bots/" + stopped.botId() + "/commands/start")));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        String state = jdbc.sql("select state from bot where bot_id = :b")
                .param("b", stopped.botId())
                .query(String.class)
                .single();
        assertThat(marks(stopped.botId()) == 1 && "ACTIVE".equals(state))
                .as("a bot is never both deleted and active")
                .isFalse();
    }

    @Test
    void deletionAgainstABuyOfTheBotInProgressIsRefused() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        UUID order = sentBuy(stopped);

        MockHttpServletResponse response = deleteBot(bearer, stopped.botId());

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(body(response).get("reason").asText()).isEqualTo("ORDER_IN_PROGRESS");
        assertThat(state(order)).isEqualTo("SENT");
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void deletionAgainstABuyThatConfirmsMeanwhileNeverMarksTheBot() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        UUID order = sentBuy(stopped);

        List<Concurrently.Outcome<Object>> outcomes =
                Concurrently.run(() -> deleteBot(bearer, stopped.botId()), () -> confirm(order));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(state(order)).isEqualTo("CONFIRMED");
        MockHttpServletResponse deletion =
                (MockHttpServletResponse) outcomes.getFirst().value();
        assertThat(deletion.getStatus()).isEqualTo(409);
        assertThat(body(deletion).get("reason").asText()).isIn("ORDER_IN_PROGRESS", "OPEN_POSITION");
        assertThat(marks(stopped.botId())).isZero();
    }

    @Test
    void theRequestAgainstABuyThatConfirmsMeanwhileNeverPlansWithoutTheBuy() throws Exception {
        Stopped stopped = stoppedWith(0);
        String bearer = bearer(stopped.setup());
        UUID order = sentBuy(stopped);

        List<Concurrently.Outcome<Object>> outcomes =
                Concurrently.run(() -> requestClose(bearer, stopped.botId()), () -> confirm(order));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        MockHttpServletResponse request =
                (MockHttpServletResponse) outcomes.getFirst().value();
        if (request.getStatus() == 202) {
            assertThat(body(request).get("positions").get(0).get("mint").asText())
                    .isEqualTo(stopped.mint());
        } else {
            assertThat(request.getStatus()).isEqualTo(409);
            assertThat(body(request).get("code").asText()).isIn("ORDER_IN_PROGRESS", "NO_OPEN_POSITIONS");
        }
    }

    /** A buy of the bot taken to SENT while it was ACTIVE, then the bot stopped (as BotCommandService.stop leaves it). */
    private UUID sentBuy(Stopped stopped) {
        state(stopped.botId(), "ACTIVE");
        UUID request = pendingBuy(stopped.setup(), 10_000_000L);
        consumer.runOnce();
        UUID order = orderOf(request);
        driver.runOnce();
        stop(stopped.botId());
        return order;
    }

    private Object confirm(UUID order) {
        String signature = txSignature(order);
        chain.effect(signature, new RealChain.SwapEffect(-10_005_000L, UNITS, 5_000L, true, OptionalLong.of(900_100L)));
        chain.finalize(signature);
        confirmation.runOnce();
        return order;
    }
}
