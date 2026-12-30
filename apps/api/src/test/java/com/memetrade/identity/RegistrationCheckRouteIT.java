package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.web.RegistrationCheckIpLimiter;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import io.micrometer.core.instrument.MeterRegistry;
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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 261229-cadastro-usuario U1, Step 14 (SD-1, F2, BR4.1, BR4.3; NFR1.6, NFR5.2, NFR6.1): the check of a registration
 * before the signature, through every filter and the database.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=true")
class RegistrationCheckRouteIT extends AbstractU3IT {

    private static final String APP = "http://localhost:3000";
    private static final String BIG = "{\"fullName\":\"" + "a".repeat(5000) + "\"}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private RegistrationCheckIpLimiter limiter;

    @LocalServerPort
    private int port;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void listen() {
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void stopListening() {
        root.detachAppender(logs);
    }

    @Test
    void aRightRegistrationIsAcceptedAndNothingIsWritten() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        String before = everything();

        MockHttpServletResponse response = check(invite.code(), TestRegistrations.brazil(1));

        assertThat(response.getStatus()).isEqualTo(204);
        assertThat(response.getContentAsString()).isEmpty();
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(check(invite.code(), TestRegistrations.portugal()).getStatus())
                .isEqualTo(204);
        assertThat(everything())
                .as("no registration, account, invitation, key or event")
                .isEqualTo(before);
    }

    /** NFR1.6: the answer never says that a CPF has an account. */
    @Test
    void aCpfWithAnAccountGetsTheSameAnswerOfAFreeOne() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        jdbc.sql("delete from user_registration").update();
        AuthFlow flow = new AuthFlow(mvc, json);
        TestInvites.Created used = TestInvites.pending(jdbc).insert();
        TestWallet wallet = TestWallet.generate();
        String message = flow.challenge(wallet).get("message").asText();
        assertThat(flow.verifyWithRegistration(
                                wallet,
                                message,
                                wallet.sign(message),
                                used.code(),
                                "v1",
                                TestRegistrations.json(json, TestRegistrations.brazil(41)))
                        .getStatus())
                .isEqualTo(200);

        MockHttpServletResponse free = check(invite.code(), TestRegistrations.brazil(42));
        MockHttpServletResponse repeated = check(invite.code(), TestRegistrations.brazil(41));

