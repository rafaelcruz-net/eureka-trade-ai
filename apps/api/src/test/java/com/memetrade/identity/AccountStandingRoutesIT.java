package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.tenancy.RouteRegistry;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.TestWallet;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U4, Step 7, written before the code (BR4.1 to BR4.5; NFR4.1, NFR4.2, NFR5.1, NFR5.2, NFR7.1;
 * AC3.2.2): the gate over every guest route of {@code tenancy/route-registry.yml}, pending and refused. A new route
 * that is in none of the lists below fails the first test: who adds it decides here whether it is open.
 */
@Import(CountingDataSourceConfig.class)
class AccountStandingRoutesIT extends AbstractPostgresIT {

    /** The wallet, the session and the legal texts. */
    static final Set<String> WALLET_AND_SESSION = Set.of(
            "GET /api/v1/real/bot-wallet",
            "GET /api/v1/real/bot-wallet/withdrawals",
            "POST /api/v1/real/bot-wallet/withdrawals",
            "GET /api/v1/real/bot-wallet/withdrawals/{withdrawalId}",
            "POST /api/v1/auth/logout",
            "POST /api/v1/auth/refresh",
            "GET /api/v1/legal/current",
            "GET /api/v1/legal/versions",
            "GET /api/v1/legal/versions/{version}");

    /** Open with the registration pending or refused. */
    static final Set<String> OPEN = Set.of(
            "GET /api/v1/account-standing",
            "POST /api/v1/registration",
            "POST /api/v1/terms/acceptances",
            "GET /api/v1/privacy/requests",
            "POST /api/v1/privacy/requests",
            "GET /api/v1/privacy/requests/{requestId}",
            "GET /api/v1/bots",
            "GET /api/v1/bots/{botId}",
            "GET /api/v1/bots/{botId}/positions",
            "GET /api/v1/bots/{botId}/trades",
            "GET /api/v1/real/positions",
            "GET /api/v1/real/orders",
            "GET /api/v1/real/orders/{realOrderId}",
            "GET /api/v1/real/conditional-orders",
            "POST /api/v1/bots/{botId}/commands/stop",
            "GET /api/v1/bots/{botId}/position-close-requests/preview",
            "POST /api/v1/bots/{botId}/position-close-requests",
            "GET /api/v1/bots/{botId}/position-close-requests/{requestId}",
            "GET /api/v1/real/orders/{realOrderId}/signing-session",
            "POST /api/v1/real/orders/{realOrderId}/signing-session",
            "POST /api/v1/real/orders/{realOrderId}/reject",
            "POST /api/v1/real/liquidations",
            "DELETE /api/v1/real/conditional-orders/{conditionalOrderId}");

    /** It reads the standing itself. */
    private static final String OWN_STANDING = "GET /api/v1/account-standing";

    /** U7 (SD-4): the gate asks whether the account is blocked, and the route looks again with the account held. */
    private static final String SEND_THE_REGISTRATION = "POST /api/v1/registration";

    /** Closed on purpose. This list exists only here: the gate closes everything it does not know. */
    static final Set<String> CLOSED = Set.of(
            "GET /api/v1/registration",
            "PUT /api/v1/registration",
            "POST /api/v1/feedback",
            "GET /api/v1/scanner/tokens",
            "GET /api/v1/scanner/trends",
            "GET /api/v1/tokens/{chain}/{mint}/assessment",
            "GET /api/v1/tokens/{chain}/{mint}/price-history",
            "GET /api/v1/account",
            "GET /api/v1/bots/{botId}/day-usage",
            "GET /api/v1/ledger",
            "GET /api/v1/pnl",
            "GET /api/v1/reconciliation",
            "POST /api/v1/reconciliation/run",
            "GET /api/v1/bots/{botId}/rejections",
            "GET /api/v1/strategy-templates",
            "POST /api/v1/bots",
            "PUT /api/v1/bots/{botId}/draft",
            "POST /api/v1/bots/{botId}/commands/start",
            "POST /api/v1/bots/{botId}/commands/pause",
            "POST /api/v1/bots/{botId}/commands/resume",
            "POST /api/v1/bots/{botId}/limits",
            "GET /api/v1/bots/{botId}/decisions",
            "PUT /api/v1/bots/{botId}/selection",
            "GET /api/v1/bots/{botId}/selection/last-cycle",
            "DELETE /api/v1/bots/{botId}",
            "POST /api/v1/bots/{botId}/deletion/undo",
            "GET /api/v1/discovery/default-filter",
            "GET /api/v1/stream/dashboard",
            "POST /api/v1/real/consents/challenge",
            "GET /api/v1/real/release",
            "POST /api/v1/real/bot-wallet",
            "PATCH /api/v1/real/bot-wallet/preferences",
            "POST /api/v1/real/bot-wallet/resume",
            "GET /api/v1/real/bot-wallet/deposits",
            "PUT /api/v1/real/mode",
            "GET /api/v1/real/pnl",
            "GET /api/v1/bots/real-eligibility",
            "GET /api/v1/real/account-limits",
            "GET /api/v1/pnl/by-mode",
            "GET /api/v1/bots/{botId}/pnl/lines",
            "GET /api/v1/pnl/compare",
            "GET /api/v1/pnl/paper/history",
            "GET /api/v1/pnl/paper/equity",
            "POST /api/v1/real/conditional-orders",
            "GET /api/v1/real/conditional-orders/quote",
            "POST /api/v1/real/conditional-orders/{conditionalOrderId}/signature",
            "GET /api/v1/real/exports/fiscal");

