package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.administration.application.CorrectRegistration;
import com.memetrade.administration.domain.ActionReasonStorageException;
import com.memetrade.administration.domain.ActionReasonStore;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.identity.api.RegistrationCorrections.Correction;
import com.memetrade.identity.api.RegistrationCorrections.Outcome;
import com.memetrade.identity.api.RegistrationCorrections.Refusal;
import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.change.RegistrationChange;
import com.memetrade.identity.domain.idempotency.IdempotencyStore;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.registration.RegistrationStore;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U6, Step 6, written before the code (BR1.3, BR2.1 to BR2.3, BR3.1 to BR3.5; NFR2.4, NFR4.1,
 * NFR4.5, NFR8.1, NFR8.2, NFR10.1; RD-2): an administrator corrects the registration of a person, on PostgreSQL.
 */
class RegistrationCorrectionIT extends AbstractPostgresIT {

    private static final String NEW_NAME = "Pessoa de Teste Corrigida";
    private static final String NEW_EMAIL = "corrigida@example.test";
    private static final String REASON = "The person wrote to the support";

    @MockitoSpyBean
    private RegistrationStore registrations;

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @MockitoSpyBean
    private IdempotencyStore keys;

    @MockitoSpyBean
    private ActionReasonStore reasons;

    @Autowired
    private CorrectRegistration corrections;

    @Autowired
    private RegistrationCorrections identity;

    @Autowired
    private RegistrationChange changes;

    @Autowired
    private RegistrationService creation;

    @Autowired
    private AccountStandings standings;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Principal admin;
    private TestAccounts.Seeded person;

    @BeforeEach
    void anAdministratorAndAPerson() {
        jdbc.sql("delete from user_registration").update();
        TestAccounts.Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :u")
                .param("u", account.userId())
                .update();
        admin = new Principal(account.tenantId(), account.userId(), Role.ADMIN);
        person = registered(TestRegistrations.brazil(8201));
    }

    @AfterEach
    void restore() {
        reset(registrations, audit, keys, reasons);
    }

    @Test
    void aCorrectionIsWrittenWithTheVersionTheEventTheReasonAndTheEmptyAnswer() throws Exception {
        UUID key = UUID.randomUUID();

        Outcome outcome = correct(
                person,
                new Correction(NEW_NAME, NEW_EMAIL, "PT", "1980-02-29", TestCpfs.number(8202), 1),
                "  " + REASON + " ",
                key);

        assertThat(outcome).isEqualTo(new Outcome.Corrected(person.tenantId()));
        RegistrationView after = view(person);
        assertThat(after.fullName()).isEqualTo(NEW_NAME);
        assertThat(after.email()).isEqualTo(NEW_EMAIL);
        assertThat(after.country()).isEqualTo("PT");
        assertThat(after.birthDate()).isEqualTo("1980-02-29");
        assertThat(after.cpfMasked())
                .contains("***." + TestCpfs.punctuated(8202).substring(4, 11) + "-**");
        assertThat(after.version()).isEqualTo(2);
        String written = events(person, AuditActions.REGISTRATION_CORRECTED).getFirst();
        JsonNode event = json.readTree(written);
        assertThat(event.get("actor").asText()).isEqualTo(admin.userId().toString());
        assertThat(event.get("targetRef").asText()).isEqualTo("user:" + person.userId());
        assertThat(event.get("details"))
                .isEqualTo(json.createObjectNode().put("fields", "fullName,email,country,birthDate,cpf"));
        assertThat(written).doesNotContain(REASON, NEW_NAME, NEW_EMAIL, "1980");
        assertThat(reasonsOf(person))
                .containsExactly(person.tenantId() + "|REGISTRATION_CORRECTED|" + REASON + "|" + admin.userId());
        assertThat(answersOf(key)).containsExactly("204:");
        assertThat(standings.standing(person.tenantId(), person.userId())).isEqualTo(AccountStanding.ACTIVE);
    }

