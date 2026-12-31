package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.web.RegistrationCheckIpLimiter;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.TestWallet;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U4, Step 8, written before the code (BR1.1, BR1.5, BR3.3; NFR2.2, NFR4.5, NFR6.2, NFR6.3,
 * NFR10.5; SD-3, C2): {@code POST /api/v1/registration} and {@code GET /api/v1/account-standing} through every filter
 * and the database.
 */
class RegistrationEntryRouteIT extends AbstractPostgresIT {

    private static final String ROUTE = "/api/v1/registration";
    private static final String BIG = "{\"fullName\":\"" + "a".repeat(5000) + "\"}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RegistrationCheckIpLimiter limiter;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private RegistrationStore registrations;

    @MockitoSpyBean
    private AccountStandings standings;

    @LocalServerPort
    private int port;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    private record Guest(UUID tenantId, UUID userId, String token) {}

    @BeforeEach
    void listen() {
        jdbc.sql("delete from user_registration").update();
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void stopListening() {
        root.detachAppender(logs);
        reset(registrations, standings);
    }

    @Test
    void aRightRegistrationIs204WithoutABodyAndOpensTheAccount() throws Exception {
        Guest guest = pending();
        UUID key = UUID.randomUUID();

        MockHttpServletResponse response = send(guest, body(TestRegistrations.brazil(6001), b -> {}), key);

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(204);
        assertThat(response.getContentAsString()).isEmpty();
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(standingOf(guest).get("state").asText()).isEqualTo("ACTIVE");
        // The same key and body: the same answer. The same key and another body: a conflict.
        assertThat(send(guest, body(TestRegistrations.brazil(6001), b -> {}), key)
                        .getStatus())
                .isEqualTo(204);
        problem(send(guest, body(TestRegistrations.brazil(6002), b -> {}), key), 409, "IDEMPOTENCY_CONFLICT");
        problem(send(guest, body(TestRegistrations.portugal(), b -> {})), 409, "REGISTRATION_ALREADY_COMPLETE");
    }

    @Test
    void theRefusalsAnswerWithoutSayingThatTheCpfHasAnAccount() throws Exception {
        Guest first = pending();
        Guest second = pending();
        assertThat(send(first, body(TestRegistrations.brazil(6003), b -> {})).getStatus())
                .isEqualTo(204);

        JsonNode fields = problem(send(second, "{}"), 422, "VALIDATION_FAILED");
        assertThat(fields.get("fields"))
                .extracting(field -> field.get("field").asText())
                .containsExactly("fullName", "email", "country", "birthDate");
        assertThat(standingOf(second).get("state").asText()).isEqualTo("REGISTRATION_PENDING");

        problem(
                send(second, body(TestRegistrations.portugal(), b -> b.put("birthDate", "2015-05-17"))),
                422,
                "UNDERAGE");
        assertThat(standingOf(second).get("state").asText()).isEqualTo("REGISTRATION_REFUSED");
        assertThat(standingOf(second).get("refusalReason").asText()).isEqualTo("UNDERAGE");

        JsonNode repeated =
                problem(send(second, body(TestRegistrations.brazil(6003), b -> {})), 409, "REGISTRATION_NOT_ACCEPTED");
        assertThat(repeated.toString()).doesNotContainIgnoringCase("cpf");
        JsonNode standing = standingOf(second);
        assertThat(standing.get("refusalReason").asText()).isEqualTo("NOT_ACCEPTED");
        assertThat(standing.fieldNames()).toIterable().containsExactlyInAnyOrder("state", "refusalReason");
    }

    /** The order of F1: each call also breaks the later checks. */
    @Test
    void theChecksAnswerInTheFixedOrder() throws Exception {
        Guest guest = pending();
        String right = body(TestRegistrations.portugal(), b -> {});

        problem(send(guest, BIG), 400, "VALIDATION_FAILED");
        problem(sendWithoutAKey(guest, "{\"x\":1}"), 400, "VALIDATION_FAILED");
        problem(send(guest, "{\"x\":1}"), 400, "VALIDATION_FAILED");
        problem(send(guest, "{}"), 422, "VALIDATION_FAILED");
        assertThat(send(guest, right).getStatus()).isEqualTo(204);
        problem(send(guest, "{}"), 409, "REGISTRATION_ALREADY_COMPLETE");
        for (int call = 0; call < 4; call++) {
            problem(send(guest, "{}"), 409, "REGISTRATION_ALREADY_COMPLETE");
        }
        MockHttpServletResponse limited = send(guest, BIG);
        assertThat(problem(limited, 429, "RATE_LIMITED").get("reason").asText()).isEqualTo("IP_LIMIT");
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 60);
    }

