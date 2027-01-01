package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.change.RegistrationChange;
import com.memetrade.identity.domain.change.RegistrationChange.Result;
import com.memetrade.identity.domain.change.RegistrationChange.Submission;
import com.memetrade.identity.domain.completion.RegistrationCompletion;
import com.memetrade.identity.domain.idempotency.IdempotencyStore;
import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.domain.registration.RegistrationService;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U6, Step 5, written before the code (BR1.3, BR1.5 to BR1.7, BR2.1 to BR2.3; NFR1.1, NFR1.3,
 * NFR2.1, NFR5.1, NFR6.1, NFR7.4, NFR8.1 to NFR8.6, NFR8.9, NFR10.4; RD-1): a person changes the own registration, on
 * PostgreSQL.
 */
class RegistrationChangeIT extends AbstractPostgresIT {

    private static final String NEW_NAME = "Pessoa de Teste Mudada";
    private static final String NEW_EMAIL = "mudada@example.test";

    @MockitoSpyBean
    private RegistrationStore registrations;

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @MockitoSpyBean
    private IdempotencyStore keys;

    @Autowired
    private RegistrationChange changes;

    @Autowired
    private RegistrationCompletion completion;

    @Autowired
    private RegistrationService creation;

    @Autowired
    private RegistrationReading reading;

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
    void aPersonWithARegistration() {
        jdbc.sql("delete from user_registration").update();
        person = registered(TestRegistrations.brazil(8001));
    }

    @AfterEach
    void restore() {
        reset(registrations, audit, keys);
        TestStandings.noBlocks(jdbc);
    }

    /** U7 (BR4.2, NFR8.4): with the account held the block is seen, also by the change that waited for it. */
    @Test
    void aBlockedAccountChangesNothing() {
        RegistrationView before = view(person);
        UUID key = UUID.randomUUID();
        CompletableFuture<Result> changing;
        try (HeldAccount block = HeldAccount.nothingYet(transactionManager, jdbc)) {
            block.run(() -> TestStandings.blockHoldingTheAccount(jdbc, person.tenantId(), person.userId()));
            changing =
                    CompletableFuture.supplyAsync(() -> change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 1, key));
            block.awaitAWaiter();
        }

