package com.memetrade.sitevisits;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.sitevisits.web.VisitIpLimiter;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.waitlist.web.WaitlistIpLimiter;
import com.zaxxer.hikari.HikariDataSource;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261221-site-comercial U6, Step 5 (F1; BR1.1, BR1.3 to BR1.5, BR2.1 to BR2.4, BR2.6): the public count of visits,
 * through every filter and the database. The switch of the request for an invite is off here, as by default (BR2.4); it
 * is on in {@link SiteVisitsPrivacyIT}.
 */
class SiteVisitsRouteIT extends AbstractPostgresIT {

    private static final LocalDate TODAY = LocalDate.ofInstant(MutableClock.DEFAULT_START, ZoneOffset.UTC);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private VisitIpLimiter limiter;

    @Autowired
    private WaitlistIpLimiter inviteLimiter;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private DataSource dataSource;

    @LocalServerPort
    private int port;

    @BeforeEach
    void emptyTable() {
        SiteVisitTables.clear();
    }

    @AfterEach
    void leaveNothing() {
        SiteVisitTables.clear();
    }

    /** BR1.4: the key is not kept, so the same one counts again; BR1.3: a robot gets the same answer and counts not. */
    @Test
    void everyVisitCountsAlsoWithTheSameKeyAndARobotGetsTheSameAnswerWithoutCounting() throws Exception {
        double counted = counted("counted");
        double robots = counted("robot");
        String key = UUID.randomUUID().toString();

        MockHttpServletResponse visit = new VisitCalls().key(key).send(mvc);
        assertThat(new VisitCalls().key(key).send(mvc).getStatus()).isEqualTo(204);
        assertThat(new VisitCalls().browser(null).send(mvc).getStatus()).isEqualTo(204);
        MockHttpServletResponse robot =
                new VisitCalls().browser(VisitCalls.ROBOT).send(mvc);

        assertThat(SiteVisitTables.total(jdbc, TODAY)).isEqualTo(3);
        assertThat(counted("counted") - counted).isEqualTo(3);
        assertThat(counted("robot") - robots).isEqualTo(1);
        for (MockHttpServletResponse answer : List.of(visit, robot)) {
            assertThat(answer.getStatus()).isEqualTo(204);
            assertThat(answer.getContentAsByteArray()).isEmpty();
            assertThat(answer.getHeader("Set-Cookie")).isNull();
            assertThat(answer.getHeader("Access-Control-Allow-Origin")).isEqualTo(VisitCalls.SITE);
            assertThat(answer.getHeader("Access-Control-Allow-Credentials")).isNull();
        }
        assertThat(robot.getHeaderNames()).isEqualTo(visit.getHeaderNames());
    }

    /** BR2.3: each call also breaks every later check, so the answer proves which one came first. */
    @Test
    void theChecksAnswerInTheFixedOrderAndNoRefusalCounts() throws Exception {
        MockHttpServletResponse otherOrigin = new VisitCalls()
                .origin("https://evil.example")
                .body("x")
                .key(null)
                .send(mvc);
        assertThat(otherOrigin.getStatus()).isEqualTo(403);
        assertThat(otherOrigin.getHeader("Access-Control-Allow-Origin")).isNull();
        assertThat(limiter.trackedOrigins()).as("another origin is not counted").isZero();

        String real = VisitCalls.ROUTE + "?mode=REAL";
        problem(new VisitCalls().path(real).body("{\"mode\":\"REAL\"}").key(null), 400, "VALIDATION_FAILED", "body");
        problem(new VisitCalls().path(real).key(null), 403, "REAL_MODE_UNAVAILABLE", null);
        problem(new VisitCalls().browser(VisitCalls.ROBOT).key(null), 400, "VALIDATION_FAILED", "Idempotency-Key");
        problem(new VisitCalls().key("no"), 400, "VALIDATION_FAILED", "Idempotency-Key");

        assertThat(SiteVisitTables.total(jdbc, TODAY)).isZero();
    }