    private static final String COMMAND_ROUTE = "POST /api/v1/bots/{botId}/commands/{command}";
    private static final Pattern VARIABLE = Pattern.compile("\\{([^}]+)}");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoSpyBean
    private AccountStandings standings;

    private record Guest(UUID tenantId, UUID userId, String token) {}

    /** The three lists name exactly the guest routes that exist: a route without a decision, or a ghost, fails. */
    @Test
    void everyGuestRouteHasADecision() throws Exception {
        Set<String> decided = new TreeSet<>(WALLET_AND_SESSION);
        decided.addAll(OPEN);
        decided.addAll(CLOSED);

        assertThat(decided).hasSize(WALLET_AND_SESSION.size() + OPEN.size() + CLOSED.size());
        assertThat(decided).containsExactlyInAnyOrderElementsOf(guestRoutes());
    }

    @ParameterizedTest
    @ValueSource(strings = {"REGISTRATION_REQUIRED", "REGISTRATION_REFUSED"})
    void everyRouteAnswersAsItsListSaysAndReadsTheStandingAsManyTimesAsItNeeds(String refusal) throws Exception {
        Guest guest = guest();
        if (refusal.equals("REGISTRATION_REFUSED")) {
            TestStandings.makeRefused(jdbc, guest.tenantId(), guest.userId());
        } else {
            TestStandings.makePending(jdbc, guest.userId());
        }

        List<String> wrong = new ArrayList<>();
        for (String route : guestRoutes()) {
            CountingDataSourceConfig.LOG.clear();
            MockHttpServletResponse response = call(route, guest.token());
            String code = codeOf(response);
            long reads = CountingDataSourceConfig.LOG.count("from app_user u", "registration_refusal");
            boolean closed = CLOSED.contains(route);
            if (closed != refusal.equals(code)
                    || code.startsWith("REGISTRATION_") && !closed
                    || response.getStatus() >= 500
                    || reads != readsOf(route)) {
                wrong.add(route + " -> " + response.getStatus() + " " + code + " reads=" + reads);
            }
        }

        assertThat(wrong).isEmpty();
    }

    @Test
    void afterTheRegistrationTheSameTokenPasses() throws Exception {
        Guest guest = guest();
        TestStandings.makePending(jdbc, guest.userId());
        assertThat(codeOf(call("GET /api/v1/account", guest.token()))).isEqualTo("REGISTRATION_REQUIRED");

        TestStandings.makeActive(jdbc, guest.tenantId(), guest.userId());

        assertThat(call("GET /api/v1/account", guest.token()).getStatus()).isEqualTo(200);
    }

    /** BR4.1: without the current acceptance, the answer is the one of the terms, before any read of the standing. */
    @Test
    void anExpiredAcceptanceComesFirst() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUserWithoutAcceptance(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        String token = auth.accessToken(auth.login(wallet));
        TestStandings.makePending(jdbc, seeded.userId());

        assertThat(codeOf(call("GET /api/v1/bots", token))).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
        assertThat(codeOf(call("GET /api/v1/account", token))).isEqualTo("REGISTRATION_REQUIRED");
        assertThat(codeOf(call("GET /api/v1/real/bot-wallet", token))).isEqualTo("NOT_FOUND");
    }

