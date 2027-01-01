package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.completion.RegistrationCompletion;
import com.memetrade.identity.domain.completion.RegistrationCompletion.Result;
import com.memetrade.identity.domain.completion.RegistrationCompletion.Submission;
import com.memetrade.identity.domain.idempotency.IdempotencyStore;
import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.infra.RequestDigest;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestStandings;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 261229-cadastro-usuario U4, Step 4, written before the code (BR1.1 to BR1.4, BR2.1 to BR2.5; NFR1.1, NFR1.2, NFR2.1,
 * NFR2.3, NFR7.4, NFR8.1 to NFR8.3, NFR8.11, NFR10.6; RD-1): a person who already has an account completes the
 * registration, or is refused, on PostgreSQL.
 */
class RegistrationCompletionIT extends AbstractPostgresIT {

    private static final String UNDER_18 = "2015-05-17";

    @MockitoSpyBean
    private RegistrationStore registrations;

    @MockitoSpyBean
    private RefusalStore refusals;

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @MockitoSpyBean
    private IdempotencyStore keys;

    @Autowired
    private RegistrationCompletion completion;

    @Autowired
    private AccountStandings standings;

    @Autowired
    private RequestDigest digests;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TestAccounts.Seeded person;

    @BeforeEach
    void aPersonWithoutARegistration() {
        jdbc.sql("delete from user_registration").update();
        person = pending();
    }

    @AfterEach
    void restore() {
        reset(registrations, refusals, audit, keys);
        TestStandings.noBlocks(jdbc);
    }

    /** U7 (BR4.2): with the account held the block is seen, and nothing is written, a refusal included. */
    @Test
    void aBlockedAccountCompletesNothing() {
        TestStandings.block(jdbc, person.tenantId(), person.userId());
        UUID key = UUID.randomUUID();

        assertBlocked(() -> complete(person, TestRegistrations.brazil(50), key));
        assertBlocked(() -> complete(person, bornOn(UNDER_18, 50), key));

        assertNothingWritten(key);
        TestStandings.unblock(jdbc, person.userId());
        assertThat(complete(person, TestRegistrations.brazil(50), key)).isInstanceOf(Result.Completed.class);
    }

