package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261229-cadastro-usuario U4, Step 13 (BR6.1, BR6.3; NFR4.5; SD-6): {@code GET /api/v1/bots/{botId}/positions}, the
 * open positions of a bot in its own mode only, through the whole filter chain.
 */
class BotPositionsIT extends AbstractRealCloseRoutesIT {

    /** The REAL bot is still active: the read does not ask for a stopped bot, unlike the close request. */
    @Test
    void aRealBotShowsTheQuantityTheCloseWouldSellAsExactText() throws Exception {
        Stopped bot = stoppedWith(1_234_500L);
        state(bot.botId(), "ACTIVE");

        MockHttpServletResponse response = positions(bearer(bot.setup()), bot.botId());

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        assertThat(body(response))
                .isEqualTo(json.readTree("{\"mode\":\"REAL\",\"items\":[{\"mint\":\"" + bot.mint()
                        + "\",\"symbol\":\"TST\",\"quantity\":\"1.2345\"}]}"));
    }

    /** The same person holds the same token in both modes: each bot shows only its own. */
    @Test
    void aPaperBotShowsOnlyItsPaperPositions() throws Exception {
        Stopped real = stoppedWith(UNITS);
        UUID paperBot = paperBotHolding(real, "250.5");
        String bearer = bearer(real.setup());

        JsonNode simulated = body(positions(bearer, paperBot));
        JsonNode own = body(positions(bearer, real.botId()));

        assertThat(simulated.get("mode").asText()).isEqualTo("PAPER");
        assertThat(simulated.get("items")).hasSize(1);
        assertThat(simulated.get("items").get(0).get("mint").asText()).isEqualTo(real.mint());
        assertThat(simulated.get("items").get(0).get("quantity").asText()).isEqualTo("250.5");
        assertThat(own.get("mode").asText()).isEqualTo("REAL");
        assertThat(own.get("items").get(0).get("quantity").asText()).isEqualTo("100");
    }

    @Test
    void aBotWithoutPositionsAnswersAnEmptyList() throws Exception {
        Stopped bot = stoppedWith(0);
        UUID paperBot = paperBotRow(bot.tenantId(), bot.userId(), "STOPPED");
        String bearer = bearer(bot.setup());

        for (UUID id : List.of(bot.botId(), paperBot)) {
            MockHttpServletResponse response = positions(bearer, id);
            assertThat(response.getStatus()).isEqualTo(200);
            assertThat(body(response).get("items")).isEmpty();
        }
    }

    @Test
    void aTokenWithoutASymbolStaysWithTheSymbolNull() throws Exception {
        Stopped bot = stoppedWith(UNITS);
        jdbc.sql("update token set symbol = '' where mint = :m")
                .param("m", bot.mint())
                .update();

        JsonNode item =
                body(positions(bearer(bot.setup()), bot.botId())).get("items").get(0);

        assertThat(item.has("symbol")).isTrue();
        assertThat(item.get("symbol").isNull()).isTrue();
        assertThat(item.get("mint").asText()).isEqualTo(bot.mint());
    }

    /** BR6.3: no answer, or decimals nobody knows, is never an empty list nor a zero. */
    @Test
    void aFailureIs503AndNeverAnEmptyList() throws Exception {
        Stopped bot = stoppedWith(UNITS);
        String unknownToken = SyntheticIds.mint();
        Stopped other = stoppedWith(0);
        other.seed().buy(other.botId(), unknownToken, 5_000L, 1_000_000L, 5_000);
        String bearer = bearer(bot.setup());

        List<MockHttpServletResponse> failures = List.of(
                withHoldingsUnavailable(() -> positions(bearer, bot.botId())),
                positions(bearer(other.setup()), other.botId()));

        for (MockHttpServletResponse failure : failures) {
            assertThat(failure.getStatus()).as(failure.getContentAsString()).isEqualTo(503);
            assertThat(body(failure).get("code").asText()).isEqualTo("POSITIONS_UNAVAILABLE");
            assertThat(body(failure).has("items")).isFalse();
        }
    }

    @Test
    void theBotOfAnotherAccountIs404() throws Exception {
        Stopped mine = stoppedWith(0);
        Stopped theirs = stoppedWith(UNITS);
        UUID theirPaper = paperBotHolding(theirs, "10");
        String bearer = bearer(mine.setup());

        for (UUID id : List.of(theirs.botId(), theirPaper, UUID.randomUUID())) {
            MockHttpServletResponse response = positions(bearer, id);
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(body(response).get("code").asText()).isEqualTo("NOT_FOUND");
            assertThat(response.getContentAsString()).doesNotContain(theirs.mint());
        }
    }

    @Test
    void aDeletedBotIs404() throws Exception {
        Stopped bot = stoppedWith(0);
        String bearer = bearer(bot.setup());
        assertThat(deleteBot(bearer, bot.botId()).getStatus()).isEqualTo(200);

        assertThat(positions(bearer, bot.botId()).getStatus()).isEqualTo(404);
    }

    /** A PAPER bot of the person that holds {@code quantity} of the same mint its REAL bot holds. */
    private UUID paperBotHolding(Stopped owner, String quantity) {
        UUID bot = paperBotRow(owner.tenantId(), owner.userId(), "STOPPED");
        jdbc.sql("""
                        insert into paper_account (bot_id, tenant_id, owner_user_id, mode, status, created_at)
                        values (:bot, :tenant, :user, 'PAPER', 'OPEN', now())""")
                .param("bot", bot)
                .param("tenant", owner.tenantId())
                .param("user", owner.userId())
                .update();
        jdbc.sql("""
                        insert into position (position_id, tenant_id, owner_user_id, bot_id, mode, chain, token_mint,
                          token_decimals, quantity, cost_basis, status, updated_at, version)
                        values (:position, :tenant, :user, :bot, 'PAPER', 'solana', :mint, 6, :quantity, 1, 'OPEN',
                          now(), 0)""")
                .param("position", UUID.randomUUID())
                .param("tenant", owner.tenantId())
                .param("user", owner.userId())
                .param("bot", bot)
                .param("mint", owner.mint())
                .param("quantity", new BigDecimal(quantity))
                .update();
        return bot;
    }

    private MockHttpServletResponse positions(String bearer, UUID botId) throws Exception {
        return mvc.perform(get("/api/v1/bots/" + botId + "/positions").header("Authorization", bearer))
                .andReturn()
                .getResponse();
    }
}