    /** NFR8.1: a failure of the reason too leaves everything as it was, with the key free. */
    @Test
    void aFailureOfAnyWriteUndoesEverything() {
        IllegalStateException injected = new IllegalStateException("injected");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(target(keys)).tryClaim(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(registrations)).update(any(), any(), anyInt(), any(), any(), any()),
                () -> doThrow(injected).when(target(audit)).publish(argThat(event -> event != null)),
                () -> doThrow(injected).when(target(reasons)).record(any()),
                () -> doThrow(injected).when(target(keys)).complete(any(), any(), anyInt(), any(), any()));
        RegistrationView before = view(person);
        UUID key = UUID.randomUUID();
        for (int i = 0; i < failures.size(); i++) {
            failures.get(i).run();

            assertThatThrownBy(() -> correct(person, renamed(1), REASON, key))
                    .as("write %d", i)
                    .isSameAs(injected);

            restore();
            assertThat(view(person)).as("write %d", i).isEqualTo(before);
            assertNothingWritten(person);
            assertThat(answersOf(key)).isEmpty();
        }
        assertThat(correct(person, renamed(1), REASON, key)).isInstanceOf(Outcome.Corrected.class);
    }

    /** SD-8: PostgreSQL puts the whole row in the message of a constraint; the reason never follows it. */
    @Test
    void aFailureOfTheDatabaseNeverCarriesTheReason() {
        connect(OWNER)
                .sql("alter table admin_action_reason add constraint synthetic_ck check (reason <> 'forbidden reason')")
                .update();
        try {
            assertThatThrownBy(() -> correct(person, renamed(1), "forbidden reason"))
                    .isInstanceOf(ActionReasonStorageException.class)
                    .hasMessage("The storage of the reasons failed (SQLState 23514)")
                    .hasNoCause();
        } finally {
            connect(OWNER)
                    .sql("alter table admin_action_reason drop constraint synthetic_ck")
                    .update();
        }
        assertThat(view(person).version()).isEqualTo(1);
    }

    /** BR2.2: right, with nothing new, is right, and no reason is kept for nothing. */
    @Test
    void savingWithoutAChangeWritesNoVersionNoEventAndNoReason() {
        RegistrationView before = view(person);
        UUID key = UUID.randomUUID();

        assertThat(correct(person, same(person, TestCpfs.punctuated(8201)), REASON, key))
                .isInstanceOf(Outcome.NothingChanged.class);

        assertThat(view(person)).isEqualTo(before);
        assertNothingWritten(person);
        assertThat(answersOf(key)).containsExactly("204:");
    }

    /** BR2.2, FD-3: the same number over a value nobody can read is written again, and counts as a change. */
    @Test
    void theSameCpfIsWrittenAgainWhenTheStoredOneCannotBeRead() {
        jdbc.sql("update user_registration set cpf_encrypted = decode(repeat('ab', 40), 'hex') where user_id = :u")
                .param("u", person.userId())
                .update();
        assertThat(view(person).cpfMasked()).contains(CpfMasker.FULL_MASK);

        assertThat(correct(person, same(person, TestCpfs.number(8201)), REASON)).isInstanceOf(Outcome.Corrected.class);

        assertThat(view(person).cpfMasked())
                .contains("***." + TestCpfs.punctuated(8201).substring(4, 11) + "-**");
        assertThat(view(person).version()).isEqualTo(2);
        assertThat(events(person, AuditActions.REGISTRATION_CORRECTED))
                .singleElement()
                .satisfies(event -> assertThat(event).contains("\"fields\": \"cpf\""));
    }

    /** The version first, then every wrong field with the reason, then the age; nothing is written for any. */
    @Test
    void whatIsStaleOrWrongChangesNothing() {
        assertThat(correct(person, new Correction("", "", "ZZ", "", "1", 7), ""))
                .isEqualTo(new Outcome.Stale());

        assertThat(wrongFields(correct(person, new Correction("Só", "x", "ZZ", "2026-02-30", "1", 1), "  ")))
                .containsExactly("fullName", "email", "country", "birthDate", "cpf", "reason");
        assertThat(wrongFields(correct(person, renamed(1), "his CPF is " + TestCpfs.punctuated(8201))))
                .containsExactly("reason");
        // The age is told only when the rest is right.
        assertThat(wrongFields(correct(person, born("2015-01-01"), ""))).containsExactly("reason");

        assertThat(view(person).version()).isEqualTo(1);
        assertNothingWritten(person);
        assertThat(events(person, AuditActions.REGISTRATION_CORRECTION_REFUSED)).isEmpty();
    }

    @Test
    void aMinorAndTheCpfOfAnotherAccountAreRefusedWithOnlyTheEvent() throws Exception {
        registered(TestRegistrations.brazil(8203));
        UUID key = UUID.randomUUID();

        assertThat(correct(person, born("2015-01-01"), REASON, key)).isEqualTo(new Outcome.Refused(Refusal.UNDERAGE));
        assertThat(correct(
                        person,
                        new Correction(NEW_NAME, NEW_EMAIL, "BR", "1990-05-17", TestCpfs.number(8203), 1),
                        REASON,
                        key))
                .isEqualTo(new Outcome.Refused(Refusal.CPF_IN_USE));

        assertThat(view(person).version()).isEqualTo(1);
        assertNothingWritten(person);
        assertThat(answersOf(key)).isEmpty();
        List<String> reasonsTold = new ArrayList<>();
        for (String event : events(person, AuditActions.REGISTRATION_CORRECTION_REFUSED)) {
            assertThat(json.readTree(event).get("actor").asText())
                    .isEqualTo(admin.userId().toString());
            assertThat(json.readTree(event).get("details").size()).isEqualTo(1);
            reasonsTold.add(json.readTree(event).at("/details/reason").asText());
        }
        assertThat(reasonsTold).containsExactlyInAnyOrder("UNDERAGE", "CPF_IN_USE");
        assertThat(standings.standing(person.tenantId(), person.userId())).isEqualTo(AccountStanding.ACTIVE);
        assertThat(correct(person, renamed(1), REASON, key)).isInstanceOf(Outcome.Corrected.class);
    }

    @Test
    void aFailureToWriteTheRefusalIsAFailure() {
        IllegalStateException injected = new IllegalStateException("injected");
        doThrow(injected).when(target(audit)).publish(argThat(event -> event != null));

        assertThatThrownBy(() -> correct(person, born("2015-01-01"), REASON)).isSameAs(injected);
    }

    @Test
    void theSameKeyAnswersTheSameAndAnotherBodyIsRefused() {
        UUID key = UUID.randomUUID();
        correct(person, renamed(1), REASON, key);

        assertThat(correct(person, renamed(1), REASON, key)).isInstanceOf(Outcome.NothingChanged.class);
        assertThatThrownBy(() -> correct(person, renamed(1), "another reason", key))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT));

        assertThat(view(person).version()).isEqualTo(2);
        assertThat(reasonsOf(person)).hasSize(1);
    }

    /** BR3.1: the same answer, whatever the reason there is no registration to correct. */
    @Test
    void onlyAGuestInUseWithARegistrationIsFound() {
        TestAccounts.Seeded pending = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        TestAccounts.Seeded deleted = registered(TestRegistrations.brazil(8204));
        TestAccounts.setUserStatus(jdbc, deleted.userId(), "DISABLED");
        for (UUID target : List.of(pending.userId(), deleted.userId(), admin.userId(), UUID.randomUUID())) {
            assertThat(identity.read(target, admin)).isEmpty();
            assertThat(corrections.correct(command(target, renamed(1), REASON, UUID.randomUUID())))
                    .isEqualTo(new Outcome.NotFound());
        }
    }

    /** NFR4.1: the interface itself refuses, before it reads or claims anything. */
    @Test
    void anotherRoleIsRefusedByTheInterfaceItself() {
        Principal guest = new Principal(person.tenantId(), person.userId(), Role.BETA_USER);

        for (Runnable call : List.<Runnable>of(
                () -> identity.read(person.userId(), guest),
                () -> inATransaction(() -> identity.correct(person.userId(), renamed(1), List.of(), guest, "corr")),
                () -> inATransaction(() -> identity.recordRefusal(person.userId(), Refusal.UNDERAGE, guest, "corr")))) {
            assertThatThrownBy(call::run)
                    .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                            .isEqualTo(ErrorCode.FORBIDDEN_ROLE));
        }
        assertThat(view(person).version()).isEqualTo(1);
        assertNothingWritten(person);
    }

    /** NFR8.2: the person and the administrator over the same version: one is written, the other looks again. */
    @Test
    void ofThePersonAndTheAdministratorAtTheSameTimeOneIsSaved() {
        for (int version = 1; version <= 5; version++) {
            int seen = version;
            clock.advance(Duration.ofHours(1));

            List<Concurrently.Outcome<String>> outcomes = Concurrently.run(
                    () -> correct(
                                    person,
                                    new Correction(NEW_NAME + " A" + seen, NEW_EMAIL, "BR", "1990-05-17", null, seen),
                                    REASON)
                            .getClass()
                            .getSimpleName(),
                    () -> changes.change(new RegistrationChange.Submission(
                                    new Principal(person.tenantId(), person.userId(), Role.BETA_USER),
                                    new RegistrationInput(NEW_NAME + " P" + seen, NEW_EMAIL, "BR", null, null),
                                    seen,
                                    new IdempotencyKey(UUID.randomUUID()),
                                    "d".repeat(64),
                                    "corr"))
                            .getClass()
                            .getSimpleName());

            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            assertThat(outcomes.stream().map(Concurrently.Outcome::value))
                    .contains("Stale")
                    .containsAnyOf("Corrected", "Saved");
            assertThat(view(person).version()).isEqualTo(version + 1);
        }
    }

    /** NFR8.4: the deletion holds the account first; the correction finds nobody and leaves no reason behind. */
    @Test
    void anAccountDeletedMeanwhileIsNotFound() {
        CompletableFuture<Outcome> correction;
        try (HeldAccount deletion = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            correction = CompletableFuture.supplyAsync(() -> correct(person, renamed(1), REASON));
            deletion.awaitAWaiter();
            deletion.run(() -> {
                TestAccounts.setUserStatus(jdbc, person.userId(), "DISABLED");
                jdbc.sql("delete from user_registration where user_id = :u")
                        .param("u", person.userId())
                        .update();
            });
        }
        assertThat(correction.join()).isEqualTo(new Outcome.NotFound());
        assertNothingWritten(person);
    }

    /** NFR7.4: after the warm-up and by the best of three rounds, 20 at a time. */
    @Test
    @SuppressWarnings("unchecked")
    void twentyCorrectionsAtTheSameTimeStayUnderHalfASecond() {
        List<Double> rounds = new ArrayList<>();
        for (int round = 0; round < 4; round++) {
            List<Double> millis = new ArrayList<>();
            for (int batch = 0; batch < 5; batch++) {
                Callable<Double>[] calls = new Callable[20];
                for (int i = 0; i < calls.length; i++) {
                    TestAccounts.Seeded one = registered(TestRegistrations.portugal());
                    calls[i] = () -> {
                        long started = System.nanoTime();
                        assertThat(correct(
                                        one, new Correction(NEW_NAME, NEW_EMAIL, "PT", "1990-05-17", null, 1), REASON))
                                .isInstanceOf(Outcome.Corrected.class);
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

    @Test
    void theNewTypesNeverShowAValue() {
        Correction correction = new Correction(NEW_NAME, NEW_EMAIL, "BR", "1980-02-29", TestCpfs.number(8201), 1);
        assertThat(correction + " " + command(person.userId(), correction, REASON, UUID.randomUUID()))
                .doesNotContain(NEW_NAME, NEW_EMAIL, "1980", TestCpfs.number(8201), REASON);
    }

    // ----- helpers -----

    private void inATransaction(Runnable work) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> work.run());
    }

    private static Correction renamed(int version) {
        return new Correction(NEW_NAME, NEW_EMAIL, "BR", "1990-05-17", null, version);
    }

    private static Correction born(String birthDate) {
        return new Correction(NEW_NAME, NEW_EMAIL, "BR", birthDate, null, 1);
    }

    private Correction same(TestAccounts.Seeded who, String cpf) {
        RegistrationView now = view(who);
        return new Correction(
                now.fullName(), now.email(), now.country(), now.birthDate().toString(), cpf, now.version());
    }

    private Outcome correct(TestAccounts.Seeded who, Correction correction, String reason) {
        return correct(who, correction, reason, UUID.randomUUID());
    }

    private Outcome correct(TestAccounts.Seeded who, Correction correction, String reason, UUID key) {
        return corrections.correct(command(who.userId(), correction, reason, key));
    }

    private CorrectRegistration.Command command(UUID who, Correction correction, String reason, UUID key) {
        return new CorrectRegistration.Command(
                admin,
                who,
                correction,
                reason,
                new IdempotencyKey(key),
                identity.digestOf(("{\"r\":\"" + reason + "\",\"n\":\"" + correction.fullName() + "\"}").getBytes()),
                "corr");
    }

    private static List<String> wrongFields(Outcome outcome) {
        return ((Outcome.Invalid) outcome)
                .fields().stream()
                        .map(RegistrationCorrections.WrongField::field)
                        .toList();
    }

    private TestAccounts.Seeded registered(RegistrationInput input) {
        TestAccounts.Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> assertThat(
                        creation.create(account.tenantId(), account.userId(), input, Optional.empty()))
                .isInstanceOf(RegistrationService.Creation.Created.class));
        return account;
    }

    private RegistrationView view(TestAccounts.Seeded who) {
        return identity.read(who.userId(), admin).orElseThrow();
    }

    private void assertNothingWritten(TestAccounts.Seeded who) {
        assertThat(events(who, AuditActions.REGISTRATION_CORRECTED)).isEmpty();
        assertThat(reasonsOf(who)).isEmpty();
    }

    private List<String> reasonsOf(TestAccounts.Seeded who) {
        return jdbc.sql("select tenant_id || '|' || action || '|' || reason || '|' || admin_id from admin_action_reason"
                        + " where user_id = :u")
                .param("u", who.userId())
                .query(String.class)
                .list();
    }

    private List<String> events(TestAccounts.Seeded who, String action) {
        return OutboxEvents.payloads(jdbc, action).stream()
                .filter(payload -> payload.contains(who.userId().toString()))
                .toList();
    }

    private List<String> answersOf(UUID key) {
        return jdbc.sql("select response_status || ':' || coalesce(response_body::text, '') from idempotency_record"
                        + " where idempotency_key = :key")
                .param("key", key)
                .query(String.class)
                .list();
    }

    private static <T> T target(T spy) {
        return AopTestUtils.getUltimateTargetObject(spy);
    }
}
