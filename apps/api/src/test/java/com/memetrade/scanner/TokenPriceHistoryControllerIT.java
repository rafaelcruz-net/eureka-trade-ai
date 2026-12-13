package com.memetrade.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.infra.PriceSamples;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestWallet;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 261211-canvas-charts U3, Step 8 (C4; BR4.1 to BR4.5; NFR4.1 to NFR4.4, NFR1.11, NFR8.6): the route of the price series
 * through the whole filter chain over real PostgreSQL: 401, 403 of the new terms, the administrator token refused like
 * on the list, 200 in the three windows with the C4 shape, every 400 without echoing the value, 404 TOKEN_NOT_FOUND for
 * a token without a record and 200 with gaps for a known token outside the list, 503 on the deadline, and the same
 * answer for two accounts (GLOBAL, no account field). The instants are in December 2026, far from the other tests.
 */
class TokenPriceHistoryControllerIT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2026-12-10T11:07:30Z");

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
        jdbc.sql("delete from hourly_token_price").update();
        clock.set(NOW);
        guest = signInGuest();
        source = PriceSamples.source(jdbc);
    }

    @AfterEach
    void cleanUp() {
        jdbc.sql("delete from hourly_token_price").update();
    }

    private String signInGuest() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        return "Bearer " + auth.accessToken(auth.login(wallet));
    }

    private static Instant at(String time) {
        return Instant.parse("2026-12-10T" + time + "Z");
    }

    private TokenId pricedToken() {
        TokenId token = PriceSamples.token(jdbc, NOW.minus(Duration.ofDays(2)));
        PriceSamples.price(jdbc, token, source, at("07:30:00"), "1.0000");
        PriceSamples.price(jdbc, token, source, at("10:52:00"), "1.0100");
        PriceSamples.hourly(jdbc, token, at("08:00:00"), "1.0000");
        PriceSamples.hourly(jdbc, token, at("09:00:00"), "1.0200");
        return token;
    }

    private static String path(String chain, String mint) {
        return "/api/v1/tokens/" + chain + "/" + mint + "/price-history";
    }

    private MockHttpServletResponse read(String bearer, MockHttpServletRequestBuilder request) throws Exception {
        if (bearer != null) {
            request = request.header("Authorization", bearer);
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private MockHttpServletResponse series(String bearer, TokenId token, String window) throws Exception {
        return read(bearer, get(path(token.chain(), token.mint())).param("window", window));
    }

    private JsonNode body(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString());
    }

    private double count(String result, String window) {
        return meters.counter("charts.price.reads", "result", result, "window", window)
                .count();
    }

    @Test
    void withoutASessionIs401AndWithNewTermsPendingIs403() throws Exception {
        TokenId token = pricedToken();
        assertThat(series(null, token, "1h").getStatus()).isEqualTo(401);

        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUserWithoutAcceptance(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        MockHttpServletResponse locked = series("Bearer " + auth.accessToken(auth.login(wallet)), token, "1h");

        assertThat(locked.getStatus()).isEqualTo(403);
        assertThat(body(locked).get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
    }

    @Test
    void anAdministratorTokenIsRefusedLikeOnTheList() throws Exception {
        TokenId token = pricedToken();
        AdminSessions.AdminSession admin = adminSessions.openAdminSession();

        MockHttpServletResponse refused = series(admin.bearer(), token, "1h");
        MockHttpServletResponse list = read(admin.bearer(), get("/api/v1/scanner/tokens"));

        assertThat(refused.getStatus()).isEqualTo(list.getStatus()).isEqualTo(403);
        assertThat(refused.getContentAsString()).contains("FORBIDDEN_ROLE").doesNotContain("points");
    }

    @Test
    void aGuestGetsTheThreeWindowsWithTheShapeOfC4() throws Exception {
        TokenId token = pricedToken();
        double ok = count("ok", "1h");

        JsonNode hour = body(series(guest, token, "1h"));
        JsonNode fourHours = body(series(guest, token, "4h"));
        MockHttpServletResponse dayResponse = series(guest, token, "1D");
        JsonNode day = body(dayResponse);

        assertThat(dayResponse.getStatus()).as(dayResponse.getContentAsString()).isEqualTo(200);
        assertThat(hour.get("window").asText()).isEqualTo("1h");
        assertThat(hour.get("bucket").asText()).isEqualTo("PT5M");
        assertThat(hour.get("points")).hasSize(12);
        assertThat(hour.get("points").get(0).get("at").asText()).isEqualTo("2026-12-10T10:05:00Z");
        assertThat(hour.get("points").get(9).get("value").get("status").asText())
                .isEqualTo("KNOWN");
        assertThat(hour.get("points").get(9).get("value").get("price").asText()).isEqualTo("1.0100");
        assertThat(hour.get("points").get(0).get("value").get("reason").asText())
                .isEqualTo("NO_SAMPLE");
        assertThat(hour.get("direction").asText()).isEqualTo("INSUFFICIENT");
        assertThat(hour.get("firstPointAt").asText()).isEqualTo("2026-12-10T10:50:00Z");

        assertThat(fourHours.get("points")).hasSize(48);
        assertThat(fourHours.get("direction").asText()).isEqualTo("UP");
        assertThat(fourHours.get("firstPointAt").asText()).isEqualTo("2026-12-10T07:30:00Z");

        assertThat(day.get("window").asText()).isEqualTo("1D");
        assertThat(day.get("bucket").asText()).isEqualTo("PT1H");
        assertThat(day.get("points")).hasSize(24);
        assertThat(day.get("points").get(23).get("at").asText()).isEqualTo("2026-12-10T09:00:00Z");
        assertThat(day.get("points").get(23).get("value").get("price").asText()).isEqualTo("1.0200");
        assertThat(day.get("points").get(0).get("value").get("reason").asText()).isEqualTo("BEFORE_HISTORY");
        assertThat(day.get("direction").asText()).isEqualTo("UP");
        assertThat(count("ok", "1h")).isEqualTo(ok + 1);
    }

    @Test
    void everyMalformedRequestIs400WithoutEchoingTheValue() throws Exception {
        TokenId token = pricedToken();
        String marker = "Zz9MarkerZz9MarkerZz9MarkerZz9Mark";
        double noneBefore = count("invalid", "none");
        double windowBefore = count("invalid", "1h");
        List<MockHttpServletResponse> windows = new ArrayList<>();
        windows.add(read(guest, get(path(token.chain(), token.mint()))));
        windows.add(series(guest, token, "5m"));
        windows.add(series(guest, token, "1d"));
        windows.add(series(guest, token, marker));
        windows.add(read(guest, get(path(token.chain(), token.mint())).param("window", "1h", "4h")));
        List<MockHttpServletResponse> tokens = new ArrayList<>();
        tokens.add(series(guest, new TokenId("ethereum", token.mint()), "1h"));
        tokens.add(series(guest, new TokenId("solana", "1".repeat(31)), "1h"));
        tokens.add(series(guest, new TokenId("solana", "1".repeat(45)), "1h"));
        tokens.add(series(guest, new TokenId("solana", marker + "0OIl"), "1h"));

        List<MockHttpServletResponse> all = new ArrayList<>(windows);
        all.addAll(tokens);
        for (MockHttpServletResponse response : all) {
            assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(400);
            JsonNode problem = body(response);
            assertThat(problem.get("code").asText()).isEqualTo("VALIDATION_FAILED");
            String withoutCorrelation = response.getContentAsString()
                    .replace(problem.path("correlationId").asText(), "");
            assertThat(withoutCorrelation)
                    .doesNotContain(marker)
                    .doesNotContain("5m")
                    .doesNotContain("ethereum")
                    .doesNotContain("1111111111111111111111111111111");
        }
        assertThat(body(windows.get(1)).toString()).contains("window");
        assertThat(body(tokens.get(0)).toString()).contains("chain");
        assertThat(body(tokens.get(1)).toString()).contains("mint");
        assertThat(count("invalid", "none")).isEqualTo(noneBefore + windows.size());
        assertThat(count("invalid", "1h")).isEqualTo(windowBefore + tokens.size());
    }

    @Test
    void aTokenWithoutARecordIs404TokenNotFoundAndAKnownTokenOutsideTheListIs200WithGaps() throws Exception {
        TokenId unknown = new TokenId("solana", SyntheticIds.mint());
        TokenId quiet = PriceSamples.token(jdbc, NOW.minus(Duration.ofDays(2)));
        double notFound = count("not_found", "1D");

        MockHttpServletResponse missing = series(guest, unknown, "1D");
        MockHttpServletResponse known = series(guest, quiet, "1D");

        assertThat(missing.getStatus()).isEqualTo(404);
        assertThat(body(missing).get("code").asText()).isEqualTo("TOKEN_NOT_FOUND");
        assertThat(body(missing).get("type").asText()).endsWith("/token-not-found");
        assertThat(missing.getContentAsString()).doesNotContain(unknown.mint());
        assertThat(count("not_found", "1D")).isEqualTo(notFound + 1);
        assertThat(known.getStatus()).isEqualTo(200);
        assertThat(body(known).get("points")).hasSize(24);
        assertThat(body(known).has("firstPointAt")).as("absent, never null").isFalse();
        assertThat(body(known).get("direction").asText()).isEqualTo("INSUFFICIENT");
    }

    @Test
    void theDeadlineOfTheQueryIs503WithoutTheTokenAndTheNextReadWorks() throws Exception {
        TokenId token = pricedToken();
        double errors = count("error", "4h");
        List<MockHttpServletResponse> during = new ArrayList<>();

        PriceSamples.whileSamplesLocked(
                jdbcUrl(), SUPERUSER.user(), SUPERUSER.password(), () -> during.add(series(guest, token, "4h")));

        assertThat(during.getFirst().getStatus()).isEqualTo(503);
        assertThat(body(during.getFirst()).get("code").asText()).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(during.getFirst().getContentAsString())
                .doesNotContain(token.mint())
                .doesNotContain("points");
        assertThat(count("error", "4h")).isEqualTo(errors + 1);
        assertThat(series(guest, token, "4h").getStatus()).isEqualTo(200);
    }

    @Test
    void twoAccountsGetTheSameAnswerWithoutAnyAccountField() throws Exception {
        TokenId token = pricedToken();
        String other = signInGuest();

        for (String window : List.of("1h", "4h", "1D")) {
            MockHttpServletResponse mine = series(guest, token, window);
            // A tenant sent by the client is ignored, never used.
            MockHttpServletResponse theirs = read(
                    other,
                    get(path(token.chain(), token.mint()))
                            .param("window", window)
                            .param("tenantId", UUID.randomUUID().toString()));

            assertThat(mine.getStatus()).isEqualTo(200);
            assertThat(body(mine)).as(window).isEqualTo(body(theirs));
            assertThat(mine.getContentAsString())
                    .doesNotContain("tenant")
                    .doesNotContain("userId")
                    .doesNotContain("account");
        }
    }
}
