package com.memetrade.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.infra.PriceSamples;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestWallet;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 261211-canvas-charts U2, Step 8 (C3; BR3.1 to BR3.3; NFR4.1, NFR4.2, NFR4.4, NFR1.12, NFR8.1, NFR8.3): the route of
 * the trend through the whole filter chain over real PostgreSQL: 401, 403 of the new terms, the administrator token
 * refused like on the list, 200 with {@code asOf}, every 400 without echoing the value, the unknown and the repeated
 * tokens, the 503 of the deadline, and the same answer for two accounts (GLOBAL, no account field).
 */
class ScannerTrendsControllerIT extends AbstractPostgresIT {

    private static final String ROUTE = "/api/v1/scanner/trends";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions adminSessions;

    @Autowired
    private MeterRegistry meters;

    private String guest;
    private String source;

    @BeforeEach
    void signIn() throws Exception {
        guest = signInGuest();
        source = PriceSamples.source(jdbc);
    }

    private String signInGuest() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        return "Bearer " + auth.accessToken(auth.login(wallet));
    }

    private Instant now() {
        return clock.instant();
    }

    private TokenId tokenWithTwoHours(String first, String last) {
        TokenId token = PriceSamples.token(jdbc, now().minus(Duration.ofDays(2)));
        Instant currentHour = now().truncatedTo(ChronoUnit.HOURS);
        PriceSamples.price(
                jdbc, token, source, currentHour.minus(Duration.ofHours(3)).plusSeconds(60), first);
        PriceSamples.price(jdbc, token, source, now().minusSeconds(30), last);
        return token;
    }

    private static String item(TokenId token) {
        return token.chain() + ":" + token.mint();
    }

    private MockHttpServletResponse read(String bearer, MockHttpServletRequestBuilder request) throws Exception {
        if (bearer != null) {
            request = request.header("Authorization", bearer);
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private MockHttpServletResponse trends(String bearer, String tokens) throws Exception {
        return read(bearer, get(ROUTE).param("tokens", tokens));
    }

    private JsonNode body(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString());
    }

    private double count(String result) {
        return meters.counter("scanner.trend.reads", "result", result).count();
    }

    @Test
    void withoutASessionIs401AndWithNewTermsPendingIs403() throws Exception {
        TokenId token = tokenWithTwoHours("1.00", "1.10");
        assertThat(trends(null, item(token)).getStatus()).isEqualTo(401);

        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUserWithoutAcceptance(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        MockHttpServletResponse locked = trends("Bearer " + auth.accessToken(auth.login(wallet)), item(token));

        assertThat(locked.getStatus()).isEqualTo(403);
        assertThat(body(locked).get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
        // The list behaves the same way: the two routes of the group scanner have no intended difference.
        MockHttpServletResponse list =
                read("Bearer " + auth.accessToken(auth.login(wallet)), get("/api/v1/scanner/tokens"));
        assertThat(list.getStatus()).isEqualTo(403);
    }

    @Test
    void anAdministratorTokenIsRefusedLikeOnTheList() throws Exception {
        TokenId token = tokenWithTwoHours("1.00", "1.10");
        AdminSessions.AdminSession admin = adminSessions.openAdminSession();

        MockHttpServletResponse trend = mvc.perform(get(ROUTE)
                        .param("tokens", item(token))
                        .header("Authorization", admin.bearer())
                        .header(CorrelationId.HEADER, UUID.randomUUID().toString()))
                .andReturn()
                .getResponse();
        MockHttpServletResponse list = mvc.perform(
                        get("/api/v1/scanner/tokens").header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();

        assertThat(trend.getStatus()).isEqualTo(list.getStatus()).isEqualTo(403);
        assertThat(trend.getContentAsString()).contains("FORBIDDEN_ROLE").doesNotContain("items");
    }

    @Test
    void aGuestGetsOneTrendPerDistinctTokenInTheOrderOfTheFirstOccurrenceWithAsOf() throws Exception {
        TokenId rising = tokenWithTwoHours("1.00", "1.10");
        TokenId falling = tokenWithTwoHours("1.00", "0.90");
        TokenId unknown = new TokenId("solana", SyntheticIds.mint());
        double ok = count("ok");

        MockHttpServletResponse response = trends(
                guest, String.join(",", item(falling), item(rising), item(falling), item(unknown), item(rising)));

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        JsonNode answer = body(response);
        assertThat(Instant.parse(answer.get("asOf").asText())).isEqualTo(now());
        assertThat(answer.get("items")).hasSize(3);
        assertThat(answer.get("items").get(0).get("mint").asText()).isEqualTo(falling.mint());
        assertThat(answer.get("items").get(0).get("direction").asText()).isEqualTo("DOWN");
        assertThat(answer.get("items").get(1).get("mint").asText()).isEqualTo(rising.mint());
        assertThat(answer.get("items").get(1).get("direction").asText()).isEqualTo("UP");
        assertThat(answer.get("items").get(1).get("points")).hasSize(2);
        assertThat(answer.get("items").get(1).get("points").get(1).get("price").asText())
                .isEqualTo("1.10");
        assertThat(answer.get("items").get(1).get("chain").asText()).isEqualTo("solana");
        assertThat(answer.get("items").get(2).get("points")).isEmpty();
        assertThat(answer.get("items").get(2).get("direction").asText()).isEqualTo("INSUFFICIENT");
        assertThat(count("ok")).isEqualTo(ok + 1);
        assertThat(meters.counter("scanner.trend.directions", "direction", "INSUFFICIENT")
                        .count())
                .isGreaterThanOrEqualTo(1.0);
    }

    @Test
    void everyMalformedListIs400WithoutEchoingTheValue() throws Exception {
        String good = "solana:" + SyntheticIds.mint();
        List<String> hundredAndOne = new ArrayList<>();
        for (int index = 0; index < 101; index++) {
            hundredAndOne.add("solana:" + SyntheticIds.mint());
        }
        String marker = "Zz9MarkerZz9MarkerZz9MarkerZz9Mark";
        List<String> invalid = List.of(
                "",
                String.join(",", hundredAndOne),
                "solana:" + marker + "0OIl",
                "solana:" + "1".repeat(31),
                "solana:" + "1".repeat(45),
                "ethereum:" + marker,
                marker,
                good + ",",
                good + ":extra",
                good + "," + "x".repeat(8_000));
        double before = count("invalid");
        for (String tokens : invalid) {
            MockHttpServletResponse response = trends(guest, tokens);
            assertThat(response.getStatus())
                    .as(tokens.length() > 80 ? tokens.substring(0, 80) : tokens)
                    .isEqualTo(400);
            JsonNode problem = body(response);
            assertThat(problem.get("code").asText()).isEqualTo("VALIDATION_FAILED");
            String withoutCorrelation = response.getContentAsString()
                    .replace(problem.path("correlationId").asText(), "");
            assertThat(withoutCorrelation).doesNotContain(marker).doesNotContain("1111111111111111111111111111111");
        }
        assertThat(read(guest, get(ROUTE)).getStatus()).isEqualTo(400);
        assertThat(read(guest, get(ROUTE).param("tokens", good, good)).getStatus())
                .isEqualTo(400);
        assertThat(count("invalid")).isEqualTo(before + invalid.size() + 2);
    }

    @Test
    void aHundredDistinctTokensAreAcceptedEvenWithRepetitions() throws Exception {
        List<String> items = new ArrayList<>();
        for (int index = 0; index < 100; index++) {
            items.add("solana:" + SyntheticIds.mint());
        }
        items.add(items.getFirst());

        MockHttpServletResponse response = trends(guest, String.join(",", items));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).get("items")).hasSize(100);
    }

    @Test
    void twoAccountsGetTheSameAnswerWithoutAnyAccountField() throws Exception {
        TokenId token = tokenWithTwoHours("2.00", "2.01");
        String other = signInGuest();

        MockHttpServletResponse mine = trends(guest, item(token));
        // A tenant sent by the client is ignored, never used.
        MockHttpServletResponse theirs = read(
                other,
                get(ROUTE)
                        .param("tokens", item(token))
                        .param("tenantId", UUID.randomUUID().toString()));

        assertThat(mine.getStatus()).isEqualTo(200);
        assertThat(theirs.getStatus()).isEqualTo(200);
        assertThat(body(mine)).isEqualTo(body(theirs));
        assertThat(mine.getContentAsString())
                .doesNotContain("tenant")
                .doesNotContain("userId")
                .doesNotContain("account");
        assertThat(body(mine).get("items").get(0).get("direction").asText()).isEqualTo("FLAT");
    }

    @Test
    void theDeadlineOfTheQueryIs503WithoutTheTokensAndTheNextReadWorks() throws Exception {
        TokenId token = tokenWithTwoHours("1.00", "1.10");
        double errors = count("error");
        List<MockHttpServletResponse> during = new ArrayList<>();

        PriceSamples.whileSamplesLocked(
                jdbcUrl(), SUPERUSER.user(), SUPERUSER.password(), () -> during.add(trends(guest, item(token))));

        assertThat(during.getFirst().getStatus()).isEqualTo(503);
        assertThat(body(during.getFirst()).get("code").asText()).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(during.getFirst().getContentAsString()).doesNotContain(token.mint());
        assertThat(count("error")).isEqualTo(errors + 1);
        assertThat(trends(guest, item(token)).getStatus()).isEqualTo(200);
    }
}
