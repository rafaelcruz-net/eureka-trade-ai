package com.memetrade.realexecution.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.bots.web.AbstractRealCloseRoutesIT;
import com.memetrade.ledger.api.RealLedger;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestWallet;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

/**
 * 261229-cadastro-usuario U4, Step 13 (BR6.2, BR6.3; NFR4.5, NFR7.5; SD-6): {@code GET /api/v1/real/positions}, what is
 * left in the bot wallet of the person, added by token, and the time of the two reads of positions.
 */
class RealPositionsIT extends AbstractRealCloseRoutesIT {

    private static final int BOTS = 10;
    private static final int TOKENS_PER_BOT = 5;
    private static final int ENTRIES = 10_000;
    private static final int READERS = 20;
    private static final Duration TARGET = Duration.ofSeconds(1);

    @MockitoSpyBean
    private RealLedger ledger;

    @AfterEach
    void readable() {
        reset(ledger);
    }

    /** Two bots with the same token and a sale of no bot: one line, the sum, and nothing PAPER. */
    @Test
    void theQuantitiesOfTheWalletAreAddedByToken() throws Exception {
        Stopped first = stoppedWith(1_500_000L);
        UUID second = realBotRow(first.tenantId(), first.userId());
        first.seed().buy(second, first.mint(), 2_250_000L, 1_000_000L, 5_000);
        first.seed().liquidation(first.mint(), 250_000L, 500_000L, 5_000);
        String sold = token("0.0001", 6, 5);
        first.seed().buy(second, sold, 1_000L, 1_000_000L, 5_000);
        first.seed().sell(second, sold, 1_000L, 900_000L, 5_000);

        MockHttpServletResponse response = positions(bearer(first.setup()));

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        assertThat(body(response))
                .isEqualTo(json.readTree(
                        "{\"items\":[{\"mint\":\"" + first.mint() + "\",\"symbol\":\"TST\",\"quantity\":\"3.5\"}]}"));
    }

    @Test
    void withoutABotWalletTheListIsEmpty() throws Exception {
        TestWallet main = TestWallet.generate();
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, main.address());

