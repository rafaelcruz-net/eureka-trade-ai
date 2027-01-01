package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.identity.api.UserDirectory;
import com.memetrade.identity.api.UserDirectoryUnavailable;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestAccounts.Seeded;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestStandings;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U6, Steps 9 and 10, written before the code (BR3.1 to BR3.5, BR4.1 to BR4.5; NFR2.2, NFR4.1,
 * NFR4.6, NFR6.3, NFR10.2; SD-2, SD-3, C6): the routes of the people with an account, for the administrator, through
 * every filter and the database.
 */
class AdminUsersRoutesIT extends AbstractPostgresIT {

    private static final String SEARCH = "/api/v1/admin/users/search";
    private static final String PROBE = "sondagem8214";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions sessions;

    @Autowired
    private RegistrationService creation;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private UserDirectory directory;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    private AdminSessions.AdminSession admin;

    @BeforeEach
    void anAdministrator() {
        jdbc.sql("update app_user set status = 'DISABLED' where role = 'BETA_USER'")
                .update();
        jdbc.sql("delete from user_registration").update();
        Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :u")
                .param("u", account.userId())
                .update();
        admin = sessions.openAdminSessionFor(account.tenantId(), account.userId());
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void stopListening() {
        root.detachAppender(logs);
        reset(directory);
        jdbc.sql("update app_user set status = 'DISABLED' where role = 'BETA_USER'")
                .update();
    }

    // ------------------------------------------------------------------ the list and the search

    @Test
    void theSearchAnswersThePageWithTheThreeStandings() throws Exception {
        Seeded active = registered(TestRegistrations.brazil(8501));
        Seeded pending = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        Seeded refused = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        TestStandings.makeRefused(jdbc, refused.tenantId(), refused.userId());

        MockHttpServletResponse response = search("{}");

        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode page = json.readTree(response.getContentAsString());
        assertThat(page.fieldNames()).toIterable().containsExactlyInAnyOrder("items", "nextCursor");
        assertThat(page.get("nextCursor").isNull()).isTrue();
        assertThat(page.get("items")).hasSize(3);
        for (JsonNode row : page.get("items")) {
            assertThat(row.fieldNames())
                    .toIterable()
                    .containsExactlyInAnyOrder("userId", "walletAddress", "createdAt", "state", "registration");
        }
        assertThat(row(page, active).get("state").asText()).isEqualTo("ACTIVE");
        JsonNode registration = row(page, active).get("registration");
        assertThat(registration.fieldNames())
                .toIterable()
                .containsExactlyInAnyOrder("fullName", "email", "country", "age", "cpfMasked");
        assertThat(registration.get("age").isInt()).isTrue();
        assertThat(row(page, active).get("walletAddress").asText()).isEqualTo(active.walletAddress());
        assertThat(row(page, pending).get("state").asText()).isEqualTo("REGISTRATION_PENDING");
        assertThat(row(page, pending).get("registration").isNull()).isTrue();
        assertThat(row(page, refused).get("state").asText()).isEqualTo("REGISTRATION_REFUSED");
        assertThat(response.getContentAsString())
                .doesNotContain(TestCpfs.number(8501), TestCpfs.punctuated(8501), "CPF_IN_USE");
    }

    @Test
    void theNextPageBeginsWhereTheFirstEndedAndThePositionHasNoTerm() throws Exception {
        for (int i = 0; i < 3; i++) {
            registered(new RegistrationInput(
                    "Pessoa Exemplo", PROBE + "." + i + "@example.test", "PT", "1990-05-17", null));
        }
        JsonNode first = json.readTree(
                search("{\"term\":\" " + PROBE + " \",\"limit\":2}").getContentAsString());
        String cursor = first.get("nextCursor").asText();
        JsonNode second = json.readTree(
                search("{\"term\":\"" + PROBE + "\",\"limit\":2,\"cursor\":\"" + cursor + "\",\"state\":\"ACTIVE\"}")
                        .getContentAsString());

        assertThat(first.get("items")).hasSize(2);
        assertThat(second.get("items")).hasSize(1);
        assertThat(second.get("nextCursor").isNull()).isTrue();
        assertThat(new String(java.util.Base64.getUrlDecoder().decode(cursor), java.nio.charset.StandardCharsets.UTF_8))
                .doesNotContain(PROBE);
    }

    @Test
    void whatIsNotInTheClosedListIs400WithoutRepeatingIt() throws Exception {
        String farAway = java.util.Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(("{\"v\":1,\"q\":\"admin-users\",\"t\":\"+1000000000-01-01T00:00:00Z\",\"i\":\""
                                + UUID.randomUUID() + "\"}")
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        for (String body : List.of(
                "",
                "[]",
                "{\"" + PROBE + "\":1}",
                "{\"term\":\"a\"}",
                "{\"term\":\"  a  \"}",
                "{\"term\":\"" + "a".repeat(255) + "\"}",
                "{\"term\":\"ab\\u0000\"}",
                "{\"term\":\"ab\\ncd\"}",
                "{\"term\":12345}",
                "{\"state\":\"BLOCKED\"}",
                "{\"state\":\"" + PROBE + "\"}",
                "{\"state\":0}",
                "{\"cursor\":\"" + PROBE + "\"}",
                "{\"cursor\":\"" + farAway + "\"}",
                "{\"limit\":0}",
                "{\"limit\":101}",
                "{\"limit\":\"5\"}",
                "{\"limit\":5.5}",
                "{\"limit\":99999999999}",
                "{\"term\":\"" + "a".repeat(9000) + "\"}")) {
            JsonNode problem = problem(search(body), 400, "VALIDATION_FAILED");
            assertThat(problem.toString()).as(body).doesNotContain(PROBE);
        }
        assertThat(search("{\"state\":null,\"term\":null,\"cursor\":null,\"limit\":null}")
                        .getStatus())
                .isEqualTo(200);
        assertThat(search("{\"term\":\"" + "a".repeat(254) + "\",\"limit\":100}")
                        .getStatus())
                .isEqualTo(200);
    }

    /** BR4.5: the key is demanded and the term is stored nowhere, not even in the record of the repetitions. */
    @Test
    void theKeyIsDemandedAndNothingOfTheSearchIsStoredOrLogged() throws Exception {
        long keysBefore = count("idempotency_record");
        UUID key = UUID.randomUUID();
        logs.list.clear();

        problem(call(HttpMethod.POST, SEARCH, admin.bearer(), null, "{}"), 400, "VALIDATION_FAILED");
        assertThat(call(HttpMethod.POST, SEARCH, admin.bearer(), key, "{\"term\":\"" + PROBE + "\"}")
                        .getStatus())
                .isEqualTo(200);
        assertThat(call(HttpMethod.POST, SEARCH, admin.bearer(), key, "{\"term\":\"another\"}")
                        .getStatus())
                .as("the same key with another body: there is nothing to compare with")
                .isEqualTo(200);
        doThrow(new UserDirectoryUnavailable("08006"))
                .when((UserDirectory) AopTestUtils.getUltimateTargetObject(directory))
                .page(any(), any());
        problem(search("{\"term\":\"" + PROBE + "\"}"), 503, "SERVICE_UNAVAILABLE");

        assertThat(count("idempotency_record")).isEqualTo(keysBefore);
        assertThat(jdbc.sql("select count(*) from audit_outbox where payload::text like :probe")
                        .param("probe", "%" + PROBE + "%")
                        .query(Long.class)
                        .single())
                .isZero();
        assertNoLogHas(PROBE);
        assertThat(linesOf("AdminUsersEntryFilter"))
                .contains("Admin users: route=/api/v1/admin/users/search, outcome=read, adminId=" + admin.adminId()
                        + ", rows=0");
        assertThat(linesOf("AdminUsersController"))
                .containsExactly("Admin users failed: operation=searchUsers, error=UserDirectoryUnavailable");
    }

    // ------------------------------------------------------------------ one registration

    @Test
    void theRegistrationOfAPersonIsReadAndCorrected() throws Exception {
        Seeded person = registered(TestRegistrations.brazil(8502));

        MockHttpServletResponse before = read(person.userId());
        assertThat(before.getStatus()).isEqualTo(200);
        assertThat(before.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode registration = json.readTree(before.getContentAsString());
        assertThat(registration.fieldNames())
                .toIterable()
                .containsExactlyInAnyOrder("fullName", "email", "country", "birthDate", "cpfMasked", "version");
        assertThat(registration.get("version").asInt()).isEqualTo(1);

        UUID key = UUID.randomUUID();
        String body = correction(person, b -> b.put("fullName", "Pessoa Corrigida"));
        MockHttpServletResponse corrected = correct(person.userId(), body, key);
        assertThat(corrected.getStatus()).as(corrected.getContentAsString()).isEqualTo(204);
        assertThat(corrected.getContentAsString()).isEmpty();
        assertThat(corrected.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(correct(person.userId(), body, key).getStatus())
                .as("the same call again")
                .isEqualTo(204);
        problem(
                correct(person.userId(), correction(person, b -> b.put("fullName", "Terceira")), key),
                409,
                "IDEMPOTENCY_CONFLICT");

        JsonNode after = json.readTree(read(person.userId()).getContentAsString());
        assertThat(after.get("fullName").asText()).isEqualTo("Pessoa Corrigida");
        assertThat(after.get("version").asInt()).isEqualTo(2);
        assertThat(jdbc.sql("select reason from admin_action_reason where user_id = :u")
                        .param("u", person.userId())
                        .query(String.class)
                        .list())
                .containsExactly("Pedido da pessoa");
    }

    @Test
    void eachRefusalOfACorrectionHasItsAnswerAndChangesNothing() throws Exception {
        Seeded person = registered(TestRegistrations.brazil(8503));
        registered(TestRegistrations.brazil(8504));

        JsonNode invalid = problem(
                correct(person.userId(), correction(person, b -> b.put("email", "x")
                        .put("reason", " "))),
                422,
                "VALIDATION_FAILED");
        assertThat(invalid.get("fields"))
                .extracting(field -> field.get("field").asText())
                .containsExactly("email", "reason");
        problem(correct(person.userId(), correction(person, b -> b.put("birthDate", "2015-05-17"))), 422, "UNDERAGE");
        problem(
                correct(person.userId(), correction(person, b -> b.put("cpf", TestCpfs.number(8504)))),
                409,
                "CPF_ALREADY_REGISTERED");
        problem(correct(person.userId(), correction(person, b -> b.put("version", 9))), 409, "REGISTRATION_CHANGED");
        for (String body : List.of(
                "",
                correction(person, b -> b.put(PROBE, "x")),
                correction(person, b -> b.put("version", "1")),
                correction(person, b -> b.put("version", 1.5)),
                correction(person, b -> b.remove("version")),
                correction(person, b -> b.put("reason", 5)),
                correction(person, b -> b.put("reason", "a".repeat(9000))))) {
            assertThat(problem(correct(person.userId(), body), 400, "VALIDATION_FAILED")
                            .toString())
                    .doesNotContain(PROBE);
        }
        problem(
                call(HttpMethod.PUT, route(person.userId()), admin.bearer(), null, correction(person, b -> {})),
                400,
                "VALIDATION_FAILED");

        assertThat(json.readTree(read(person.userId()).getContentAsString())
                        .get("version")
                        .asInt())
                .isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, AuditActions.REGISTRATION_CORRECTION_REFUSED, "user:" + person.userId()))
                .isEqualTo(2);
    }

    /** NFR4.2: which of the reasons it was is never told. */
    @Test
    void whoHasNoRegistrationToCorrectIsTheSame404() throws Exception {
        Seeded pending = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        Seeded deleted = registered(TestRegistrations.portugal());
        jdbc.sql("update app_user set status = 'ANONYMIZED' where user_id = :u")
                .param("u", deleted.userId())
                .update();
        List<String> answers = new java.util.ArrayList<>();
        for (UUID id : List.of(UUID.randomUUID(), pending.userId(), deleted.userId(), admin.adminId())) {
            answers.add(withoutTheCorrelation(problem(read(id), 404, "NOT_FOUND")));
            answers.add(withoutTheCorrelation(problem(correct(id, correction(pending, b -> {})), 404, "NOT_FOUND")));
        }
        assertThat(answers.stream().distinct()).hasSize(1);
        problem(
                call(HttpMethod.GET, "/api/v1/admin/users/not-an-id/registration", admin.bearer(), null, null),
                400,
                "VALIDATION_FAILED");
    }

    @Test
    void onlyAnAdministratorReachesTheRoutes() throws Exception {
        Seeded person = registered(TestRegistrations.portugal());
        String guest = guestToken();
        for (Object[] route : new Object[][] {
            {HttpMethod.POST, SEARCH, "{}"},
            {HttpMethod.GET, route(person.userId()), null},
            {HttpMethod.PUT, route(person.userId()), correction(person, b -> {})}
        }) {
            HttpMethod method = (HttpMethod) route[0];
            assertThat(call(method, (String) route[1], null, UUID.randomUUID(), (String) route[2])
                            .getStatus())
                    .isEqualTo(401);
            problem(
                    call(method, (String) route[1], guest, UUID.randomUUID(), (String) route[2]),
                    403,
                    "FORBIDDEN_ROLE");
        }
    }

    /** NFR2.2, NFR4.6: one line for each call, with who asked and which account, and nothing of the person. */
    @Test
    void theLinesOfTheLogHaveWhoAskedAndNothingOfThePerson() throws Exception {
        Seeded person = registered(new RegistrationInput(
                "Sondagem Inventada", PROBE + "@example.test", "BR", "1987-04-13", TestCpfs.number(8505)));
        logs.list.clear();

        search("{\"term\":\"Sondagem\"}");
        read(person.userId());
        correct(person.userId(), correction(person, b -> b.put("reason", "Motivo " + PROBE)
                .put("fullName", "Sondagem Nova")));
        correct(person.userId(), correction(person, b -> b.put("reason", "Motivo " + PROBE)));
        correct(person.userId(), correction(person, b -> b.put("version", 2).put("birthDate", "2015-04-13")));
        correct(person.userId(), "{\"" + PROBE + "\":1}");

        assertNoLogHas("Sondagem", PROBE, "1987-04-13", TestCpfs.number(8505), TestCpfs.punctuated(8505));
        String line = "Admin users: route=/api/v1/admin/users/{userId}/registration, outcome=%s, adminId="
                + admin.adminId() + ", accountId=" + person.userId();
        assertThat(linesOf("AdminUsersEntryFilter"))
                .containsExactly(
                        "Admin users: route=/api/v1/admin/users/search, outcome=read, adminId=" + admin.adminId()
                                + ", rows=1",
                        line.formatted("read"),
                        line.formatted("accepted"),
                        line.formatted("stale"),
                        line.formatted("underage"),
                        line.formatted("invalid_body"));
    }

    // ------------------------------------------------------------------ helpers

    private Seeded registered(RegistrationInput input) {
        Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> assertThat(
                        creation.create(account.tenantId(), account.userId(), input, Optional.empty()))
                .isInstanceOf(RegistrationService.Creation.Created.class));
        return account;
    }

    /** The stored data without the CPF, as the dialog sends them, with a reason. */
    private String correction(Seeded person, Consumer<ObjectNode> change) throws Exception {
        ObjectNode body = json.createObjectNode();
        var stored = jdbc.sql("select full_name, email, country, birth_date::text as birth from user_registration"
                        + " where user_id = :u")
                .param("u", person.userId())
                .query()
                .listOfRows();
        if (stored.isEmpty()) {
            body.put("fullName", "Pessoa de Teste")
                    .put("email", "x@example.test")
                    .put("country", "PT");
            body.put("birthDate", "1990-05-17");
        } else {
            body.put("fullName", (String) stored.getFirst().get("full_name"));
            body.put("email", (String) stored.getFirst().get("email"));
            body.put("country", (String) stored.getFirst().get("country"));
            body.put("birthDate", (String) stored.getFirst().get("birth"));
        }
        body.put("version", 1).put("reason", "Pedido da pessoa");
        change.accept(body);
        return json.writeValueAsString(body);
    }

    private String guestToken() throws Exception {
        com.memetrade.testsupport.TestWallet wallet = com.memetrade.testsupport.TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        com.memetrade.testsupport.AuthFlow auth = new com.memetrade.testsupport.AuthFlow(mvc, json);
        return "Bearer " + auth.accessToken(auth.login(wallet));
    }

    private static String route(UUID userId) {
        return "/api/v1/admin/users/" + userId + "/registration";
    }

    private MockHttpServletResponse search(String body) throws Exception {
        return call(HttpMethod.POST, SEARCH, admin.bearer(), UUID.randomUUID(), body);
    }

    private MockHttpServletResponse read(UUID userId) throws Exception {
        return call(HttpMethod.GET, route(userId), admin.bearer(), null, null);
    }

    private MockHttpServletResponse correct(UUID userId, String body) throws Exception {
        return correct(userId, body, UUID.randomUUID());
    }

    private MockHttpServletResponse correct(UUID userId, String body, UUID key) throws Exception {
        return call(HttpMethod.PUT, route(userId), admin.bearer(), key, body);
    }

    private MockHttpServletResponse call(HttpMethod method, String path, String bearer, UUID key, String body)
            throws Exception {
        var request = method == HttpMethod.GET ? get(path) : request(method, path);
        if (bearer != null) {
            request.header("Authorization", bearer);
        }
        if (key != null) {
            request.header("Idempotency-Key", key.toString());
        }
        if (body != null) {
            request.contentType("application/json").content(body);
        }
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

    private static String withoutTheCorrelation(JsonNode problem) {
        return ((ObjectNode) problem.deepCopy()).without("correlationId").toString();
    }

    private static JsonNode row(JsonNode page, Seeded account) {
        for (JsonNode row : page.get("items")) {
            if (row.get("userId").asText().equals(account.userId().toString())) {
                return row;
            }
        }
        throw new AssertionError("no row of " + account.userId());
    }

    private long count(String table) {
        return jdbc.sql("select count(*) from " + table).query(Long.class).single();
    }

    private List<String> linesOf(String logger) {
        return List.copyOf(logs.list).stream()
                .filter(event -> event.getLoggerName().endsWith(logger))
                .map(event -> event.getFormattedMessage().replaceAll(", durationMs=\\d+", ""))
                .toList();
    }

    private void assertNoLogHas(String... values) {
        for (ILoggingEvent event : List.copyOf(logs.list)) {
            assertThat(event.getFormattedMessage()
                            + event.getMDCPropertyMap()
                            + (event.getThrowableProxy() == null
                                    ? ""
                                    : ThrowableProxyUtil.asString(event.getThrowableProxy())))
                    .doesNotContain(values);
        }
    }
}
