package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.waitlist.web.WaitlistIpLimiter;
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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261221-site-comercial U1, Step 12 (F3, BR1.5, BR1.7, BR1.9, BR2.2 to BR2.10): the public request for an invite, with
 * the switch on, through every filter and the database.
 */
@TestPropertySource(properties = "memetrade.waitlist.enabled=true")
class WaitlistRouteIT extends AbstractPostgresIT {

    private static final String BIG = "{\"email\":\"" + "a".repeat(1100) + "@example.com\"}";
    private static final LocalDate TODAY = LocalDate.ofInstant(MutableClock.DEFAULT_START, ZoneOffset.UTC);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private WaitlistIpLimiter limiter;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private com.memetrade.testsupport.AdminSessions adminSessions;

    @LocalServerPort
    private int port;

    @BeforeEach
    void emptyList() {
        WaitlistTables.clear();
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void aNewEmailIsReceivedNormalizedAndCountedInTheDay() throws Exception {
        double before = counted("accepted");

        MockHttpServletResponse response =
                WaitlistCalls.email("  Ana@Example.COM ").send(mvc);

        assertThat(response.getStatus()).isEqualTo(202);
        assertThat(response.getContentAsString()).isEqualTo("{\"status\":\"RECEIVED\"}");
        assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(WaitlistCalls.SITE);
        assertThat(response.getHeader("Access-Control-Expose-Headers")).contains("Retry-After", "X-Correlation-Id");
        assertThat(response.getHeader("Access-Control-Allow-Credentials")).isNull();
        assertThat(response.getHeader("Set-Cookie")).isNull();
        assertThat(jdbc.sql("select email from waitlist_request")
                        .query(String.class)
                        .list())
                .containsExactly("ana@example.com");
        assertThat(WaitlistTables.total(jdbc, TODAY)).isEqualTo(1);
        assertThat(counted("accepted") - before).isEqualTo(1);
    }

    /** U3 (C3, BR1.1): the administrator reads what the public route received; with it off, AdminWaitlistRouteIT. */
    @Test
    void theAdministratorSeesTheRequestReceivedByThePublicRoute() throws Exception {
        WaitlistCalls.email("Ana@Example.COM").send(mvc);

        MockHttpServletResponse list = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                        "/api/v1/admin/waitlist/requests")
                                .header(
                                        "Authorization",
                                        adminSessions.openAdminSession().bearer()))
                .andReturn()
                .getResponse();

