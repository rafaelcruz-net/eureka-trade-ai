package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.web.RegistrationCheckIpLimiter;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U6, Step 10, written before the code (BR1.1 to BR1.6; NFR2.2, NFR3.1, NFR6.2, NFR6.3, NFR7.3,
 * NFR10.2, NFR10.4; SD-1, C3): {@code GET} and {@code PUT /api/v1/registration} through every filter and the database.
 */
class RegistrationChangeRoutesIT extends AbstractPostgresIT {

    private static final String ROUTE = "/api/v1/registration";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions sessions;

    @Autowired
    private RegistrationCheckIpLimiter limiter;

    @Autowired
    private RegistrationService creation;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private RegistrationStore registrations;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    private record Guest(UUID userId, String bearer) {}

    @BeforeEach
    void listen() {
        jdbc.sql("delete from user_registration").update();
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void stopListening() {
        root.detachAppender(logs);
        reset(registrations);
    }

    @Test
    void thePersonReadsAndChangesTheOwnRegistration() throws Exception {
        Guest guest = guest(TestRegistrations.brazil(8601));

        MockHttpServletResponse first = read(guest);
        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(first.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(json.readTree(first.getContentAsString()))
                .isEqualTo(json.createObjectNode()
                        .put("fullName", TestRegistrations.FULL_NAME)
                        .put("email", TestRegistrations.EMAIL)
                        .put("country", "BR")
                        .put("birthDate", TestRegistrations.BIRTH_DATE)
                        .put("cpfMasked", "***." + TestCpfs.punctuated(8601).substring(4, 11) + "-**")
                        .put("version", 1));

        UUID key = UUID.randomUUID();
        String body = change(b -> b.put("fullName", "Pessoa Mudada").put("country", "PT"));
        MockHttpServletResponse changed = send(guest, body, key);
        assertThat(changed.getStatus()).as(changed.getContentAsString()).isEqualTo(204);
        assertThat(changed.getContentAsString()).isEmpty();
        assertThat(changed.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(send(guest, body, key).getStatus()).isEqualTo(204);
        problem(send(guest, change(b -> b.put("fullName", "Terceira")), key), 409, "IDEMPOTENCY_CONFLICT");

        JsonNode after = json.readTree(read(guest).getContentAsString());
        assertThat(after.get("fullName").asText()).isEqualTo("Pessoa Mudada");
        assertThat(after.get("version").asInt()).isEqualTo(2);
        assertThat(after.get("cpfMasked").isNull()).as("the CPF stays").isFalse();
    }

    @Test
    void whoHasNoCpfReadsNull() throws Exception {
        JsonNode registration =
                json.readTree(read(guest(TestRegistrations.portugal())).getContentAsString());

        assertThat(registration.has("cpfMasked")).isTrue();
        assertThat(registration.get("cpfMasked").isNull()).isTrue();
    }

    @Test
    void eachRefusalHasItsAnswerAndMovesNoCountOfTheRegistrations() throws Exception {
        Guest guest = guest(TestRegistrations.portugal());
        guest(TestRegistrations.brazil(8602));
        double before = countsOfTheRegistrations();

        problem(send(guest, change(b -> b.put("version", 7))), 409, "REGISTRATION_CHANGED");
        JsonNode invalid =
                problem(send(guest, change(b -> b.put("fullName", "").put("country", "BR"))), 422, "VALIDATION_FAILED");
        assertThat(invalid.get("fields"))
                .extracting(field -> field.get("field").asText())
                .containsExactly("fullName", "cpf");
        JsonNode inUse = problem(
                send(guest, change(b -> b.put("country", "BR").put("cpf", TestCpfs.number(8602)))),
                409,
                "REGISTRATION_NOT_ACCEPTED");
        assertThat(inUse.toString()).doesNotContainIgnoringCase("cpf");
        doThrow(new RegistrationStorageException("08006"))
                .when((RegistrationStore) AopTestUtils.getUltimateTargetObject(registrations))
                .update(any(), any(), anyInt(), any(), any(), any());
        problem(send(guest, change(b -> b.put("fullName", "Outra Pessoa"))), 503, "SERVICE_UNAVAILABLE");
        reset(registrations);

        assertThat(json.readTree(read(guest).getContentAsString())
                        .get("version")
                        .asInt())
                .isEqualTo(1);
        assertThat(countsOfTheRegistrations()).isEqualTo(before);
    }

    @Test
    void aBodyOutOfTheFormatIs400AndTheReadDoesNotCountForTheLimit() throws Exception {
        Guest guest = guest(TestRegistrations.portugal());
        for (int call = 0; call < 12; call++) {
            assertThat(read(guest).getStatus()).isEqualTo(200);
        }
        assertThat(limiter.trackedOrigins()).isZero();
        for (String body : List.of(
                "",
                change(b -> b.put("birthDate", "1990-05-17")),
                change(b -> b.put("sondagem8215", "x")),
                change(b -> b.put("version", "1")),
                change(b -> b.put("version", 1.5)),
                change(b -> b.remove("version")),
                change(b -> b.put("fullName", 5)),
                change(b -> b.put("fullName", "a".repeat(5000))))) {
            assertThat(problem(send(guest, body), 400, "VALIDATION_FAILED").toString())
                    .doesNotContain("sondagem8215");
        }
        MockHttpServletResponse withoutAKey = mvc.perform(put(ROUTE)
                        .header("Authorization", guest.bearer())
                        .contentType("application/json")
                        .content(change(b -> {})))
                .andReturn()
                .getResponse();
        problem(withoutAKey, 400, "VALIDATION_FAILED");
        assertThat(send(guest, change(b -> {})).getStatus()).isEqualTo(204);

        MockHttpServletResponse limited = send(guest, change(b -> {}));
        assertThat(problem(limited, 429, "RATE_LIMITED").get("reason").asText()).isEqualTo("IP_LIMIT");
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 60);
    }

    @Test
    void theLimitOfTheAccountIs429WithTheWait() throws Exception {
        Guest guest = guest(TestRegistrations.portugal());
        for (int call = 0; call < 5; call++) {
            assertThat(send(guest, change(b -> {})).getStatus()).isEqualTo(204);
        }

        MockHttpServletResponse limited = send(guest, change(b -> b.put("fullName", "Outra Pessoa")));

        assertThat(problem(limited, 429, "RATE_LIMITED").get("reason").asText()).isEqualTo("ACCOUNT_LIMIT");
        assertThat(Integer.parseInt(limited.getHeader("Retry-After"))).isBetween(1, 3600);
    }

    @Test
    void withoutASessionItIs401AndAnAdministratorIsRefused() throws Exception {
        assertThat(mvc.perform(get(ROUTE)).andReturn().getResponse().getStatus())
                .isEqualTo(401);
        Guest nobody = new Guest(null, "Bearer none");
        assertThat(send(nobody, change(b -> {})).getStatus()).isEqualTo(401);
        Guest admin = new Guest(null, sessions.openAdminSession().bearer());
        problem(read(admin), 403, "FORBIDDEN_ROLE");
        problem(send(admin, change(b -> {})), 403, "FORBIDDEN_ROLE");
    }

    /** NFR3.1: person and tenant come only from the token; there is no way to name another account. */
    @Test
    void anotherAccountCannotBeNamed() throws Exception {
        Guest mine = guest(TestRegistrations.portugal());
        Guest other = guest(new RegistrationInput("Outra Exemplo", "outra@example.test", "PT", "1990-05-17", null));
        for (String field : List.of("userId", "tenantId", "accountId")) {
            problem(send(mine, change(b -> b.put(field, other.userId().toString()))), 400, "VALIDATION_FAILED");
        }
        String query = "?userId=" + other.userId() + "&accountId=" + other.userId();
        assertThat(mvc.perform(get(ROUTE + query).header("Authorization", mine.bearer()))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .contains(TestRegistrations.FULL_NAME)
                .doesNotContain("Outra Exemplo");
        assertThat(mvc.perform(put(ROUTE + query)
                                .header("Authorization", mine.bearer())
                                .header("Idempotency-Key", UUID.randomUUID().toString())
                                .contentType("application/json")
                                .content(change(b -> b.put("fullName", "Pessoa Mudada"))))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(204);

        assertThat(json.readTree(read(mine).getContentAsString())
                        .get("fullName")
                        .asText())
                .isEqualTo("Pessoa Mudada");
        assertThat(json.readTree(read(other).getContentAsString())
                        .get("fullName")
                        .asText())
                .isEqualTo("Outra Exemplo");
    }

    /** NFR2.2, NFR10.2: one line for each call, and nothing typed in any of them. */
    @Test
    void theLinesOfTheLogHaveNothingOfThePerson() throws Exception {
        Guest guest = guest(
                new RegistrationInput("Sondagem Inventada", "sondagem8215@example.test", "PT", "1987-04-13", null));
        logs.list.clear();

        read(guest);
        send(guest, change(b -> b.put("fullName", "Sondagem Nova").put("email", "sondagem8215@example.test")));
        send(guest, change(b -> b.put("fullName", "Sondagem Nova")));
        send(guest, change(b -> b.put("sondagem8215", "x")));

        for (ILoggingEvent event : List.copyOf(logs.list)) {
            assertThat(event.getFormattedMessage()
                            + event.getMDCPropertyMap()
                            + (event.getThrowableProxy() == null
                                    ? ""
                                    : ThrowableProxyUtil.asString(event.getThrowableProxy())))
                    .doesNotContain("Sondagem", "sondagem8215", "1987-04-13");
        }
        assertThat(List.copyOf(logs.list).stream()
                        .map(event -> event.getFormattedMessage().replaceAll(", durationMs=\\d+", ""))
                        .filter(line -> line.startsWith("Registration")))
                .containsExactly(
                        "Registration read: route=/api/v1/registration, outcome=read",
                        "Registration entry: route=/api/v1/registration, outcome=accepted",
                        "Registration entry: route=/api/v1/registration, outcome=stale",
                        "Registration entry: route=/api/v1/registration, outcome=invalid_body");
    }

    /** NFR7.3: 20 people at the same time. */
    @Test
    void twentyPeopleReadTheirOwnWithinTheLimit() throws Exception {
        List<Guest> people = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            people.add(guest(TestRegistrations.brazil(8610 + i)));
            clock.advance(Duration.ofSeconds(30));
        }
        read(people.getFirst());
        List<Long> millis = java.util.Collections.synchronizedList(new ArrayList<>());

        @SuppressWarnings("unchecked")
        java.util.concurrent.Callable<Integer>[] readers = people.stream()
                .map(guest -> (java.util.concurrent.Callable<Integer>) () -> {
                    int status = 200;
                    for (int run = 0; run < 5; run++) {
                        long started = System.nanoTime();
                        status = Math.max(status, read(guest).getStatus());
                        millis.add(Duration.ofNanos(System.nanoTime() - started).toMillis());
                    }
                    assertThat(status).isEqualTo(200);
                    return status;
                })
                .toArray(java.util.concurrent.Callable[]::new);
        assertThat(Concurrently.run(readers)).noneMatch(Concurrently.Outcome::failed);

        List<Long> sorted = millis.stream().sorted().toList();
        assertThat(sorted).hasSize(100);
        assertThat(sorted.get(94)).as("p95 of " + sorted).isLessThanOrEqualTo(300);
    }

    // ------------------------------------------------------------------ helpers

    private Guest guest(RegistrationInput input) throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, wallet.address());
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", seeded.userId())
                .update();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> assertThat(
                        creation.create(seeded.tenantId(), seeded.userId(), input, Optional.empty()))
                .isInstanceOf(RegistrationService.Creation.Created.class));
        AuthFlow auth = new AuthFlow(mvc, json);
        return new Guest(seeded.userId(), "Bearer " + auth.accessToken(auth.login(wallet)));
    }