        assertThatThrownBy(changing::join).cause().isInstanceOfSatisfying(ApiException.class, refused -> assertThat(
                        refused.code())
                .isEqualTo(ErrorCode.ACCOUNT_BLOCKED));
        assertThatThrownBy(() -> change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 1, key))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.ACCOUNT_BLOCKED));
        assertThat(view(person)).isEqualTo(before);
        assertNoEvent(person);
        assertThat(answersOf(key)).isEmpty();
    }

    @Test
    void anAcceptedChangeIsWrittenWithTheVersionTheEventAndTheEmptyAnswer() throws Exception {
        RegistrationView before = view(person);
        List<Double> metrics = registrationMetrics();
        clock.advance(Duration.ofMinutes(1));
        UUID key = UUID.randomUUID();

        assertThat(change(person, input(NEW_NAME, NEW_EMAIL, "PT", null), 1, key))
                .isInstanceOf(Result.Saved.class);

        // FR5.3: who leaves Brazil keeps the CPF; the birth date never changes here.
        assertThat(view(person))
                .isEqualTo(new RegistrationView(NEW_NAME, NEW_EMAIL, "PT", before.birthDate(), before.cpfMasked(), 2));
        assertThat(jdbc.sql("select updated_at = :now and created_at < updated_at from user_registration"
                                + " where user_id = :u")
                        .param("now", java.sql.Timestamp.from(clock.instant()))
                        .param("u", person.userId())
                        .query(Boolean.class)
                        .single())
                .isTrue();
        JsonNode event =
                json.readTree(events(person, AuditActions.REGISTRATION_CHANGED).getFirst());
        assertThat(event.get("tenantId").asText()).isEqualTo(person.tenantId().toString());
        assertThat(event.get("actor").asText()).isEqualTo(person.userId().toString());
        assertThat(event.get("targetRef").asText()).isEqualTo("user:" + person.userId());
        assertThat(event.get("details")).isEqualTo(json.createObjectNode().put("fields", "fullName,email,country"));
        assertThat(answersOf(key)).containsExactly("204:");
        // NFR10.4: a change is not a registration completed nor refused.
        assertThat(registrationMetrics()).isEqualTo(metrics);
    }

    @Test
    void whoMovesToBrazilGivesTheCpfInTheSameChange() {
        TestAccounts.Seeded abroad = registered(TestRegistrations.portugal());

        assertThat(fieldsOf(change(abroad, input(NEW_NAME, NEW_EMAIL, "BR", null), 1)))
                .containsExactly("cpf");
        assertThat(change(abroad, input(NEW_NAME, NEW_EMAIL, "BR", TestCpfs.punctuated(8002)), 1))
                .isInstanceOf(Result.Saved.class);

        assertThat(view(abroad).cpfMasked())
                .contains("***." + TestCpfs.punctuated(8002).substring(4, 11) + "-**");
        assertThat(events(abroad, AuditActions.REGISTRATION_CHANGED))
                .singleElement()
                .satisfies(event -> assertThat(event).contains("fullName,email,country,cpf"));
        assertThat(rowsWithTheCpf(8002)).isEmpty();
    }

    /** NFR8.1: whatever write fails, the registration is the one of before and the key is free. */
    @Test
    void aFailureOfAnyWriteLeavesTheRegistrationAsItWas() {
        IllegalStateException injected = new IllegalStateException("injected");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(target(keys)).tryClaim(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(registrations)).update(any(), any(), anyInt(), any(), any(), any()),
                () -> doThrow(injected).when(target(audit)).publish(argThat(event -> event != null)),
                () -> doThrow(injected).when(target(keys)).complete(any(), any(), anyInt(), any(), any()));
        RegistrationView before = view(person);
        UUID key = UUID.randomUUID();
        for (int i = 0; i < failures.size(); i++) {
            failures.get(i).run();

            assertThatThrownBy(() -> change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 1, key))
                    .as("write %d", i)
                    .isSameAs(injected);

            restore();
            assertThat(view(person)).as("write %d", i).isEqualTo(before);
            assertThat(events(person, AuditActions.REGISTRATION_CHANGED)).isEmpty();
            assertThat(answersOf(key)).isEmpty();
        }
        assertThat(change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 1, key))
                .isInstanceOf(Result.Saved.class);
    }

    /** BR1.3: the version comes before the fields, so nobody corrects a field over data they are not seeing. */
    @Test
    void aStaleVersionChangesNothing() {
        RegistrationView before = view(person);

        assertThat(change(person, input("", "", "ZZ", null), 2)).isInstanceOf(Result.Stale.class);
        assertThat(change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 0)).isInstanceOf(Result.Stale.class);

        assertThat(view(person)).isEqualTo(before);
        assertNoEvent(person);
    }

    /** NFR8.2: two tabs over the same version: one is saved and the other is told to look again. */
    @Test
    void ofTwoChangesOverTheSameVersionOneIsSaved() {
        for (int version = 1; version <= 5; version++) {
            int seen = version;
            String suffix = "N" + version;
            clock.advance(Duration.ofHours(1));

            List<Concurrently.Outcome<Result>> outcomes = Concurrently.run(
                    () -> change(person, input(NEW_NAME + " A" + suffix, NEW_EMAIL, "BR", null), seen),
                    () -> change(person, input(NEW_NAME + " B" + suffix, NEW_EMAIL, "BR", null), seen));

            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            assertThat(outcomes.stream()
                            .map(outcome -> outcome.value().getClass().getSimpleName()))
                    .containsExactlyInAnyOrder("Saved", "Stale");
            assertThat(view(person).version()).isEqualTo(version + 1);
        }
    }

    /** BR1.5, NFR1.3: only the event is written; the account, its standing and the other account stay. */
    @Test
    void theCpfOfAnotherAccountIsRefusedWithOnlyTheEvent() throws Exception {
        TestAccounts.Seeded abroad = registered(TestRegistrations.portugal());
        RegistrationView before = view(abroad);
        RegistrationView owner = view(person);
        List<Double> metrics = registrationMetrics();
        UUID key = UUID.randomUUID();

        assertThat(change(abroad, input(NEW_NAME, NEW_EMAIL, "BR", TestCpfs.number(8001)), 1, key))
                .isInstanceOf(Result.CpfInUse.class);

        assertThat(view(abroad)).isEqualTo(before);
        assertThat(view(person)).isEqualTo(owner);
        assertThat(standingOf(abroad)).isEqualTo(AccountStanding.ACTIVE);
        assertThat(jdbc.sql("select count(*) from registration_refusal where user_id = :u")
                        .param("u", abroad.userId())
                        .query(Long.class)
                        .single())
                .isZero();
        JsonNode event = json.readTree(
                events(abroad, AuditActions.REGISTRATION_CHANGE_REFUSED).getFirst());
        assertThat(event.get("details")).isEqualTo(json.createObjectNode().put("reason", "CPF_IN_USE"));
        assertThat(events(abroad, AuditActions.REGISTRATION_CHANGED)).isEmpty();
        assertThat(answersOf(key)).isEmpty();
        assertThat(registrationMetrics()).isEqualTo(metrics);
        // The same key works with a CPF of nobody.
        assertThat(change(abroad, input(NEW_NAME, NEW_EMAIL, "BR", TestCpfs.number(8003)), 1, key))
                .isInstanceOf(Result.Saved.class);
    }

    /**
     * NFR8.3: the other account writes the same CPF at the same instant, after this one looked and before it wrote. The
     * index decides, the error of the database stays inside the savepoint and the key is released.
     */
    @Test
    void theIndexDecidesTheRaceAndTheTransactionIsStillUsable() {
        TestAccounts.Seeded abroad = registered(TestRegistrations.portugal());
        TestAccounts.Seeded faster = registered(TestRegistrations.portugal());
        String mark = markOf(8004);
        UUID key = UUID.randomUUID();
        CompletableFuture<Result> slower;
        try (HeldAccount other = HeldAccount.nothingYet(transactionManager, jdbc)) {
            other.run(() -> jdbc.sql("update user_registration set country = 'BR', cpf_encrypted = '\\x00',"
                            + " cpf_key_version = 1, cpf_fingerprint = :mark where user_id = :u")
                    .param("mark", mark)
                    .param("u", faster.userId())
                    .update());
            slower = CompletableFuture.supplyAsync(
                    () -> change(abroad, input(NEW_NAME, NEW_EMAIL, "BR", TestCpfs.number(8004)), 1, key));
            other.awaitAWaiter();
        }

        assertThat(slower.join()).isInstanceOf(Result.CpfInUse.class);
        assertThat(view(abroad).version()).isEqualTo(1);
        assertThat(events(abroad, AuditActions.REGISTRATION_CHANGE_REFUSED)).hasSize(1);
        assertThat(answersOf(key)).isEmpty();
    }

    /** Any other refusal of the database is a failure, never "the CPF is in use", and says only its state. */
    @Test
    void anotherConstraintIsAFailureWithoutAValue() {
        connect(OWNER)
                .sql("alter table user_registration add constraint synthetic_ck check (full_name <> 'Pessoa Proibida')")
                .update();
        try {
            assertThatThrownBy(() -> change(person, input("Pessoa Proibida", NEW_EMAIL, "BR", null), 1))
                    .isInstanceOf(RegistrationStorageException.class)
                    .hasMessage("The registration storage failed (SQLState 23514)")
                    .hasNoCause();
        } finally {
            connect(OWNER)
                    .sql("alter table user_registration drop constraint synthetic_ck")
                    .update();
        }
        assertNoEvent(person);
    }

    /** BR1.5: when the event cannot be written, the failure leaves and nobody is told a reason. */
    @Test
    void aFailureOfTheSecondTransactionIsAFailure() {
        TestAccounts.Seeded abroad = registered(TestRegistrations.portugal());
        IllegalStateException injected = new IllegalStateException("injected");
        doThrow(injected).when(target(audit)).publish(argThat(event -> event != null));

        assertThatThrownBy(() -> change(abroad, input(NEW_NAME, NEW_EMAIL, "BR", TestCpfs.number(8001)), 1))
                .isSameAs(injected);

        restore();
        assertNoEvent(abroad);
        assertThat(view(abroad).version()).isEqualTo(1);
    }

    /** NFR8.9, NFR2.1: the repetition answers before the version is looked at, and only a keyed mark is stored. */
    @Test
    void theSameKeyAnswersTheSameEvenAfterTheVersionMoved() {
        UUID key = UUID.randomUUID();
        RegistrationInput input = input(NEW_NAME, NEW_EMAIL, "BR", null);
        change(person, input, 1, key);
        for (int i = 0; i < 6; i++) {
            assertThat(change(person, input, 1, key)).as("repetition %d", i).isInstanceOf(Result.Saved.class);
        }

        assertThat(view(person).version()).isEqualTo(2);
        assertThat(events(person, AuditActions.REGISTRATION_CHANGED)).hasSize(1);
        assertThatThrownBy(() -> change(person, input("Outra Pessoa", NEW_EMAIL, "BR", null), 1, key))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT));
        assertThat(jdbc.sql("select request_digest from idempotency_record where idempotency_key = :key")
                        .param("key", key)
                        .query(String.class)
                        .single())
                .isEqualTo(digest(input, 1))
                .isNotEqualTo(com.memetrade.identity.domain.idempotency.RequestDigest.ofJson(body(input, 1)));
    }

    /** BR2.2: right, with nothing new, is right; and there is nothing to write. */
    @Test
    void savingWithoutAChangeWritesNoVersionAndNoEvent() {
        RegistrationView before = view(person);
        UUID key = UUID.randomUUID();

        assertThat(change(
                        person,
                        input(" " + TestRegistrations.FULL_NAME + " ", " CONVITE@example.test", "BR", " "),
                        1,
                        key))
                .isInstanceOf(Result.Saved.class);

        assertThat(view(person)).isEqualTo(before);
        assertNoEvent(person);
        assertThat(answersOf(key)).containsExactly("204:");
    }

    /** BR1.7, NFR6.1: the five of the hour are shared with the completion of the registration. */
    @Test
    void theSixthAttemptOfTheHourWaitsCountingTheCompletion() {
        TestAccounts.Seeded late = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        assertThat(completion.complete(new RegistrationCompletion.Submission(
                        principal(late),
                        TestRegistrations.portugal(),
                        new IdempotencyKey(UUID.randomUUID()),
                        "d".repeat(64),
                        "corr")))
                .isInstanceOf(RegistrationCompletion.Result.Completed.class);
        // What is wrong in the fields or stale is not an attempt.
        change(late, input("", NEW_EMAIL, "PT", null), 1);
        change(late, input(NEW_NAME, NEW_EMAIL, "PT", null), 9);
        for (int attempt = 0; attempt < 4; attempt++) {
            assertThat(change(late, input(NEW_NAME, NEW_EMAIL, "BR", TestCpfs.number(8001)), 1))
                    .isInstanceOf(Result.CpfInUse.class);
        }
        UUID key = UUID.randomUUID();

        assertThat(change(late, input(NEW_NAME, NEW_EMAIL, "PT", null), 1, key))
                .isEqualTo(new Result.Limited(Duration.ofHours(1)));

        assertThat(view(late).version()).isEqualTo(1);
        assertThat(answersOf(key)).isEmpty();
        clock.advance(Duration.ofHours(1));
        assertThat(change(late, input(NEW_NAME, NEW_EMAIL, "PT", null), 1, key)).isInstanceOf(Result.Saved.class);
    }

    /** NFR8.4: a deletion holds the account first; the change waits and writes nothing after it. */
    @Test
    void anAccountDeletedMeanwhileIsNotFound() {
        CompletableFuture<Result> change;
        try (HeldAccount deletion = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            change = CompletableFuture.supplyAsync(() -> change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 1));
            deletion.awaitAWaiter();
            deletion.run(() -> {
                TestAccounts.setUserStatus(jdbc, person.userId(), "DISABLED");
                jdbc.sql("delete from user_registration where user_id = :u")
                        .param("u", person.userId())
                        .update();
            });
        }

        assertThat(change.join()).isInstanceOf(Result.NotFound.class);
        assertThat(reading.find(person.tenantId(), person.userId())).isEmpty();
        assertNoEvent(person);
    }

    /** NFR8.5: more than two seconds behind another transaction is a failure to repeat, and nothing changed. */
    @Test
    void whoWaitsTooLongFailsAndChangesNothing() {
        RegistrationView before = view(person);
        try (HeldAccount held = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            assertThatThrownBy(() -> change(person, input(NEW_NAME, NEW_EMAIL, "BR", null), 1))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
        }
        assertThat(view(person)).isEqualTo(before);
    }

    @Test
    void withoutARegistrationOrFromAnotherTenantItIsNotFound() {
        TestAccounts.Seeded pending = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        assertThat(change(pending, input(NEW_NAME, NEW_EMAIL, "PT", null), 1)).isInstanceOf(Result.NotFound.class);

        TestAccounts.Seeded stranger = new TestAccounts.Seeded(pending.tenantId(), person.userId(), "x");
        assertThat(change(stranger, input(NEW_NAME, NEW_EMAIL, "PT", null), 1)).isInstanceOf(Result.NotFound.class);
        assertThat(view(person).version()).isEqualTo(1);
    }

    /** NFR5.1: the standing never moves, and who only points to the account, as a withdrawal does, never waits. */
    @Test
    void theStandingStaysAndAWithdrawalDoesNotWaitForTheChange() {
        try (HeldAccount changing = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            changing.run(() -> jdbc.sql("update user_registration set version = version where user_id = :u")
                    .param("u", person.userId())
                    .update());
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                jdbc.sql("set local lock_timeout = '200ms'").update();
                jdbc.sql("insert into bot_wallet_account (bot_wallet_id, tenant_id, user_id, public_address,"
                                + " main_wallet_address, network, status, deposit_cursor, policy_reset_required,"
                                + " created_at) values (:id, :t, :u, :a, :m, 'LOCALNET', 'ACTIVE', null, false, now())")
                        .param("id", UUID.randomUUID())
                        .param("t", person.tenantId())
                        .param("u", person.userId())
                        .param("a", SyntheticIds.mint())
                        .param("m", SyntheticIds.mint())
                        .update();
            });
        }
        change(person, input(NEW_NAME, NEW_EMAIL, "PT", null), 1);
        assertThat(standingOf(person)).isEqualTo(AccountStanding.ACTIVE);
    }

    /** NFR7.4: after the warm-up and by the best of three rounds, 20 at a time and 100 measures or more. */
    @Test
    @SuppressWarnings("unchecked")
    void twentyPeopleAtTheSameTimeStayUnderHalfASecond() {
        List<Double> rounds = new ArrayList<>();
        for (int round = 0; round < 4; round++) {
            List<Double> millis = new ArrayList<>();
            List<TestAccounts.Seeded> people = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                people.add(registered(TestRegistrations.portugal()));
            }
            for (int version = 1; version <= 5; version++) {
                int seen = version;
                Callable<Double>[] calls = new Callable[people.size()];
                for (int i = 0; i < calls.length; i++) {
                    TestAccounts.Seeded one = people.get(i);
                    calls[i] = () -> {
                        long started = System.nanoTime();
                        assertThat(change(one, input(NEW_NAME + " v" + seen, NEW_EMAIL, "PT", null), seen))
                                .isInstanceOf(Result.Saved.class);
                        return (System.nanoTime() - started) / 1_000_000.0;
                    };
                }
                List<Concurrently.Outcome<Double>> outcomes = Concurrently.run(calls);
                assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
                outcomes.forEach(outcome -> millis.add(outcome.value()));
            }
            millis.sort(null);
            if (round > 0) {
                rounds.add(millis.get((int) Math.ceil(millis.size() * 0.95) - 1));
            }
        }
        assertThat(rounds.stream().mapToDouble(Double::doubleValue).min().orElseThrow())
                .as("p95 in ms of each round: %s", rounds)
                .isLessThanOrEqualTo(500.0);
    }

    // ----- helpers -----

    private Result change(TestAccounts.Seeded who, RegistrationInput input, int version) {
        return change(who, input, version, UUID.randomUUID());
    }

    private Result change(TestAccounts.Seeded who, RegistrationInput input, int version, UUID key) {
        Submission submission = new Submission(
                principal(who),
                input,
                version,
                new IdempotencyKey(key),
                digest(input, version),
                "corr-" + who.userId());
        assertThat(submission.toString()).doesNotContain(NEW_NAME, NEW_EMAIL);
        return changes.change(submission);
    }

    private static Principal principal(TestAccounts.Seeded who) {
        return new Principal(who.tenantId(), who.userId(), Role.BETA_USER);
    }

    private static RegistrationInput input(String name, String email, String country, String cpf) {
        return new RegistrationInput(name, email, country, null, cpf);
    }

    private String digest(RegistrationInput input, int version) {
        return digests.ofJson(body(input, version));
    }

    private byte[] body(RegistrationInput input, int version) {
        return TestRegistrations.json(json, input)
                .put("version", version)
                .toString()
                .getBytes(StandardCharsets.UTF_8);
    }

    private TestAccounts.Seeded registered(RegistrationInput input) {
        TestAccounts.Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> assertThat(
                        creation.create(account.tenantId(), account.userId(), input, Optional.empty()))
                .isInstanceOf(RegistrationService.Creation.Created.class));
        return account;
    }

    /** The mark of a CPF, taken from an account that then leaves. */
    private String markOf(int cpf) {
        TestAccounts.Seeded lender = registered(TestRegistrations.brazil(cpf));
        String mark = jdbc.sql("select cpf_fingerprint from user_registration where user_id = :u")
                .param("u", lender.userId())
                .query(String.class)
                .single();
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", lender.userId())
                .update();
        return mark;
    }

    private RegistrationView view(TestAccounts.Seeded who) {
        return reading.find(who.tenantId(), who.userId()).orElseThrow();
    }

    private AccountStanding standingOf(TestAccounts.Seeded who) {
        return standings.standing(who.tenantId(), who.userId());
    }

    private static List<String> fieldsOf(Result result) {
        return ((Result.Invalid) result)
                .fields().stream().map(FieldProblem::field).toList();
    }

    private void assertNoEvent(TestAccounts.Seeded who) {
        assertThat(events(who, AuditActions.REGISTRATION_CHANGED)).isEmpty();
        assertThat(events(who, AuditActions.REGISTRATION_CHANGE_REFUSED)).isEmpty();
    }

    private List<String> events(TestAccounts.Seeded who, String action) {
        return OutboxEvents.payloads(jdbc, action).stream()
                .filter(payload -> payload.contains(who.userId().toString()))
                .toList();
    }

    /** "status:body" of the answer kept under the key. */
    private List<String> answersOf(UUID key) {
        return jdbc.sql("select response_status || ':' || coalesce(response_body::text, '') from idempotency_record"
                        + " where idempotency_key = :key")
                .param("key", key)
                .query(String.class)
                .list();
    }

    private List<Double> registrationMetrics() {
        return List.of("memetrade.registrations.completed", "memetrade.registrations.refused").stream()
                .flatMap(name -> meters.get(name).counters().stream())
                .map(counter -> counter.count())
                .toList();
    }

    /** NFR1.1: in no column of any table, as text. */
    private List<String> rowsWithTheCpf(int number) {
        JdbcClient owner = connect(OWNER);
        return owner
                .sql("select tablename from pg_tables where schemaname = 'public'")
                .query(String.class)
                .list()
                .stream()
                .filter(table -> List.of(TestCpfs.number(number), TestCpfs.punctuated(number)).stream()
                        .anyMatch(value -> owner.sql("select exists (select 1 from \"" + table
                                        + "\" t where position(:v in t::text) > 0)")
                                .param("v", value)
                                .query(Boolean.class)
                                .single()))
                .toList();
    }

    private static <T> T target(T spy) {
        return AopTestUtils.getUltimateTargetObject(spy);
    }
}
