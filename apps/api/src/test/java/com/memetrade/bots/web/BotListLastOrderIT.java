package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.bots.infra.LastOrderMetrics;
import com.memetrade.pnl.PnlViewsRows;
import com.memetrade.testsupport.AbstractPaperRealIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.SyntheticIds;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261216-web-canvas-fidelity U2, Step 9 (test after the layer; C1; BR2.1 to BR2.4; NFR8.4, NFR8.7, NFR8.10, NFR8.12):
 * {@code listBots} with {@code lastOrder}, on the real PostgreSQL through the real filters. Each bot in its own mode
 * (PAPER: the last execution; REAL: the last confirmed order), NONE when it never operated, every bot of a mode UNKNOWN
 * when the read of that mode fails while the list answers 200, the bots and the orders of another person never seen,
 * and at most one extra statement per mode whatever the size of the page (1 and 100 bots).
 */
@Import(CountingDataSourceConfig.class)
class BotListLastOrderIT extends AbstractPaperRealIT {

    private static final Instant T0 = Instant.parse("2026-10-27T09:00:00Z");

    @Test
    void eachBotHasTheLastOrderOfItsOwnModeOrNone() throws Exception {
        Person person = signIn(false, false);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID paperFilled = rows.paperBot(person.tenantId(), person.userId(), "P1", PnlViewsRows.STRATEGY);
        UUID paperNever = rows.paperBot(person.tenantId(), person.userId(), "P2", PnlViewsRows.STRATEGY);
        UUID realConfirmed = rows.realBot(person.tenantId(), person.userId(), "R1", PnlViewsRows.STRATEGY);
        UUID realPending = rows.realBot(person.tenantId(), person.userId(), "R2", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), paperFilled, T0, "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), paperFilled, T0.plusSeconds(120), "1.000000", "0.010000");
        realOrder(person, realConfirmed, "CONFIRMED", T0.plusSeconds(300));
        realOrder(person, realPending, "SENT", T0.plusSeconds(400));

        Map<UUID, JsonNode> last = lastOrders(ok(person, "/api/v1/bots"));

        assertThat(last.get(paperFilled).get("kind").asText()).isEqualTo("AT");
        assertThat(last.get(paperFilled).get("at").asText())
                .isEqualTo(T0.plusSeconds(120).toString());
        assertThat(last.get(paperNever).toString()).isEqualTo("{\"kind\":\"NONE\"}");
        assertThat(last.get(realConfirmed).get("at").asText())
                .isEqualTo(T0.plusSeconds(300).toString());
        assertThat(last.get(realPending).toString())
                .as("a pending REAL order never counts")
                .isEqualTo("{\"kind\":\"NONE\"}");
    }

    @Test
    void aReadOfOneModeThatFailsMakesItsBotsUnknownAndTheListStillAnswers() throws Exception {
        Person person = signIn(false, false);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID paper = rows.paperBot(person.tenantId(), person.userId(), "P1", PnlViewsRows.STRATEGY);
        UUID real = rows.realBot(person.tenantId(), person.userId(), "R1", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), paper, T0, "1.000000", "0.010000");
        realOrder(person, real, "CONFIRMED", T0);
        double before = meters.counter(LastOrderMetrics.UNKNOWN_COUNTER, "mode", "PAPER")
                .count();