    private String change(Consumer<ObjectNode> change) throws Exception {
        ObjectNode body = json.createObjectNode()
                .put("fullName", TestRegistrations.FULL_NAME)
                .put("email", TestRegistrations.EMAIL)
                .put("country", "PT")
                .put("version", 1);
        change.accept(body);
        return json.writeValueAsString(body);
    }

    private double countsOfTheRegistrations() {
        return meters.getMeters().stream()
                .filter(meter -> meter.getId().getName().matches("memetrade[._]registrations.*"))
                .filter(Counter.class::isInstance)
                .mapToDouble(meter -> ((Counter) meter).count())
                .sum();
    }

    private MockHttpServletResponse read(Guest guest) throws Exception {
        return mvc.perform(get(ROUTE).header("Authorization", guest.bearer()))
                .andReturn()
                .getResponse();
    }

    private MockHttpServletResponse send(Guest guest, String body) throws Exception {
        return send(guest, body, UUID.randomUUID());
    }

    private MockHttpServletResponse send(Guest guest, String body, UUID key) throws Exception {
        return mvc.perform(put(ROUTE)
                        .header("Authorization", guest.bearer())
                        .header("Idempotency-Key", key.toString())
                        .contentType("application/json")
                        .content(body))
                .andReturn()
                .getResponse();
    }

    private JsonNode problem(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        return problem;
    }
}