        MockHttpServletResponse response =
                positions(bearer(new Setup(person.tenantId(), person.userId(), null, null, null, main, null)));

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        assertThat(body(response)).isEqualTo(json.readTree("{\"items\":[]}"));
    }

    @Test
    void thePositionsOfAnotherAccountNeverAppear() throws Exception {
        Stopped mine = stoppedWith(0);
        Stopped theirs = stoppedWith(UNITS);

        MockHttpServletResponse response = positions(bearer(mine.setup()));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).get("items")).isEmpty();
        assertThat(response.getContentAsString()).doesNotContain(theirs.mint());
    }

    @Test
    void aFailureIs503AndNeverAnEmptyList() throws Exception {
        Stopped unknownDecimals = stoppedWith(0);
        unknownDecimals.seed().buy(unknownDecimals.botId(), SyntheticIds.mint(), 5_000L, 1_000_000L, 5_000);
        Stopped broken = stoppedWith(UNITS);
        String bearer = bearer(broken.setup());

        assertUnavailable(positions(bearer(unknownDecimals.setup())));
        RealLedger target = AopTestUtils.getUltimateTargetObject(ledger);
        doThrow(new DataAccessResourceFailureException("synthetic"))
                .when(target)
                .tokenBalances(any(), any());
        assertUnavailable(positions(bearer));
    }

    /**
     * NFR7.5: the 95th percentile of 20 reads at the same time, of an account with 10 bots, 50 tokens and 10,000
     * entries, stays within 1 s. After a warm-up; the best of three rounds, as in the other latency tests.
     */
    @Test
    void twentyReadsAtTheSameTimeStayWithinOneSecond() throws Exception {
        Stopped first = stoppedWith(0);
        List<UUID> bots = new ArrayList<>(List.of(first.botId()));
        while (bots.size() < BOTS) {
            bots.add(realBotRow(first.tenantId(), first.userId()));
        }
        List<String> mints = new ArrayList<>();
        while (mints.size() < BOTS * TOKENS_PER_BOT) {
            mints.add(token("0.0001", 6, 5));
        }
        // Each operation writes two entries: the swap and its fee. Every token was bought and sold out many times, as a
        // bot does, and is held again now, with the marks of zero that the confirmations of the ledger record.
        int operations = ENTRIES / 2 / mints.size();
        for (int turn = 0; turn < operations; turn++) {
            for (int i = 0; i < mints.size(); i++) {
                UUID bot = bots.get(i / TOKENS_PER_BOT);
                if (turn % 2 == 0 || turn == operations - 1) {
                    first.seed().buy(bot, mints.get(i), 1_000_000L, 1_000L, 5L);
                } else {
                    first.seed().sell(bot, mints.get(i), 1_000_000L, 1_000L, 5L);
                }
            }
        }
        // The seed writes one entry a minute from two hours ago on, so its last ones are days ahead of the clock. No
        // entry
        // is created in the future: the clock goes past them, or every mark would open its window before its own zero.
        clock.set(jdbc.sql("select max(created_at) from real_ledger_entry where bot_wallet_id = :wallet")
                .param("wallet", first.setup().botWalletId())
                .query(java.sql.Timestamp.class)
                .single()
                .toInstant()
                .plusSeconds(60));
        transactions.executeWithoutResult(status ->
                super.ledger.markEpochs(first.tenantId(), first.setup().botWalletId()));
        jdbc.sql("analyze").update();
        String bearer = bearer(first.setup());

        for (List<String> paths : List.of(
                List.of("/api/v1/real/positions"),
                bots.stream().map(bot -> "/api/v1/bots/" + bot + "/positions").toList())) {
            for (int warmUp = 0; warmUp < 3; warmUp++) {
                read(bearer, paths.getFirst());
                round(bearer, paths);
            }
            Duration best = round(bearer, paths);
            for (int again = 0; again < 2; again++) {
                Duration next = round(bearer, paths);
                best = next.compareTo(best) < 0 ? next : best;
            }
            LoggerFactory.getLogger(RealPositionsIT.class)
                    .info("U4 positions: path={}, p95Ms={}", paths.getFirst(), best.toMillis());
            assertThat(best).isLessThanOrEqualTo(TARGET);
        }
    }

    /** 20 reads together, over {@code paths} in turn; every one answers its positions. The p95 of their times. */
    private Duration round(String bearer, List<String> paths) {
        List<Callable<Duration>> readers = new ArrayList<>();
        int expected = paths.size() == 1 ? BOTS * TOKENS_PER_BOT : TOKENS_PER_BOT;
        for (int i = 0; i < READERS; i++) {
            String path = paths.get(i % paths.size());
            readers.add(() -> {
                long started = System.nanoTime();
                MockHttpServletResponse response = read(bearer, path);
                Duration took = Duration.ofNanos(System.nanoTime() - started);
                assertThat(response.getStatus())
                        .as(response.getContentAsString())
                        .isEqualTo(200);
                assertThat(body(response).get("items")).hasSize(expected);
                return took;
            });
        }
        @SuppressWarnings("unchecked")
        List<Concurrently.Outcome<Duration>> outcomes = Concurrently.run(readers.toArray(new Callable[0]));
        assertThat(outcomes).allSatisfy(outcome -> assertThat(outcome.failure()).isNull());
        List<Duration> times =
                outcomes.stream().map(Concurrently.Outcome::value).sorted().toList();
        return times.get((int) Math.ceil(READERS * 0.95) - 1);
    }

    private void assertUnavailable(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(503);
        JsonNode problem = body(response);
        assertThat(problem.get("code").asText()).isEqualTo("POSITIONS_UNAVAILABLE");
        assertThat(problem.has("items")).isFalse();
    }

    private MockHttpServletResponse positions(String bearer) throws Exception {
        return read(bearer, "/api/v1/real/positions");
    }

    private MockHttpServletResponse read(String bearer, String path) throws Exception {
        return mvc.perform(get(path).header("Authorization", bearer))
                .andReturn()
                .getResponse();
    }
}