        assertThat(list.getStatus()).isEqualTo(200);
        assertThat(json.readTree(list.getContentAsString()).get("items"))
                .extracting(item -> item.get("email").asText())
                .containsExactly("ana@example.com");
    }

    @Test
    void aRepeatedEmailAndARepeatedKeyCreateNothingMore() throws Exception {
        String key = UUID.randomUUID().toString();
        WaitlistCalls.email("ana@example.com").key(key).send(mvc);

        assertThat(WaitlistCalls.email("ana@example.com").key(key).send(mvc).getStatus())
                .isEqualTo(202);
        assertThat(WaitlistCalls.email("ANA@example.com").send(mvc).getStatus()).isEqualTo(202);

        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(1);
        assertThat(WaitlistTables.total(jdbc, TODAY)).isEqualTo(1);
        // BR1.7: the same key with another e-mail is another request.
        assertThat(WaitlistCalls.email("bia@example.com").key(key).send(mvc).getStatus())
                .isEqualTo(202);
        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(2);
    }

    /** NFR4, BR1.5, BR2.5: nothing in seven answers in a row tells a listed e-mail from a new one. */
    @Test
    void theSameSequenceOfSendsGetsTheSameAnswersForANewAndAListedEmail() throws Exception {
        WaitlistCalls.email("listed@example.com").from("198.51.100.1").send(mvc);

        List<Map<String, String>> fresh = sevenSends("fresh@example.com", "198.51.100.2");
        List<Map<String, String>> listed = sevenSends("listed@example.com", "198.51.100.3");

        assertThat(fresh).isEqualTo(listed);
        assertThat(fresh)
                .extracting(answer -> answer.get("status"))
                .containsExactly("202", "202", "202", "202", "202", "429", "429");
    }

    /** BR2.10: each call also breaks every later check, so the answer proves which one came first. */
    @Test
    void theChecksAnswerInTheFixedOrder() throws Exception {
        MockHttpServletResponse otherOrigin = new WaitlistCalls()
                .origin("https://evil.example")
                .body(BIG)
                .key(null)
                .send(mvc);
        assertThat(otherOrigin.getStatus()).isEqualTo(403);
        assertThat(otherOrigin.getHeader("Access-Control-Allow-Origin")).isNull();
        assertThat(limiter.trackedOrigins()).as("another origin is not counted").isZero();

        problem(new WaitlistCalls().body(BIG).key(null), 400, "VALIDATION_FAILED", "body");
        problem(new WaitlistCalls().body("{\"mode\":\"REAL\"}").key(null), 403, "REAL_MODE_UNAVAILABLE", null);
        problem(new WaitlistCalls().body("{\"email\":\"x\"}").key(null), 400, "VALIDATION_FAILED", "Idempotency-Key");
        problem(new WaitlistCalls().body("{\"email\":\"x\"}").key("no"), 400, "VALIDATION_FAILED", "Idempotency-Key");
        JsonNode format = problem(new WaitlistCalls().body("{\"email\":\"x\"}"), 400, "VALIDATION_FAILED", "email");
        assertThat(format.toString()).doesNotContain("\"x\"");

        // The five above were counted, so the limit now comes before the size of the body.
        MockHttpServletResponse limited = new WaitlistCalls().body(BIG).send(mvc);
        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 60);
        assertThat(limited.getHeader("Access-Control-Allow-Origin")).isEqualTo(WaitlistCalls.SITE);
        assertThat(json.readTree(limited.getContentAsString()).get("code").asText())
                .isEqualTo("RATE_LIMITED");
        assertThat(WaitlistTables.requests(jdbc)).isZero();
        assertThat(WaitlistTables.total(jdbc, TODAY)).isZero();
    }

    @Test
    void anythingButAnObjectWithOnlyTheEmailIsRefused() throws Exception {
        List<WaitlistCalls> refused = List.of(
                new WaitlistCalls().body(null),
                new WaitlistCalls().body("null"),
                new WaitlistCalls().body("[]"),
                new WaitlistCalls().body("{\"email\":"),
                new WaitlistCalls().body("{\"email\":\"ana@example.com\",\"name\":\"Ana\"}"),
                new WaitlistCalls().body("{\"email\":{\"a\":1}}"),
                WaitlistCalls.email("ana@example.com").contentType("text/plain"),
                WaitlistCalls.email("ana@example.com").contentType(null));
        for (int i = 0; i < refused.size(); i++) {
            problem(refused.get(i).from("198.51.100." + (i + 1)), 400, "VALIDATION_FAILED", "body");
        }
        problem(new WaitlistCalls().body("{}"), 400, "VALIDATION_FAILED", "email");
        problem(new WaitlistCalls().body("{\"email\":null}"), 400, "VALIDATION_FAILED", "email");
        assertThat(WaitlistTables.requests(jdbc)).isZero();
    }

    /** SD-1: the check of the key reads the path as received, so no other spelling may reach the controller. */
    @Test
    void otherSpellingsOfThePathAreNotFound() throws Exception {
        for (String path : List.of(
                "/api/v1/waitlist/%72equests",
                "/api/v1/waitlist/requests;x=1",
                "/api/v1//waitlist/requests",
                "/api/v1/x/../waitlist/requests",
                "/api/v1/waitlist/./requests")) {
            MockHttpServletResponse response = WaitlistCalls.email("ana@example.com")
                    .origin(null)
                    .key(null)
                    .path(path)
                    .send(mvc);
            assertThat(response.getStatus()).as(path).isEqualTo(404);
        }
        assertThat(limiter.trackedOrigins()).isZero();
        assertThat(WaitlistTables.requests(jdbc)).isZero();
    }

    /** SD-4 over a real connection: with the declared size and in chunks, without it. */
    @Test
    void aBigBodyIsRefusedWithAndWithoutADeclaredSize() throws Exception {
        assertThat(overTheWire(HttpRequest.BodyPublishers.ofString(BIG)).statusCode())
                .isEqualTo(400);
        HttpResponse<String> chunked = overTheWire(HttpRequest.BodyPublishers.ofInputStream(
                () -> new ByteArrayInputStream(BIG.getBytes(StandardCharsets.UTF_8))));

        assertThat(chunked.statusCode()).isEqualTo(400);
        assertThat(json.readTree(chunked.body()).get("fields").toString()).contains("body");
        assertThat(overTheWire(HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(
                                "{\"email\":\"chunked@example.com\"}".getBytes(StandardCharsets.UTF_8))))
                        .statusCode())
                .isEqualTo(202);
        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(1);
    }

    /** Anyone may send these without a session, so none may count as a failure of the api (it would fire an alarm). */
    @Test
    void aMalformedCallIsNeverAFailureOfTheApi() throws Exception {
        double failures = counted("failure");
        double formats = counted("format");

        assertThat(raw("Content-Type: multipart/form-data\r\nContent-Length: 0\r\n\r\n"))
                .contains(" 400 ");
        assertThat(raw("Content-Type: application/json\r\nTransfer-Encoding: chunked\r\n\r\nnot-a-size\r\n"))
                .contains(" 400 ");
        // Ten bytes announced and one sent before the caller stops sending.
        assertThat(raw("Content-Type: application/json\r\nContent-Length: 10\r\n\r\n{"))
                .contains(" 400 ");

        assertThat(counted("format") - formats).isEqualTo(3);
        assertThat(counted("failure")).isEqualTo(failures);
    }

    /** The first line of the answer to a call the client of Java would not send. */
    private String raw(String rest) throws Exception {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(10_000);
            String head = "POST /api/v1/waitlist/requests HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n"
                    + "Idempotency-Key: " + UUID.randomUUID() + "\r\n";
            socket.getOutputStream().write((head + rest).getBytes(StandardCharsets.US_ASCII));
            socket.shutdownOutput();
            return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    .readLine();
        }
    }

    @Test
    void aForgedForwardedForDoesNotBuyAnotherWindow() throws Exception {
        for (int i = 1; i <= 5; i++) {
            assertThat(WaitlistCalls.email("ana@example.com")
                            .forwardedFor("198.51.100." + i)
                            .send(mvc)
                            .getStatus())
                    .isEqualTo(202);
        }

        assertThat(WaitlistCalls.email("ana@example.com")
                        .forwardedFor("198.51.100.99")
                        .send(mvc)
                        .getStatus())
                .isEqualTo(429);
    }

    @Test
    void aTokenSentWithTheRequestIsIgnored() throws Exception {
        assertThat(WaitlistCalls.email("ana@example.com")
                        .authorization("Bearer not-a-token")
                        .send(mvc)
                        .getStatus())
                .isEqualTo(202);
    }

    @Test
    void aCallWithoutAnOriginIsAnswered() throws Exception {
        assertThat(WaitlistCalls.email("ana@example.com").origin(null).send(mvc).getStatus())
                .isEqualTo(202);
    }

    @Test
    void aFailureOfTheDatabaseIsATechnicalErrorWithTheHeadersOfTheOrigin() throws Exception {
        double before = counted("failure");
        connect(OWNER)
                .sql("alter table waitlist_request rename to waitlist_request_away")
                .update();
        MockHttpServletResponse response;
        try {
            response = WaitlistCalls.email("ana@example.com").send(mvc);
        } finally {
            connect(OWNER)
                    .sql("alter table waitlist_request_away rename to waitlist_request")
                    .update();
        }

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(WaitlistCalls.SITE);
        assertThat(response.getContentAsString()).doesNotContain("ana@example.com", "waitlist_request", "42P01");
        assertThat(counted("failure") - before).isEqualTo(1);
        assertThat(WaitlistTables.total(jdbc, TODAY)).isZero();
    }

    private JsonNode problem(WaitlistCalls call, int status, String code, String field) throws Exception {
        MockHttpServletResponse response = call.send(mvc);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(WaitlistCalls.SITE);
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        if (field != null) {
            assertThat(problem.get("fields").size()).isEqualTo(1);
            assertThat(problem.get("fields").get(0).get("field").asText()).isEqualTo(field);
        }
        return problem;
    }

    /** Status, headers and body of each answer, without the correlation id and the date. */
    private List<Map<String, String>> sevenSends(String email, String address) throws Exception {
        List<Map<String, String>> answers = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            MockHttpServletResponse response =
                    WaitlistCalls.email(email).from(address).send(mvc);
            Map<String, String> answer = new TreeMap<>();
            answer.put("status", String.valueOf(response.getStatus()));
            for (String header : response.getHeaderNames()) {
                if (!header.equalsIgnoreCase("X-Correlation-Id") && !header.equalsIgnoreCase("Date")) {
                    answer.put("header " + header, String.join(",", response.getHeaders(header)));
                }
            }
            ObjectNode body = (ObjectNode) json.readTree(response.getContentAsString());
            body.remove("correlationId");
            answer.put("body", body.toString());
            answers.add(answer);
        }
        return answers;
    }

    private HttpResponse<String> overTheWire(HttpRequest.BodyPublisher body) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + WaitlistCalls.ROUTE))
                            .header("Content-Type", "application/json")
                            .header("Idempotency-Key", UUID.randomUUID().toString())
                            .POST(body)
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    private double counted(String outcome) {
        return registry.get("waitlist_requests_total")
                .tag("outcome", outcome)
                .counter()
                .count();
    }
}