    @Test
    void theSixtyFirstCallOfAMinuteWaitsAndTheLimitOfTheInviteStaysUntouched() throws Exception {
        for (int call = 1; call <= 60; call++) {
            assertThat(new VisitCalls().send(mvc).getStatus())
                    .as("call %d", call)
                    .isEqualTo(204);
        }

        MockHttpServletResponse limited = new VisitCalls().body("x").send(mvc);

        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 60);
        assertThat(limited.getHeader("Access-Control-Allow-Origin")).isEqualTo(VisitCalls.SITE);
        assertThat(limited.getHeader("Access-Control-Expose-Headers")).contains("Retry-After", "X-Correlation-Id");
        assertThat(json.readTree(limited.getContentAsString()).get("code").asText())
                .isEqualTo("RATE_LIMITED");
        assertThat(new VisitCalls().from("198.51.100.4").send(mvc).getStatus()).isEqualTo(204);
        assertThat(inviteLimiter.trackedOrigins()).isZero();
        assertThat(SiteVisitTables.total(jdbc, TODAY)).isEqualTo(61);
    }

    /** SD-1: the check of the key reads the path as received, so no other spelling may reach the controller. */
    @Test
    void otherSpellingsOfThePathAreNotFound() throws Exception {
        for (String path : List.of(
                "/api/v1/site/%76isits",
                "/api/v1/site/visits;x=1",
                "/api/v1//site/visits",
                "/api/v1/x/../site/visits",
                "/api/v1/site/./visits")) {
            MockHttpServletResponse response =
                    new VisitCalls().origin(null).key(null).path(path).send(mvc);
            assertThat(response.getStatus()).as(path).isEqualTo(404);
        }
        assertThat(limiter.trackedOrigins()).isZero();
        assertThat(SiteVisitTables.total(jdbc, TODAY)).isZero();
    }

    /** BR1.5 over a real connection: with the declared size, in chunks, and with neither. */
    @Test
    void aBodyIsRefusedWithAndWithoutADeclaredSize() throws Exception {
        HttpResponse<String> declared = overTheWire(HttpRequest.BodyPublishers.ofString("secret-body"));
        HttpResponse<String> chunked = overTheWire(HttpRequest.BodyPublishers.ofInputStream(
                () -> new ByteArrayInputStream("secret-body".getBytes(StandardCharsets.UTF_8))));

        for (HttpResponse<String> refused : List.of(declared, chunked)) {
            assertThat(refused.statusCode()).isEqualTo(400);
            assertThat(json.readTree(refused.body()).get("fields").toString()).contains("body");
            assertThat(refused.body()).doesNotContain("secret-body");
        }
        assertThat(overTheWire(HttpRequest.BodyPublishers.noBody()).statusCode())
                .isEqualTo(204);
        assertThat(SiteVisitTables.total(jdbc, TODAY)).isEqualTo(1);
    }

    /** Anyone may send these without a session, so none may count as a failure of the api (it would fire an alarm). */
    @Test
    void aMalformedCallIsNeverAFailureOfTheApi() throws Exception {
        double failures = counted("failure");
        double bodies = counted("body");

        assertThat(raw("Content-Type: multipart/form-data\r\nContent-Length: 0\r\n\r\n"))
                .contains(" 400 ");
        assertThat(raw("Transfer-Encoding: chunked\r\n\r\nnot-a-size\r\n")).contains(" 400 ");
        assertThat(raw("Content-Type: nonsense\r\nAccept: nonsense\r\nContent-Length: 0\r\n\r\n"))
                .contains(" 204 ");

        assertThat(counted("body") - bodies).isEqualTo(2);
        assertThat(counted("failure")).isEqualTo(failures);
        assertThat(SiteVisitTables.total(jdbc, TODAY)).isEqualTo(1);
    }

    @Test
    void aTokenIsIgnoredAndACallWithoutAnOriginCounts() throws Exception {
        assertThat(new VisitCalls()
                        .authorization("Bearer not-a-token")
                        .send(mvc)
                        .getStatus())
                .isEqualTo(204);
        assertThat(new VisitCalls().origin(null).send(mvc).getStatus()).isEqualTo(204);
        assertThat(SiteVisitTables.total(jdbc, TODAY)).isEqualTo(2);
    }

    /** SD-1: the same answer as the common guard, without its audit event. */
    @Test
    void theRefusalOfTheModeIsTheOneOfTheCommonGuardWithoutAnAuditEvent() throws Exception {
        long audited = auditEvents();
        JsonNode here =
                problem(new VisitCalls().path(VisitCalls.ROUTE + "?mode=REAL"), 403, "REAL_MODE_UNAVAILABLE", null);
        assertThat(auditEvents()).isEqualTo(audited);

        MockHttpServletResponse common = new VisitCalls()
                .path("/api/v1/auth/challenge?mode=REAL")
                .origin(null)
                .send(mvc);

        assertThat(common.getStatus()).isEqualTo(403);
        JsonNode there = json.readTree(common.getContentAsString());
        for (String field : List.of("type", "title", "status", "detail", "code")) {
            assertThat(here.get(field)).as(field).isEqualTo(there.get(field));
        }
        assertThat(auditEvents()).as("the common guard audits").isEqualTo(audited + 1);
    }

    /** SD-5, RD-2: with every connection of the pool taken, only a real visit needs one, and it fails as 503. */
    @Test
    void withoutAConnectionOnlyARealVisitFails() throws Exception {
        double failures = counted("failure");
        List<Connection> taken = new ArrayList<>();
        try {
            int size = dataSource.unwrap(HikariDataSource.class).getMaximumPoolSize();
            for (int i = 0; i < size; i++) {
                taken.add(dataSource.getConnection());
            }
            problem(new VisitCalls().body("x"), 400, "VALIDATION_FAILED", "body");
            problem(new VisitCalls().path(VisitCalls.ROUTE + "?mode=REAL"), 403, "REAL_MODE_UNAVAILABLE", null);
            problem(new VisitCalls().key(null), 400, "VALIDATION_FAILED", "Idempotency-Key");
            assertThat(new VisitCalls().browser(VisitCalls.ROBOT).send(mvc).getStatus())
                    .isEqualTo(204);
            for (int call = 5; call <= 60; call++) {
                limiter.acquire("203.0.113.7");
            }
            assertThat(new VisitCalls().send(mvc).getStatus()).isEqualTo(429);
            assertThat(counted("failure")).as("no refusal needed a connection").isEqualTo(failures);

            JsonNode failed = problem(new VisitCalls().from("198.51.100.9"), 503, "SERVICE_UNAVAILABLE", null);

            assertThat(failed.toString()).doesNotContainIgnoringCase("connection");
        } finally {
            for (Connection connection : taken) {
                connection.close();
            }
        }
        assertThat(counted("failure") - failures).isEqualTo(1);
        assertThat(SiteVisitTables.total(jdbc, TODAY)).isZero();
    }

    private JsonNode problem(VisitCalls call, int status, String code, String field) throws Exception {
        MockHttpServletResponse response = call.send(mvc);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(VisitCalls.SITE);
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        if (field != null) {
            assertThat(problem.get("fields").size()).isEqualTo(1);
            assertThat(problem.get("fields").get(0).get("field").asText()).isEqualTo(field);
        }
        return problem;
    }

    private HttpResponse<String> overTheWire(HttpRequest.BodyPublisher body) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + VisitCalls.ROUTE))
                            .header("Idempotency-Key", UUID.randomUUID().toString())
                            .POST(body)
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    /** The first line of the answer to a call the client of Java would not send. */
    private String raw(String rest) throws Exception {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(10_000);
            String head = "POST " + VisitCalls.ROUTE
                    + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\nIdempotency-Key: " + UUID.randomUUID()
                    + "\r\n";
            socket.getOutputStream().write((head + rest).getBytes(StandardCharsets.US_ASCII));
            return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    .readLine();
        }
    }

    private long auditEvents() {
        return jdbc.sql("select count(*) from audit_outbox").query(Long.class).single();
    }

    private double counted(String outcome) {
        return registry.get("site_visits_total")
                .tag("outcome", outcome)
                .counter()
                .count();
    }
}