        assertThat(repeated.getStatus()).isEqualTo(free.getStatus()).isEqualTo(204);
        assertThat(repeated.getHeaderNames()).isEqualTo(free.getHeaderNames());
        assertThat(repeated.getContentAsString()).isEqualTo(free.getContentAsString());
    }

    /** Each call also breaks every later check, so the answer proves which one came first. */
    @Test
    void theChecksAnswerInTheFixedOrder() throws Exception {
        String unknown = TestInvites.newCode();
        TestInvites.Created noEmail = TestInvites.pending(jdbc).email(null).insert();
        TestInvites.Created open = TestInvites.pending(jdbc).insert();
        String wrongAge = body(TestRegistrations.portugal(), r -> r.put("birthDate", "2020-01-01")
                .put("email", "outra@example.test"));

        MockHttpServletResponse otherOrigin =
                send(route(unknown), BIG, r -> r.header("Origin", "https://evil.example"));
        assertThat(otherOrigin.getStatus()).isEqualTo(403);
        assertThat(limiter.trackedOrigins()).as("another origin is not counted").isZero();

        problem(send(route(unknown), BIG, r -> {}), 400, "VALIDATION_FAILED", "body");
        problem(send(route(unknown), "{\"mode\":\"REAL\"}", r -> {}), 403, "REAL_MODE_UNAVAILABLE", null);
        problem(send(route(unknown), "{\"x\":1}", r -> {}), 400, "VALIDATION_FAILED", "Idempotency-Key");
        problem(send(route(unknown), "{\"x\":1}", this::key), 400, "VALIDATION_FAILED", "body");
        problem(send(route(unknown), "{}", this::key), 404, "INVITE_NOT_FOUND", null);
        assertThat(problem(send(route(noEmail.code()), "{}", this::key), 422, "INVITE_INVALID", null)
                        .get("reason")
                        .asText())
                .isEqualTo("EMAIL_MISSING");
        JsonNode fields = problem(send(route(open.code()), "{}", this::key), 422, "VALIDATION_FAILED", null);
        assertThat(fields.get("fields"))
                .extracting(field -> field.get("field").asText())
                .containsExactly("fullName", "email", "country", "birthDate");
        problem(send(route(open.code()), wrongAge, this::key), 422, "UNDERAGE", null);
        problem(
                send(
                        route(open.code()),
                        body(TestRegistrations.portugal(), r -> r.put("email", "outra@example.test")),
                        this::key),
                422,
                "INVITE_EMAIL_MISMATCH",
                null);

        // The nine above were counted; the tenth passes and the limit comes before the size of the body.
        assertThat(check(open.code(), TestRegistrations.portugal()).getStatus()).isEqualTo(204);
        MockHttpServletResponse limited = send(route(open.code()), BIG, r -> {});
        problem(limited, 429, "RATE_LIMITED", null);
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 60);
        clock.advance(Duration.ofSeconds(60));
        assertThat(check(open.code(), TestRegistrations.portugal()).getStatus()).isEqualTo(204);
    }

    @Test
    void anInvitationThatNoLongerServesSaysWhyBeforeTheFields() throws Exception {
        TestInvites.Created revoked =
                TestInvites.pending(jdbc).email(null).revokedAt(clock.instant()).insert();
        TestInvites.Created expired = TestInvites.pending(jdbc).insert();
        TestInvites.Created closed = TestInvites.pending(jdbc).insert();
        TestAccounts.setTenantStatus(jdbc, closed.tenantId(), "SUSPENDED");
        try {
            assertThat(reason(revoked.code())).isEqualTo("REVOKED");
            assertThat(reason(closed.code())).isEqualTo("TENANT_INACTIVE");
        } finally {
            TestAccounts.setTenantStatus(jdbc, closed.tenantId(), "ACTIVE");
        }
        clock.set(expired.expiresAt().plusSeconds(1));
        assertThat(reason(expired.code())).isEqualTo("EXPIRED");
    }

    @Test
    void anythingButAnObjectWithTheFieldsAsTextIsRefused() throws Exception {
        String code = TestInvites.pending(jdbc).insert().code();
        String value = "Zoroastro8213";
        for (String body : List.of(
                "null",
                "[]",
                "\"" + value + "\"",
                "{\"fullName\":",
                "{\"fullName\":123}",
                "{\"cpf\":12345678909}",
                "{\"email\":{\"a\":\"" + value + "\"}}",
                "{\"" + value + "\":\"x\"}")) {
            JsonNode problem = problem(send(route(code), body, this::key), 400, "VALIDATION_FAILED", "body");
            assertThat(problem.toString()).as(body).doesNotContain(value);
            clock.advance(Duration.ofSeconds(30));
        }
        MockHttpServletResponse text = send(route(code), "{}", r -> {
            key(r);
            r.contentType("text/plain");
        });
        problem(text, 400, "VALIDATION_FAILED", "body");
        MockHttpServletResponse form = send(route(code), "", r -> {
            key(r);
            r.contentType("multipart/form-data");
        });
        problem(form, 400, "VALIDATION_FAILED", "body");
    }

    /** SD-1: the check of the key reads the path as received, so no other spelling may reach the controller. */
    @Test
    void otherSpellingsOfThePathAreNotFound() throws Exception {
        String code = TestInvites.pending(jdbc).insert().code();
        String right = body(TestRegistrations.portugal(), r -> {});
        for (String path : List.of(
                "/api/v1/invites/" + code + "/registration%2Dcheck",
                "/api/v1/invites/" + code + ";x=1/registration-check",
                "/api/v1//invites/" + code + "/registration-check",
                "/api/v1/x/../invites/" + code + "/registration-check",
                "/api/v1/invites/./" + code + "/registration-check")) {
            assertThat(send(path, right, r -> {}).getStatus()).as(path).isEqualTo(404);
        }
        assertThat(limiter.trackedOrigins()).isZero();
        assertThat(send("/api/v1/invites/" + code + "/registration-check/x", right, this::key)
                        .getStatus())
                .isEqualTo(401);
        assertThat(mvc.perform(get(route(code))).andReturn().getResponse().getStatus())
                .as("only the POST is public")
                .isEqualTo(401);
    }

    @Test
    void aTokenSentWithTheCheckIsIgnored() throws Exception {
        String code = TestInvites.pending(jdbc).insert().code();

        assertThat(send(route(code), body(TestRegistrations.portugal(), r -> {}), r -> {
                            key(r);
                            r.header("Authorization", "Bearer not-a-token");
                        })
                        .getStatus())
                .isEqualTo(204);
    }

    /** Over a real connection: with the declared size and in chunks, without it. */
    @Test
    void aBigBodyIsRefusedWithAndWithoutADeclaredSize() throws Exception {
        String code = TestInvites.pending(jdbc).insert().code();
        String right = body(TestRegistrations.portugal(), r -> {});

        assertThat(overTheWire(code, HttpRequest.BodyPublishers.ofString(BIG)).statusCode())
                .isEqualTo(400);
        assertThat(overTheWire(code, chunks(BIG)).statusCode()).isEqualTo(400);
        assertThat(overTheWire(code, chunks(right)).statusCode()).isEqualTo(204);
    }

    /** NFR4: after every result, no value of the person and no code of the invitation is in a log, metric or event. */
    @Test
    void noLogMetricOrEventHasAValueOrTheCode() throws Exception {
        String code = TestInvites.pending(jdbc).insert().code();
        long events = outbox();
        RegistrationInput probe = new RegistrationInput(
                "Sondagem Inventada", "sondagem8213@example.test", "BR", "1987-04-13", TestCpfs.number(77));
        double mismatches = refused("email_mismatch");

        problem(check(code, probe), 422, "INVITE_EMAIL_MISMATCH", null);
        problem(
                send(route(code), body(probe, r -> r.put("country", "ZZ")), this::key),
                422,
                "VALIDATION_FAILED",
                "country");
        problem(
                send(route(code), body(probe, r -> r.put("birthDate", "2015-04-13")), this::key),
                422,
                "UNDERAGE",
                null);
        problem(
                send(route(code), body(probe, r -> r.put("sondagem8213", "x")), this::key),
                400,
                "VALIDATION_FAILED",
                "body");

        List<ILoggingEvent> captured = List.copyOf(logs.list);
        for (ILoggingEvent event : captured) {
            assertThat(event.getFormattedMessage()
                            + event.getMDCPropertyMap()
                            + (event.getThrowableProxy() == null
                                    ? ""
                                    : ThrowableProxyUtil.asString(event.getThrowableProxy())))
                    .doesNotContain(code, "Sondagem", "sondagem8213", "1987-04-13", TestCpfs.number(77));
        }
        assertThat(captured.stream()
                        .filter(event -> event.getLoggerName().endsWith("RegistrationCheckGateFilter"))
                        .map(event -> event.getFormattedMessage().replaceAll(", durationMs=\\d+", "")))
                .containsExactly(
                        "Registration check: route=/api/v1/invites/{code}/registration-check, outcome=email_mismatch",
                        "Registration check: route=/api/v1/invites/{code}/registration-check, outcome=validation",
                        "Registration check: route=/api/v1/invites/{code}/registration-check, outcome=underage",
                        "Registration check: route=/api/v1/invites/{code}/registration-check, outcome=invalid_body");
        registry.getMeters()
                .forEach(meter -> assertThat(meter.getId().toString()).doesNotContain(code, "sondagem8213"));
        assertThat(refused("email_mismatch") - mismatches).isEqualTo(1);
        assertThat(outbox()).as("a refusal of the check is not audited").isEqualTo(events);
    }

    private String reason(String code) throws Exception {
        return problem(send(route(code), "{}", this::key), 422, "INVITE_INVALID", null)
                .get("reason")
                .asText();
    }

    private MockHttpServletResponse check(String code, RegistrationInput input) throws Exception {
        return send(route(code), body(input, r -> {}), this::key);
    }

    private String body(RegistrationInput input, Consumer<com.fasterxml.jackson.databind.node.ObjectNode> change)
            throws Exception {
        com.fasterxml.jackson.databind.node.ObjectNode body = TestRegistrations.json(json, input);
        change.accept(body);
        return json.writeValueAsString(body);
    }

    private static String route(String code) {
        return "/api/v1/invites/" + code + "/registration-check";
    }

    private void key(MockHttpServletRequestBuilder request) {
        request.header("Idempotency-Key", UUID.randomUUID().toString());
    }

    private MockHttpServletResponse send(String path, String body, Consumer<MockHttpServletRequestBuilder> change)
            throws Exception {
        MockHttpServletRequestBuilder request =
                post(URI.create(path)).contentType("application/json").content(body);
        change.accept(request);
        return mvc.perform(request).andReturn().getResponse();
    }

    private JsonNode problem(MockHttpServletResponse response, int status, String code, String field) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        if (field != null) {
            assertThat(problem.get("fields"))
                    .extracting(refused -> refused.get("field").asText())
                    .containsExactly(field);
        }
        return problem;
    }

    private static HttpRequest.BodyPublisher chunks(String body) {
        return HttpRequest.BodyPublishers.ofInputStream(
                () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }

    private HttpResponse<String> overTheWire(String code, HttpRequest.BodyPublisher body) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + route(code)))
                            .header("Content-Type", "application/json")
                            .header("Origin", APP)
                            .header("Idempotency-Key", UUID.randomUUID().toString())
                            .POST(body)
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    private double refused(String reason) {
        return registry.get("memetrade.registrations.refused")
                .tag("reason", reason)
                .counter()
                .count();
    }

    private long outbox() {
        return jdbc.sql("select count(*) from audit_outbox").query(Long.class).single();
    }

    private String everything() {
        StringBuilder counts = new StringBuilder();
        for (String table : List.of(
                "user_registration", "app_user", "wallet", "terms_acceptance", "idempotency_record", "audit_outbox")) {
            counts.append(table)
                    .append('=')
                    .append(jdbc.sql("select count(*) from " + table)
                            .query(Long.class)
                            .single())
                    .append(' ');
        }
        return counts
                + jdbc.sql(
                                "select string_agg(invite_id::text || status || coalesce(email, '-'), ',' order by invite_id)"
                                        + " from invite")
                        .query(String.class)
                        .single();
    }
}