    /** Step 5, BR1.5, NFR6.2: one count per origin for the check of the invitation and for this route. */
    @Test
    void theLimitOfTheOriginIsSharedWithTheCheckOfTheInvitation() throws Exception {
        Guest guest = pending();
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        String check = "/api/v1/invites/" + invite.code() + "/registration-check";
        for (int call = 0; call < 5; call++) {
            assertThat(mvc.perform(post(check)
                                    .header("Idempotency-Key", UUID.randomUUID().toString())
                                    .contentType("application/json")
                                    .content("{}"))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .isEqualTo(422);
            assertThat(send(guest, "{}").getStatus()).isEqualTo(422);
        }

        problem(send(guest, "{}"), 429, "RATE_LIMITED");
        assertThat(mvc.perform(post(check).contentType("application/json").content("{}"))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(429);
        clock.advance(Duration.ofMinutes(1));
        assertThat(send(guest, "{}").getStatus()).isEqualTo(422);
    }

    /** BR1.5, NFR6.1: the sixth attempt of the account in the hour, from any origin. */
    @Test
    void theSixthAttemptOfTheAccountIs429AndTheStandingStays() throws Exception {
        Guest guest = pending();
        String young = body(TestRegistrations.portugal(), b -> b.put("birthDate", "2015-05-17"));
        for (int call = 0; call < 5; call++) {
            problem(send(guest, young), 422, "UNDERAGE");
        }

        MockHttpServletResponse limited = send(guest, body(TestRegistrations.portugal(), b -> {}));

        assertThat(problem(limited, 429, "RATE_LIMITED").get("reason").asText()).isEqualTo("ACCOUNT_LIMIT");
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 3600);
        assertThat(standingOf(guest).get("state").asText()).isEqualTo("REGISTRATION_REFUSED");
    }

    /** NFR6.3: over a real connection, with the declared size and in chunks. */
    @Test
    void aBodyAboveFourKibIsRefusedWithAndWithoutADeclaredSize() throws Exception {
        Guest guest = pending();

        assertThat(overTheWire(guest, HttpRequest.BodyPublishers.ofString(BIG)).statusCode())
                .isEqualTo(400);
        assertThat(overTheWire(guest, chunks(BIG)).statusCode()).isEqualTo(400);
        assertThat(overTheWire(guest, chunks(body(TestRegistrations.portugal(), b -> {})))
                        .statusCode())
                .isEqualTo(204);
    }

    /** NFR4.5: person and tenant come only from the token; there is no way to name another account. */
    @Test
    void anotherAccountCannotBeNamed() throws Exception {
        Guest guest = pending();
        Guest other = pending();
        String mine = body(TestRegistrations.portugal(), b -> {});

        for (String field : List.of("userId", "tenantId", "accountId")) {
            problem(
                    send(
                            guest,
                            body(
                                    TestRegistrations.portugal(),
                                    b -> b.put(field, other.userId().toString()))),
                    400,
                    "VALIDATION_FAILED");
        }
        MockHttpServletResponse response = mvc.perform(
                        post(ROUTE + "?userId=" + other.userId() + "&tenantId=" + other.tenantId())
                                .header("Authorization", "Bearer " + guest.token())
                                .header("Idempotency-Key", UUID.randomUUID().toString())
                                .contentType("application/json")
                                .content(mine))
                .andReturn()
                .getResponse();
        assertThat(response.getStatus()).isEqualTo(204);

        assertThat(standingOf(guest).get("state").asText()).isEqualTo("ACTIVE");
        assertThat(standingOf(other).get("state").asText()).isEqualTo("REGISTRATION_PENDING");
        assertThat(mvc.perform(get("/api/v1/account-standing?userId=" + guest.userId())
                                .header("Authorization", "Bearer " + other.token()))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .contains("REGISTRATION_PENDING");
    }

    @Test
    void withoutASessionItIs401AndAnotherSpellingIsNotFound() throws Exception {
        Guest guest = pending();
        String right = body(TestRegistrations.portugal(), b -> {});

        assertThat(mvc.perform(post(ROUTE)
                                .header("Idempotency-Key", UUID.randomUUID().toString())
                                .contentType("application/json")
                                .content(right))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(401);
        assertThat(mvc.perform(get("/api/v1/account-standing"))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(401);
        for (String path : List.of("/api/v1/%72egistration", "/api/v1//registration", "/api/v1/registration;x=1")) {
            assertThat(mvc.perform(post(URI.create(path))
                                    .header("Authorization", "Bearer " + guest.token())
                                    .contentType("application/json")
                                    .content(right))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .as(path)
                    .isEqualTo(404);
        }
        assertThat(limiter.trackedOrigins()).isZero();
    }

    @Test
    void aDatabaseThatFailsIs503AndNothingIsWritten() throws Exception {
        Guest guest = pending();
        String right = body(TestRegistrations.brazil(6004), b -> {});
        doThrow(new RegistrationStorageException("08006"))
                .when(target(registrations))
                .insert(any(), any(), any(), any(), any());
        problem(send(guest, right), 503, "SERVICE_UNAVAILABLE");
        doThrow(new DataAccessResourceFailureException("synthetic"))
                .when(target(registrations))
                .insert(any(), any(), any(), any(), any());
        problem(send(guest, right), 503, "SERVICE_UNAVAILABLE");
        reset(registrations);

        // NFR8.6: another transaction holds the account for longer than the wait allowed.
        try (HeldAccount held = HeldAccount.exclusively(transactionManager, jdbc, guest.userId())) {
            problem(send(guest, right), 503, "SERVICE_UNAVAILABLE");
        }
        assertThat(standingOf(guest).get("state").asText()).isEqualTo("REGISTRATION_PENDING");
        assertThat(send(guest, right).getStatus()).isEqualTo(204);

        doThrow(new AccountStandingUnavailable("synthetic"))
                .when(target(standings))
                .standing(any(), any());
        MockHttpServletResponse unread = mvc.perform(
                        get("/api/v1/account-standing").header("Authorization", "Bearer " + guest.token()))
                .andReturn()
                .getResponse();
        problem(unread, 503, "SERVICE_UNAVAILABLE");
    }

    /** NFR2.2, NFR10.5: after every result, nothing typed is in a log; one line per submission. */
    @Test
    void noLogHasAValueOfThePerson() throws Exception {
        Guest guest = pending();
        RegistrationInput probe = new RegistrationInput(
                "Sondagem Inventada", "sondagem8213@example.test", "BR", "1987-04-13", TestCpfs.number(6077));
        logs.list.clear();

        problem(send(guest, body(probe, b -> b.put("country", "ZZ"))), 422, "VALIDATION_FAILED");
        problem(send(guest, body(probe, b -> b.put("sondagem8213", "x"))), 400, "VALIDATION_FAILED");
        problem(send(guest, body(probe, b -> b.put("birthDate", "2015-04-13"))), 422, "UNDERAGE");
        assertThat(send(guest, body(probe, b -> {})).getStatus()).isEqualTo(204);
        problem(send(guest, body(probe, b -> {})), 409, "REGISTRATION_ALREADY_COMPLETE");

        List<ILoggingEvent> captured = List.copyOf(logs.list);
        for (ILoggingEvent event : captured) {
            assertThat(event.getFormattedMessage()
                            + event.getMDCPropertyMap()
                            + (event.getThrowableProxy() == null
                                    ? ""
                                    : ThrowableProxyUtil.asString(event.getThrowableProxy())))
                    .doesNotContain("Sondagem", "sondagem8213", "1987-04-13", TestCpfs.number(6077));
        }
        assertThat(captured.stream()
                        .filter(event -> event.getLoggerName().endsWith("RegistrationEntryFilter"))
                        .map(event -> event.getFormattedMessage().replaceAll(", durationMs=\\d+", "")))
                .containsExactly(
                        "Registration entry: route=/api/v1/registration, outcome=validation",
                        "Registration entry: route=/api/v1/registration, outcome=invalid_body",
                        "Registration entry: route=/api/v1/registration, outcome=underage",
                        "Registration entry: route=/api/v1/registration, outcome=accepted",
                        "Registration entry: route=/api/v1/registration, outcome=already_complete");
    }

    // ----- helpers -----

    private static <T> T target(T spy) {
        return AopTestUtils.getUltimateTargetObject(spy);
    }

    private Guest pending() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        String token = auth.accessToken(auth.login(wallet));
        TestStandings.makePending(jdbc, seeded.userId());
        return new Guest(seeded.tenantId(), seeded.userId(), token);
    }

    private JsonNode standingOf(Guest guest) throws Exception {
        MockHttpServletResponse response = mvc.perform(
                        get("/api/v1/account-standing").header("Authorization", "Bearer " + guest.token()))
                .andReturn()
                .getResponse();
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        return json.readTree(response.getContentAsString());
    }

    private String body(RegistrationInput input, Consumer<ObjectNode> change) throws Exception {
        ObjectNode body = TestRegistrations.json(json, input);
        change.accept(body);
        return json.writeValueAsString(body);
    }

    private MockHttpServletResponse send(Guest guest, String body) throws Exception {
        return send(guest, body, UUID.randomUUID());
    }

    private MockHttpServletResponse send(Guest guest, String body, UUID key) throws Exception {
        return perform(guest, body, request -> request.header("Idempotency-Key", key.toString()));
    }

    private MockHttpServletResponse sendWithoutAKey(Guest guest, String body) throws Exception {
        return perform(guest, body, request -> {});
    }

    private MockHttpServletResponse perform(Guest guest, String body, Consumer<MockHttpServletRequestBuilder> change)
            throws Exception {
        MockHttpServletRequestBuilder request = post(ROUTE)
                .header("Authorization", "Bearer " + guest.token())
                .contentType("application/json")
                .content(body);
        change.accept(request);
        return mvc.perform(request).andReturn().getResponse();
    }

    private JsonNode problem(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        return problem;
    }

    private static HttpRequest.BodyPublisher chunks(String body) {
        return HttpRequest.BodyPublishers.ofInputStream(
                () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }

    private HttpResponse<String> overTheWire(Guest guest, HttpRequest.BodyPublisher body) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + ROUTE))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + guest.token())
                            .header("Idempotency-Key", UUID.randomUUID().toString())
                            .POST(body)
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }
}