        MockHttpServletResponse response;
        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table fill in access exclusive mode");
            }
            response = read(person, get("/api/v1/bots"));
            blocker.rollback();
        }

        assertThat(response.getStatus()).isEqualTo(200);
        Map<UUID, JsonNode> last = lastOrders(body(response));
        assertThat(last.get(paper).toString()).isEqualTo("{\"kind\":\"UNKNOWN\"}");
        assertThat(last.get(real).get("kind").asText())
                .as("the other mode still answers")
                .isEqualTo("AT");
        assertThat(body(response).get("totalCount").asLong()).isEqualTo(2);
        assertThat(meters.counter(LastOrderMetrics.UNKNOWN_COUNTER, "mode", "PAPER")
                        .count())
                .isEqualTo(before + 1);
    }

    @Test
    void theBotsAndTheOrdersOfAnotherPersonAreNeverSeen() throws Exception {
        Person person = signIn(false, false);
        Person other = signIn(false, false);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID own = rows.paperBot(person.tenantId(), person.userId(), "P1", PnlViewsRows.STRATEGY);
        UUID theirs = rows.paperBot(other.tenantId(), other.userId(), "P2", PnlViewsRows.STRATEGY);
        UUID theirReal = rows.realBot(other.tenantId(), other.userId(), "R2", PnlViewsRows.STRATEGY);
        rows.paperFill(other.tenantId(), other.userId(), theirs, T0, "1.000000", "0.010000");
        realOrder(other, theirReal, "CONFIRMED", T0);

        JsonNode page = ok(person, "/api/v1/bots");

        assertThat(lastOrders(page)).containsOnlyKeys(own);
        assertThat(page.toString()).doesNotContain(theirs.toString(), theirReal.toString(), T0.toString());
    }

    /** NFR8.4: one batch read per mode, never one per bot: the same statements with 1 and with 100 bots. */
    @Test
    void theLastOrderAddsAtMostOneStatementPerModeWithOneAndWithAHundredBots() throws Exception {
        Person small = signIn(false, false);
        Person large = signIn(false, false);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        rows.paperBot(small.tenantId(), small.userId(), "P", PnlViewsRows.STRATEGY);
        rows.realBot(small.tenantId(), small.userId(), "R", PnlViewsRows.STRATEGY);
        for (int index = 0; index < 50; index++) {
            UUID paper = rows.paperBot(large.tenantId(), large.userId(), "P" + index, PnlViewsRows.STRATEGY);
            UUID real = rows.realBot(large.tenantId(), large.userId(), "R" + index, PnlViewsRows.STRATEGY);
            rows.paperFill(large.tenantId(), large.userId(), paper, T0.plusSeconds(index), "1.000000", "0.010000");
            realOrder(large, real, "CONFIRMED", T0.plusSeconds(index));
        }

        CountingDataSourceConfig.LOG.clear();
        JsonNode one = ok(small, "/api/v1/bots?limit=100");
        long statementsWithTwo = CountingDataSourceConfig.LOG.statements().size();
        long fillReadsWithTwo = CountingDataSourceConfig.LOG.count("from fill");
        long orderReadsWithTwo = CountingDataSourceConfig.LOG.count("from real_order");

        CountingDataSourceConfig.LOG.clear();
        JsonNode hundred = ok(large, "/api/v1/bots?limit=100");
        long statementsWithHundred = CountingDataSourceConfig.LOG.statements().size();

        assertThat(one.get("items")).hasSize(2);
        assertThat(hundred.get("items")).hasSize(100);
        assertThat(fillReadsWithTwo).isEqualTo(1);
        assertThat(orderReadsWithTwo).isEqualTo(1);
        assertThat(CountingDataSourceConfig.LOG.count("from fill")).isEqualTo(1);
        assertThat(CountingDataSourceConfig.LOG.count("from real_order")).isEqualTo(1);
        assertThat(statementsWithHundred)
                .as("no statement per bot: the page of 100 runs what the page of 2 runs")
                .isEqualTo(statementsWithTwo);
        lastOrders(hundred).values().forEach(last -> assertThat(last.get("kind").asText())
                .isEqualTo("AT"));
    }

    @Test
    void aPageOfOneModeReadsOnlyThatMode() throws Exception {
        Person person = signIn(false, false);
        new PnlViewsRows(jdbc).paperBot(person.tenantId(), person.userId(), "P", PnlViewsRows.STRATEGY);

        CountingDataSourceConfig.LOG.clear();
        ok(person, "/api/v1/bots?market=PAPER");

        assertThat(CountingDataSourceConfig.LOG.count("from fill")).isEqualTo(1);
        assertThat(CountingDataSourceConfig.LOG.count("from real_order")).isZero();
    }

    private JsonNode ok(Person person, String route) throws Exception {
        MockHttpServletResponse response = read(person, get(route));
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return body(response);
    }

    private static Map<UUID, JsonNode> lastOrders(JsonNode page) {
        Map<UUID, JsonNode> last = new HashMap<>();
        page.get("items")
                .forEach(bot -> last.put(UUID.fromString(bot.get("botId").asText()), bot.get("lastOrder")));
        return last;
    }

    private void realOrder(Person person, UUID bot, String state, Instant at) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        insert into real_order (real_order_id, tenant_id, user_id, bot_id, origin, idempotency_key,
                          side, mint, input_lamports, operation_mode, signing_mode, max_slippage_bps, reason, state,
                          tx_signature, created_at, updated_at)
                        values (:id, :t, :u, :b, 'BOT', :key, 'BUY', :mint, 1000, 'AUTO_FULL', 'AUTO_FULL', 100,
                          'teste', :state, :sig, :at, :at)""")
                .param("id", id)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("b", bot)
                .param("key", "u2-list:" + id)
                .param("mint", SyntheticIds.mint())
                .param("state", state)
                .param("sig", SyntheticIds.signature())
                .param("at", Timestamp.from(at))
                .update();
    }
}