    /** U7 (NFR8.4): the block was first; the submission that waited for it sees it. */
    @Test
    void aSubmissionThatWaitedForABlockInProgressWritesNothing() {
        UUID key = UUID.randomUUID();
        CompletableFuture<Result> submitting;
        try (HeldAccount block = HeldAccount.nothingYet(transactionManager, jdbc)) {
            block.run(() -> TestStandings.blockHoldingTheAccount(jdbc, person.tenantId(), person.userId()));
            submitting = CompletableFuture.supplyAsync(() -> complete(person, TestRegistrations.brazil(51), key));
            block.awaitAWaiter();
        }

        assertThatThrownBy(submitting::join).cause().isInstanceOfSatisfying(ApiException.class, refused -> assertThat(
                        refused.code())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED));
        assertNothingWritten(key);
    }

    /** U7 (BR4.2): the block came between the attempt that was undone and the refusal about to be written. */
    @Test
    void aBlockBetweenTheTransactionsLeavesNoRefusal() {
        UUID key = UUID.randomUUID();
        betweenTheTransactions(() -> TestStandings.block(jdbc, person.tenantId(), person.userId()));

        assertBlocked(() -> complete(person, bornOn(UNDER_18, 52), key));

        assertNothingWritten(key);
    }

    private static void assertBlocked(Runnable call) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED));
    }

    private void assertNothingWritten(UUID key) {
        assertThat(jdbc.sql("select count(*) from user_registration where user_id = :u")
                        .param("u", person.userId())
                        .query(Long.class)
                        .single())
                .isZero();
        assertThat(refusalOf(person)).isEmpty();
        assertThat(events(person, AuditActions.REGISTRATION_COMPLETED)).isEmpty();
        assertThat(events(person, AuditActions.REGISTRATION_REFUSED)).isEmpty();
        assertThat(answersOf(key)).isZero();
    }

    @Test
    void anAcceptedRegistrationIsWrittenWithTheEventAndTheEmptyAnswerAndErasesTheRefusal() throws Exception {
        refuse(person, "UNDERAGE");
        double before = completed();
        UUID key = UUID.randomUUID();

        assertThat(complete(person, TestRegistrations.brazil(1), key)).isInstanceOf(Result.Completed.class);

        assertThat(state(person)).isEqualTo(State.ACTIVE);
        assertThat(refusalOf(person)).isEmpty();
        assertThat(jdbc.sql("select tenant_id, country, cpf_key_version from user_registration where user_id = :u")
                        .param("u", person.userId())
                        .query()
                        .singleRow())
                .isEqualTo(Map.of("tenant_id", person.tenantId(), "country", "BR", "cpf_key_version", 1));
        JsonNode event = event(person, AuditActions.REGISTRATION_COMPLETED);
        assertThat(event.get("tenantId").asText()).isEqualTo(person.tenantId().toString());
        assertThat(event.get("actor").asText()).contains(person.userId().toString());
        assertThat(event.get("targetRef").asText()).isEqualTo("user:" + person.userId());
        assertThat(event.get("details")).isEmpty();
        Map<String, Object> stored = storedAnswer(key);
        assertThat(stored.get("response_status")).isEqualTo(204);
        assertThat(stored.get("response_body")).isNull();
        assertThat(completed()).isEqualTo(before + 1);
    }

    /** NFR8.1: whatever write fails, the account is the one of before, refusal included, and the key is free. */
    @Test
    void aFailureOfAnyWriteLeavesTheAccountAsItWas() {
        refuse(person, "UNDERAGE");
        IllegalStateException injected = new IllegalStateException("injected");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(target(keys)).tryClaim(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(registrations)).insert(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(refusals)).erase(any(), any()),
                () -> doThrow(injected).when(target(audit)).publish(argThat(event -> event != null)),
                () -> doThrow(injected).when(target(keys)).complete(any(), any(), anyInt(), any(), any()));
        UUID key = UUID.randomUUID();
        double before = completed();
        for (int i = 0; i < failures.size(); i++) {
            failures.get(i).run();

            assertThatThrownBy(() -> complete(person, TestRegistrations.brazil(2), key))
                    .as("write %d", i)
                    .isSameAs(injected);

            restore();
            assertThat(state(person)).as("write %d", i).isEqualTo(State.REGISTRATION_REFUSED);
            assertThat(refusalOf(person)).containsExactly("UNDERAGE");
            assertThat(events(person, AuditActions.REGISTRATION_COMPLETED)).isEmpty();
            assertThat(answersOf(key)).isZero();
        }
        assertThat(completed()).isEqualTo(before);
        // Nothing was spent: the very same submission works once the write works.
        assertThat(complete(person, TestRegistrations.brazil(2), key)).isInstanceOf(Result.Completed.class);
    }

    @Test
    void aPersonUnderEighteenIsRefusedWithOnlyTheCodeAndTheDateIsNotKept() throws Exception {
        double before = refusedCount("underage");
        UUID key = UUID.randomUUID();

        assertThat(complete(person, bornOn(UNDER_18, 3), key))
                .isEqualTo(new Result.Refused(RegistrationRefusal.UNDERAGE));

        assertThat(state(person)).isEqualTo(State.REGISTRATION_REFUSED);
        assertRefusedWithOnly(person, "UNDERAGE");
        assertThat(answersOf(key)).isZero();
        assertThat(rowsWith(UNDER_18)).isEmpty();
        assertThat(rowsWithTheCpf(3)).isEmpty();
        assertThat(refusedCount("underage")).isEqualTo(before + 1);
    }

    @Test
    void theCpfOfAnotherAccountIsRefusedWithOnlyTheCodeAndTheOtherAccountIsUntouched() throws Exception {
        TestAccounts.Seeded owner = pending();
        complete(owner, TestRegistrations.brazil(4), UUID.randomUUID());
        double before = refusedCount("cpf_in_use");

        assertThat(complete(person, TestRegistrations.brazil(4), UUID.randomUUID()))
                .isEqualTo(new Result.Refused(RegistrationRefusal.CPF_IN_USE));

        assertRefusedWithOnly(person, "CPF_IN_USE");
        assertThat(state(owner)).isEqualTo(State.ACTIVE);
        assertThat(refusedCount("cpf_in_use")).isEqualTo(before + 1);
        // BR2.4: the last reason stands, and a CPF of nobody frees the account.
        clock.advance(Duration.ofMinutes(1));
        complete(person, bornOn(UNDER_18, 5), UUID.randomUUID());
        assertThat(refusalOf(person)).containsExactly("UNDERAGE");
        assertThat(jdbc.sql("select refused_at from registration_refusal where user_id = :u")
                        .param("u", person.userId())
                        .query(Timestamp.class)
                        .single()
                        .toInstant())
                .isEqualTo(clock.instant());
        assertThat(complete(person, TestRegistrations.brazil(5), UUID.randomUUID()))
                .isInstanceOf(Result.Completed.class);
        assertThat(state(person)).isEqualTo(State.ACTIVE);
    }

    /** NFR8.1, RD-1: the attempt was undone and the refusal could not be written; nobody is told a reason. */
    @Test
    void aFailureOfTheSecondTransactionLeavesTheAccountPending() {
        IllegalStateException injected = new IllegalStateException("injected");
        double before = refusedCount("underage");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(target(refusals)).save(any(), any(), any(), any()),
                () -> doThrow(injected).when(target(audit)).publish(argThat(event -> event != null)));
        for (Runnable failure : failures) {
            failure.run();

            assertThatThrownBy(() -> complete(person, bornOn(UNDER_18, 6), UUID.randomUUID()))
                    .isSameAs(injected);

            restore();
            assertThat(state(person)).isEqualTo(State.REGISTRATION_PENDING);
            assertThat(events(person, AuditActions.REGISTRATION_REFUSED)).isEmpty();
        }
        assertThat(refusedCount("underage")).isEqualTo(before);
    }

    /** BR2.3: another tab completed, or the account left, between the two transactions. */
    @Test
    void theSecondTransactionLooksAtTheAccountAgain() {
        betweenTheTransactions(() -> TestRegistrations.insert(jdbc, person.tenantId(), person.userId()));
        assertThat(complete(person, bornOn(UNDER_18, 7), UUID.randomUUID())).isInstanceOf(Result.AlreadyComplete.class);
        assertThat(refusalOf(person)).isEmpty();
        restore();

        TestAccounts.Seeded leaving = pending();
        betweenTheTransactions(() -> TestAccounts.setUserStatus(jdbc, leaving.userId(), "DISABLED"));
        assertThatThrownBy(() -> complete(leaving, bornOn(UNDER_18, 8), UUID.randomUUID()))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.UNAUTHENTICATED));
        assertThat(refusalOf(leaving)).isEmpty();
        assertThat(events(person, AuditActions.REGISTRATION_REFUSED)).isEmpty();
    }

    @Test
    void wrongFieldsComeAllAtOnceAndChangeNothing() {
        double before = refusedCount("validation");

        Result result = complete(
                person,
                new RegistrationInput("", "nada", "BR", TestRegistrations.BIRTH_DATE, "123"),
                UUID.randomUUID());

        assertThat(result).isInstanceOfSatisfying(Result.Invalid.class, invalid -> assertThat(invalid.fields())
                .extracting(problem -> problem.field())
                .contains("fullName", "email", "cpf"));
        assertThat(state(person)).isEqualTo(State.REGISTRATION_PENDING);
        assertThat(events(person, AuditActions.REGISTRATION_REFUSED)).isEmpty();
        assertThat(refusedCount("validation")).isEqualTo(before + 1);
    }

    @Test
    void whoAlreadyHasARegistrationOrIsOutOfUseChangesNothing() {
        TestAccounts.Seeded registered = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        // BR1.1: before the fields, so the answer is the same whatever was typed.
        assertThat(complete(registered, bornOn(UNDER_18, 9), UUID.randomUUID()))
                .isInstanceOf(Result.AlreadyComplete.class);
        assertThat(complete(registered, new RegistrationInput(null, null, null, null, null), UUID.randomUUID()))
                .isInstanceOf(Result.AlreadyComplete.class);
        assertThat(state(registered)).isEqualTo(State.ACTIVE);

        TestAccounts.setUserStatus(jdbc, person.userId(), "DISABLED");
        assertThatThrownBy(() -> complete(person, TestRegistrations.brazil(10), UUID.randomUUID()))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.UNAUTHENTICATED));
    }

    /** NFR8.11, NFR2.1: the same answer for the same body, 409 for another one, and only a keyed mark is stored. */
    @Test
    void theSameKeyAnswersTheSameAndKeepsNothingThatWasTyped() {
        UUID key = UUID.randomUUID();
        RegistrationInput input = TestRegistrations.brazil(11);
        double before = completed();
        complete(person, input, key);

        assertThat(complete(person, input, key)).isInstanceOf(Result.Completed.class);

        assertThat(events(person, AuditActions.REGISTRATION_COMPLETED)).hasSize(1);
        assertThat(completed()).isEqualTo(before + 1);
        assertThatThrownBy(() -> complete(person, TestRegistrations.brazil(12), key))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT));
        Map<String, Object> stored = storedAnswer(key);
        assertThat(stored.get("request_digest"))
                .isEqualTo(digest(input))
                .isNotEqualTo(com.memetrade.identity.domain.idempotency.RequestDigest.ofJson(body(input)));
        assertThat(rowsWithTheCpf(11)).isEmpty();
        assertThat(rowsWithTheCpf(12)).isEmpty();
    }

    /** NFR8.2: the row of the account is the only door, so there is never a refusal beside a registration. */
    @Test
    void twoSubmissionsOfOneAccountEndWithOneOfTheTwo() {
        for (int round = 0; round < 5; round++) {
            TestAccounts.Seeded both = pending();
            int cpf = 20 + round;
            List<Concurrently.Outcome<Result>> outcomes = Concurrently.run(
                    () -> complete(both, TestRegistrations.brazil(cpf), UUID.randomUUID()),
                    () -> complete(both, bornOn(UNDER_18, cpf), UUID.randomUUID()));

            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            assertThat(state(both)).isEqualTo(State.ACTIVE);
            assertThat(refusalOf(both)).isEmpty();
            assertThat(events(both, AuditActions.REGISTRATION_COMPLETED)).hasSize(1);
        }
    }

    @Test
    void oneCpfInTwoAccountsAtTheSameTimeLeavesOneActiveAndOneRefused() {
        TestAccounts.Seeded other = pending();

        List<Concurrently.Outcome<Result>> outcomes = Concurrently.run(
                () -> complete(person, TestRegistrations.brazil(30), UUID.randomUUID()),
                () -> complete(other, TestRegistrations.brazil(30), UUID.randomUUID()));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(outcomes.stream().map(Concurrently.Outcome::value))
                .containsExactlyInAnyOrder(new Result.Completed(), new Result.Refused(RegistrationRefusal.CPF_IN_USE));
        assertThat(List.of(state(person), state(other)))
                .containsExactlyInAnyOrder(State.ACTIVE, State.REGISTRATION_REFUSED);
    }

    /** Step 5, BR1.5, NFR6.1: five in an hour, refusals included; the sixth changes nothing and says how long to wait. */
    @Test
    void theSixthAttemptOfAnAccountInAnHourWaits() {
        RegistrationInput underage = bornOn(UNDER_18, 40);
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(complete(person, underage, UUID.randomUUID())).isInstanceOf(Result.Refused.class);
            clock.advance(Duration.ofMinutes(5));
        }
        UUID key = UUID.randomUUID();

        assertThat(complete(person, TestRegistrations.brazil(40), key))
                .isEqualTo(new Result.Limited(Duration.ofMinutes(35)));

        assertThat(state(person)).isEqualTo(State.REGISTRATION_REFUSED);
        assertThat(events(person, AuditActions.REGISTRATION_REFUSED)).hasSize(5);
        assertThat(answersOf(key)).isZero();
        assertThat(complete(pending(), TestRegistrations.brazil(41), UUID.randomUUID()))
                .as("each account has its own window")
                .isInstanceOf(Result.Completed.class);
        clock.advance(Duration.ofMinutes(35));
        assertThat(complete(person, TestRegistrations.brazil(40), key)).isInstanceOf(Result.Completed.class);
    }

    /** Step 5, BR1.5: a wrong field, a repetition and an account that is already complete spend no attempt. */
    @Test
    void whatIsNotAnAttemptDoesNotCount() {
        for (int i = 0; i < 6; i++) {
            assertThat(complete(person, new RegistrationInput(null, null, null, null, null), UUID.randomUUID()))
                    .isInstanceOf(Result.Invalid.class);
        }
        for (int i = 0; i < 4; i++) {
            complete(person, bornOn(UNDER_18, 42), UUID.randomUUID());
        }
        UUID key = UUID.randomUUID();
        for (int i = 0; i < 6; i++) {
            assertThat(complete(person, TestRegistrations.brazil(42), key))
                    .as("the fifth attempt and its repetitions")
                    .isInstanceOf(Result.Completed.class);
        }
        assertThat(complete(person, TestRegistrations.brazil(42), UUID.randomUUID()))
                .isInstanceOf(Result.AlreadyComplete.class);
    }

    /** NFR7.4: after the warm-up and by the best of three rounds. */
    @Test
    @SuppressWarnings("unchecked")
    void twentyPeopleAtTheSameTimeStayUnderHalfASecond() {
        List<Double> rounds = new ArrayList<>();
        for (int round = 0; round < 4; round++) {
            Callable<Double>[] people = new Callable[20];
            for (int i = 0; i < people.length; i++) {
                TestAccounts.Seeded one = pending();
                RegistrationInput input = TestRegistrations.brazil(100 + round * 20 + i);
                people[i] = () -> {
                    long started = System.nanoTime();
                    assertThat(complete(one, input, UUID.randomUUID())).isInstanceOf(Result.Completed.class);
                    return (System.nanoTime() - started) / 1_000_000.0;
                };
            }
            List<Concurrently.Outcome<Double>> outcomes = Concurrently.run(people);
            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            double[] millis = outcomes.stream()
                    .mapToDouble(Concurrently.Outcome::value)
                    .sorted()
                    .toArray();
            if (round > 0) {
                rounds.add(millis[(int) Math.ceil(millis.length * 0.95) - 1]);
            }
        }
        assertThat(rounds.stream().mapToDouble(Double::doubleValue).min().orElseThrow())
                .as("p95 in ms of each round: %s", rounds)
                .isLessThanOrEqualTo(500.0);
    }

    /**
     * Regression found by the U6: after a refusal of the database the release of the key failed too, and the driver put
     * the first failure, with the whole row of the person, in the cause of the second.
     */
    @Test
    void aRefusalOfTheDatabaseNeverCarriesTheRowOfThePerson() {
        connect(OWNER)
                .sql("alter table user_registration add constraint synthetic_ck check (country <> 'PT')")
                .update();
        try {
            assertThatThrownBy(() -> complete(person, TestRegistrations.portugal(), UUID.randomUUID()))
                    .isInstanceOf(RegistrationStorageException.class)
                    .hasMessage("The registration storage failed (SQLState 23514)")
                    .hasNoCause();
        } finally {
            connect(OWNER)
                    .sql("alter table user_registration drop constraint synthetic_ck")
                    .update();
        }
    }

    private Result complete(TestAccounts.Seeded account, RegistrationInput input, UUID key) {
        return completion.complete(new Submission(
                new Principal(account.tenantId(), account.userId(), Role.BETA_USER),
                input,
                new IdempotencyKey(key),
                digest(input),
                "corr-" + account.userId()));
    }

    private String digest(RegistrationInput input) {
        return digests.ofJson(body(input));
    }

    private byte[] body(RegistrationInput input) {
        return TestRegistrations.json(json, input).toString().getBytes(StandardCharsets.UTF_8);
    }

    private static RegistrationInput bornOn(String date, int cpf) {
        RegistrationInput adult = TestRegistrations.brazil(cpf);
        return new RegistrationInput(adult.fullName(), adult.email(), adult.country(), date, adult.cpf());
    }

    private TestAccounts.Seeded pending() {
        return TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
    }

    /** The second transaction starts by locking the account; the refusal it is about to write is the meeting point. */
    private void betweenTheTransactions(Runnable meanwhile) {
        doAnswer(call -> {
                    Object released = call.callRealMethod();
                    // The first transaction still holds the account, so the other tab writes when it lets go.
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            CompletableFuture.runAsync(meanwhile).join();
                        }
                    });
                    return released;
                })
                .when(target(keys))
                .release(any(), any());
    }

    private State state(TestAccounts.Seeded account) {
        return standings.standing(account.tenantId(), account.userId()).state();
    }

    private void refuse(TestAccounts.Seeded account, String reason) {
        jdbc.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                        + " values (:user, :tenant, :reason, now())")
                .param("user", account.userId())
                .param("tenant", account.tenantId())
                .param("reason", reason)
                .update();
    }

    private List<String> refusalOf(TestAccounts.Seeded account) {
        return jdbc.sql("select reason from registration_refusal where user_id = :u")
                .param("u", account.userId())
                .query(String.class)
                .list();
    }

    private void assertRefusedWithOnly(TestAccounts.Seeded account, String reason) throws Exception {
        assertThat(refusalOf(account)).containsExactly(reason);
        assertThat(jdbc.sql("select count(*) from user_registration where user_id = :u")
                        .param("u", account.userId())
                        .query(Long.class)
                        .single())
                .isZero();
        JsonNode event = event(account, AuditActions.REGISTRATION_REFUSED);
        assertThat(event.get("targetRef").asText()).isEqualTo("user:" + account.userId());
        assertThat(event.get("details")).isEqualTo(json.createObjectNode().put("reason", reason));
        assertThat(events(account, AuditActions.REGISTRATION_COMPLETED)).isEmpty();
    }

    private JsonNode event(TestAccounts.Seeded account, String action) throws Exception {
        List<String> events = events(account, action);
        assertThat(events).hasSize(1);
        return json.readTree(events.getFirst());
    }

    private List<String> events(TestAccounts.Seeded account, String action) {
        return OutboxEvents.payloads(jdbc, action).stream()
                .filter(payload -> payload.contains(account.userId().toString()))
                .toList();
    }

    private Map<String, Object> storedAnswer(UUID key) {
        Map<String, Object> row = new HashMap<>();
        jdbc.sql("select request_digest, response_status, response_body::text as response_body"
                        + " from idempotency_record where idempotency_key = :key")
                .param("key", key)
                .query((rs, n) -> {
                    row.put("request_digest", rs.getString("request_digest"));
                    row.put("response_status", rs.getInt("response_status"));
                    row.put("response_body", rs.getString("response_body"));
                    return n;
                })
                .single();
        return row;
    }

    private long answersOf(UUID key) {
        return jdbc.sql("select count(*) from idempotency_record where idempotency_key = :key")
                .param("key", key)
                .query(Long.class)
                .single();
    }

    /** NFR1.1: in no column of any table, as text or as the bytes of the text. */
    private List<String> rowsWithTheCpf(int number) {
        String digits = TestCpfs.number(number);
        List<String> found = new ArrayList<>(rowsWith(digits));
        found.addAll(rowsWith(TestCpfs.punctuated(number)));
        found.addAll(rowsWith(HexFormat.of().formatHex(digits.getBytes(StandardCharsets.US_ASCII))));
        return found;
    }

    private List<String> rowsWith(String value) {
        // The owner reads every table, whatever the application may read.
        JdbcClient owner = connect(OWNER);
        List<String> tables = owner.sql("select tablename from pg_tables where schemaname = 'public'")
                .query(String.class)
                .list();
        assertThat(tables).contains("user_registration", "registration_refusal", "idempotency_record", "audit_outbox");
        return tables.stream()
                .filter(table -> owner.sql(
                                "select exists (select 1 from \"" + table + "\" t where position(:v in t::text) > 0)")
                        .param("v", value)
                        .query(Boolean.class)
                        .single())
                .toList();
    }

    private double completed() {
        return meters.get("memetrade.registrations.completed")
                .tag("path", "existing")
                .counter()
                .count();
    }

    private double refusedCount(String reason) {
        return meters.get("memetrade.registrations.refused")
                .tag("reason", reason)
                .counter()
                .count();
    }

    private static <T> T target(T spy) {
        return AopTestUtils.getUltimateTargetObject(spy);
    }
}