    /** NFR4.2: a closed route is refused before the limit per person, the size of the body and the key. */
    @Test
    void aClosedRouteSpendsNoLimitNoBodyAndNoKey() throws Exception {
        Guest guest = guest();
        TestStandings.makePending(jdbc, guest.userId());

        for (int call = 0; call < 200; call++) {
            assertThat(codeOf(call("GET /api/v1/scanner/tokens", guest.token())))
                    .isEqualTo("REGISTRATION_REQUIRED");
        }
        MockHttpServletResponse hugeWithoutAKey = mvc.perform(request(HttpMethod.POST, "/api/v1/bots")
                        .header("Authorization", "Bearer " + guest.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("x".repeat(200_000)))
                .andReturn()
                .getResponse();
        assertThat(codeOf(hugeWithoutAKey)).isEqualTo("REGISTRATION_REQUIRED");

        UUID key = UUID.randomUUID();
        assertThat(codeOf(call("POST /api/v1/feedback", guest.token(), key))).isEqualTo("REGISTRATION_REQUIRED");
        assertThat(jdbc.sql("select count(*) from idempotency_record where idempotency_key = :key")
                        .param("key", key)
                        .query(Long.class)
                        .single())
                .isZero();
        TestStandings.makeActive(jdbc, guest.tenantId(), guest.userId());
        assertThat(call("GET /api/v1/scanner/tokens", guest.token()).getStatus())
                .isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1//pnl",
                "/api/v1/pnl/",
                "/api/v1/%70nl",
                "/api/v1/bots/../pnl",
                "/api/v1/pnl;a=/api/v1/bots",
                "/api/v1/real/bot-wallet/withdrawals/../deposits"
            })
    void anotherSpellingOfAClosedRouteNeverReachesIt(String path) throws Exception {
        Guest guest = guest();
        TestStandings.makePending(jdbc, guest.userId());

        MockHttpServletResponse response = mvc.perform(
                        request(HttpMethod.GET, URI.create(path)).header("Authorization", "Bearer " + guest.token()))
                .andReturn()
                .getResponse();

        assertThat(codeOf(response)).isEqualTo("REGISTRATION_REQUIRED");
    }

    /**
     * BR4.5, NFR5.1, NFR5.2: without an answer only what is closed stops, and the reason is not told. No way out waits
     * for the standing. The reading of the standing itself has nothing to answer.
     */
    @Test
    void whenTheStandingCannotBeReadEveryWayOutStillAnswers() throws Exception {
        Guest guest = guest();
        doThrow(new AccountStandingUnavailable("synthetic")).when(standings).standing(any(), any());

        List<String> wrong = new ArrayList<>();
        for (String route : guestRoutes()) {
            MockHttpServletResponse response = call(route, guest.token());
            boolean stopped = response.getStatus() == 503 && "SERVICE_UNAVAILABLE".equals(codeOf(response));
            if (stopped
                    != (CLOSED.contains(route) || route.equals(OWN_STANDING) || route.equals(SEND_THE_REGISTRATION))) {
                wrong.add(route + " -> " + response.getStatus() + " " + codeOf(response));
            }
        }

        assertThat(wrong).isEmpty();
    }

    // ----- helpers -----

    private static long readsOf(String route) {
        if (route.equals(SEND_THE_REGISTRATION)) {
            return 2;
        }
        return CLOSED.contains(route) || route.equals(OWN_STANDING) ? 1 : 0;
    }

    private Guest guest() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        return new Guest(seeded.tenantId(), seeded.userId(), auth.accessToken(auth.login(wallet)));
    }

    /**
     * The guest routes with a session, one line per command of a bot, and logout last, so the walk keeps its session.
     */
    static List<String> guestRoutes() throws Exception {
        return RouteRegistry.load().routes().stream()
                .filter(route -> !"ADMIN".equals(route.scope()))
                .map(RouteRegistry.Entry::key)
                .filter(key -> !TermsReacceptanceRoutesIT.WITHOUT_SESSION.contains(key))
                .flatMap(key -> key.equals(COMMAND_ROUTE)
                        ? List.of("start", "pause", "resume", "stop").stream()
                                .map(command -> key.replace("{command}", command))
                        : List.of(key).stream())
                .sorted(Comparator.comparing(key -> key.equals("POST /api/v1/auth/logout")))
                .toList();
    }

    private String codeOf(MockHttpServletResponse response) throws Exception {
        String type = response.getContentType();
        return type != null && type.contains("problem+json")
                ? json.readTree(response.getContentAsString()).path("code").asText()
                : "";
    }

    private MockHttpServletResponse call(String key, String token) throws Exception {
        return call(key, token, UUID.randomUUID());
    }

    private MockHttpServletResponse call(String key, String token, UUID idempotencyKey) throws Exception {
        String method = key.substring(0, key.indexOf(' '));
        return mvc.perform(request(HttpMethod.valueOf(method), concrete(key.substring(key.indexOf(' ') + 1)))
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", idempotencyKey.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn()
                .getResponse();
    }

    static String concrete(String template) {
        Matcher matcher = VARIABLE.matcher(template);
        StringBuilder path = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(
                    path,
                    switch (matcher.group(1)) {
                        case "chain" -> "solana";
                        case "mint" -> SyntheticIds.mint();
                        case "version" -> "v1";
                        default -> UUID.randomUUID().toString();
                    });
        }
        matcher.appendTail(path);
        return path.toString();
    }
}
