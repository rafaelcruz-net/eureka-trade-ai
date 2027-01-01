package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.memetrade.administration.application.ChangeAccountBlock;
import com.memetrade.administration.application.CorrectRegistration;
import com.memetrade.audit.infra.AuditOutboxRelay;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.identity.domain.change.RegistrationChange;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.privacy.domain.anonymization.AnonymizationResult;
import com.memetrade.privacy.domain.anonymization.AnonymizationService;
import com.memetrade.privacy.domain.request.ErasedText;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.TestWallet;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;

/**
 * 261229-cadastro-usuario U1, Step 12, written before the code (BR5.3 to BR5.5; FR8.1, FR8.2; SD-9): the deletion of an
 * account leaves no value of its registration anywhere, nor the free texts of its requests, and the repetition cleans
 * what an earlier version of the API left. A failure in the middle is covered by {@link AnonymizationRollbackIT}.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=true")
class RegistrationErasureIT extends AbstractAnonymizationIT {

    private static final AtomicInteger PEOPLE = new AtomicInteger(4000);

    @Autowired
    private RegistrationService registrations;

    @Autowired
    private AuditOutboxRelay relay;

    @Autowired
    private RegistrationChange changes;

    @Autowired
    private CorrectRegistration corrections;

    @Autowired
    private ChangeAccountBlock accountBlock;

    /** What an invented person typed; each value exists only for one test. */
    private record Typed(String name, String email, String birthDate, String cpf) {
        static Typed next() {
            int n = PEOPLE.incrementAndGet();
            return new Typed(
                    "Pessoa de Teste N" + n,
                    "pessoa" + n + "@example.test",
                    "1951-03-" + (10 + n % 18),
                    TestCpfs.number(n));
        }

        RegistrationInput input() {
            return new RegistrationInput(name, email, "BR", birthDate, cpf);
        }

        String masked() {
            return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
        }

        String text() {
            return "Sou " + name + ", " + email + ", CPF " + masked() + " (" + cpf + "), de " + birthDate + ".";
        }
    }

    @Test
    void afterTheDeletionNoTableHasAValueOfThePerson() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        Typed typed = register(person);
        seedUsedInvite(person, typed.email());
        seedRequest(
                person, "ACCESS", "ACCOUNT", "DONE", typed.text(), "Resposta para " + typed.text(), null, null, false);
        seedRequest(person, "OTHER", "EMAIL", "REFUSED", typed.text(), null, typed.text(), typed.email(), true);
        Map<String, Object> stored = registrationRow(person);
        Map<String, String> values = new LinkedHashMap<>();
        values.put("name", typed.name());
        values.put("email", typed.email());
        values.put("cpf", typed.cpf());
        values.put("masked cpf", typed.masked());
        values.put("birth date", typed.birthDate());
        values.put("fingerprint", (String) stored.get("cpf_fingerprint"));
        values.put("encrypted cpf", HexFormat.of().formatHex((byte[]) stored.get("cpf_encrypted")));
        assertThat(placesHolding(values))
                .as("the scan finds the values before the deletion")
                .contains(
                        "user_registration.full_name: name",
                        "user_registration.email: email",
                        "user_registration.birth_date: birth date",
                        "user_registration.cpf_fingerprint: fingerprint",
                        "user_registration.cpf_encrypted: encrypted cpf",
                        "invite.email: email",
                        "data_subject_request.details: cpf",
                        "data_subject_request.contact: email");

        anonymize(deletion);
        while (relay.relayBatch() > 0) {
            // deliver every pending event to the trail
        }

        assertThat(placesHolding(values)).isEmpty();
        assertThat(registrations(person)).isZero();
    }

    @Test
    void theTextsOfEveryRequestBecomeTheFixedPhraseAndTheRestStays() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        UUID done = seedRequest(person, "ACCESS", "ACCOUNT", "DONE", "Pedido", "Resposta", null, null, false);
        UUID refused = seedRequest(person, "OTHER", "ACCOUNT", "REFUSED", "Pedido", null, "Motivo", null, false);
        UUID open = seedRequest(person, "CORRECTION", "ACCOUNT", "RECEIVED", "Pedido", null, null, null, false);
        Map<UUID, Map<String, Object>> before = Map.of(done, facts(done), refused, facts(refused), open, facts(open));

        anonymize(deletion);

        assertThat(texts(done)).isEqualTo(new Texts(ErasedText.PHRASE, ErasedText.PHRASE, null, null));
        assertThat(texts(refused)).isEqualTo(new Texts(ErasedText.PHRASE, null, ErasedText.PHRASE, null));
        assertThat(texts(open)).isEqualTo(new Texts(ErasedText.PHRASE, null, null, null));
        before.forEach((request, facts) -> assertThat(facts(request)).isEqualTo(facts));
        assertThat(texts(UUID.fromString(deletion.requestId())))
                .as("the standard reply of the deletion itself stays")
                .isEqualTo(new Texts(ErasedText.PHRASE, AnonymizationService.DELETION_RESPONSE, null, null));
    }

    @Test
    void theContactLeavesAtOnceWhenTheReplyWasSentAndOtherwiseWhenItIsMarked() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        UUID sent =
                seedRequest(person, "OTHER", "EMAIL", "DONE", "Pedido", "Resposta", null, "enviado@example.test", true);
        UUID waiting = seedRequest(
                person, "ACCESS", "EMAIL", "DONE", "Pedido", "Resposta", null, "pendente@example.test", false);

        anonymize(deletion);

        assertThat(texts(sent).contact()).isEqualTo(ErasedText.PHRASE);
        assertThat(texts(waiting).contact()).isEqualTo("pendente@example.test");

        body(calls.replySent(sessionOf(deletion.admin()).bearer(), waiting.toString()), 200);

        assertThat(texts(waiting).contact()).isEqualTo(ErasedText.PHRASE);
        assertThat(facts(waiting).get("reply_sent_at")).isNotNull();
    }

    @Test
    void theContactOfAnAccountThatWasNotDeletedStaysAfterTheReply() throws Exception {
        WalletGuest guest = newWalletGuest();
        UUID request = seedRequest(
                guest.principal(), "OTHER", "EMAIL", "DONE", "Pedido", "Resposta", null, "ativo@example.test", false);

        body(calls.replySent(adminBearer(), request.toString()), 200);

        assertThat(texts(request)).isEqualTo(new Texts("Pedido", "Resposta", null, "ativo@example.test"));
    }

    @Test
    void aTextWrittenAfterTheDeletionIsStoredAsTheFixedPhrase() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        UUID answered = seedRequest(person, "OTHER", "ACCOUNT", "IN_PROGRESS", "Pedido", null, null, null, false);
        UUID refused = seedRequest(person, "CORRECTION", "ACCOUNT", "IN_PROGRESS", "Pedido", null, null, null, false);
        UUID silent = seedRequest(person, "ACCESS", "ACCOUNT", "IN_PROGRESS", "Pedido", null, null, null, false);
        anonymize(deletion);
        String admin = sessionOf(deletion.admin()).bearer();

        body(calls.transition(admin, answered.toString(), "DONE", "Cara Pessoa de Teste", null, false), 200);
        body(calls.transition(admin, refused.toString(), "REFUSED", null, "Pessoa de Teste pediu", false), 200);
        body(calls.transition(admin, silent.toString(), "DONE", null, null, false), 200);

        assertThat(texts(answered).response()).isEqualTo(ErasedText.PHRASE);
        assertThat(texts(refused).reason()).isEqualTo(ErasedText.PHRASE);
        assertThat(texts(silent).response()).isNull();
        assertThat(status(answered.toString())).isEqualTo("DONE");
        assertThat(status(refused.toString())).isEqualTo("REFUSED");
    }

    @Test
    void repeatingTheDeletionCleansWhatWasLeftWithoutEventNorNewDate() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        AnonymizationResult first = anonymize(deletion);
        // What a deletion made by the earlier version of the API would leave.
        Typed typed = register(person);
        seedUsedInvite(person, typed.email());
        UUID request =
                seedRequest(person, "OTHER", "EMAIL", "DONE", typed.text(), typed.text(), null, typed.email(), true);
        Map<String, Object> deletionFacts = facts(UUID.fromString(deletion.requestId()));
        long transitions = events("DATA_REQUEST_TRANSITIONED", deletion.requestId());
        clock.advance(Duration.ofMinutes(2));

        AnonymizationResult again = anonymize(deletion);

        assertThat(again.alreadyAnonymized()).isTrue();
        assertThat(again.anonymizedAt()).isEqualTo(first.anonymizedAt());
        assertThat(registrations(person)).isZero();
        assertThat(inviteEmails(person)).isZero();
        assertThat(texts(request)).isEqualTo(new Texts(ErasedText.PHRASE, ErasedText.PHRASE, null, ErasedText.PHRASE));
        assertThat(facts(UUID.fromString(deletion.requestId()))).isEqualTo(deletionFacts);
        assertThat(anonymizedEvents(deletion.userId())).isEqualTo(1);
        assertThat(events("DATA_REQUEST_TRANSITIONED", deletion.requestId())).isEqualTo(transitions);
    }

    /** 261229-cadastro-usuario U4, Step 6, written before the code (BR7.1, NFR2.4): the refusal leaves too. */
    @Test
    void theRefusalOfTheRegistrationLeavesWithTheAccountAlsoInARepetition() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        Principal other = newWalletGuest().principal();
        refuse(person);
        refuse(other);

        anonymize(deletion);
        assertThat(refusals(person)).isZero();

        // What a deletion made by the earlier version of the API would leave.
        refuse(person);
        assertThat(anonymize(deletion).alreadyAnonymized()).isTrue();

        assertThat(refusals(person)).isZero();
        assertThat(refusals(other)).isEqualTo(1);
    }

    @Test
    void anotherAccountIsNotTouched() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal other = newWalletGuest().principal();
        Typed typed = register(other);
        register(deletion.guest().principal());
        seedUsedInvite(other, typed.email());
        UUID request =
                seedRequest(other, "OTHER", "EMAIL", "DONE", typed.text(), "Resposta", null, typed.email(), true);
        Map<String, Object> before = registrationRow(other);

        anonymize(deletion);

        assertThat(registrationRow(other)).usingRecursiveComparison().isEqualTo(before);
        assertThat(inviteEmails(other)).isEqualTo(1);
        assertThat(texts(request)).isEqualTo(new Texts(typed.text(), "Resposta", null, typed.email()));
    }

    @Test
    void theSameCpfEntersAgainAfterTheDeletion() throws Exception {
        Deletion deletion = deletionInProgress();
        Typed typed = register(deletion.guest().principal());
        Principal again = newWalletGuest().principal();
        assertThat(create(again, typed)).isInstanceOf(RegistrationService.Creation.CpfInUse.class);

        anonymize(deletion);

        assertThat(create(again, typed)).isInstanceOf(RegistrationService.Creation.Created.class);
    }

    // ----- 261229-cadastro-usuario U6, Step 8, written before the code (BR5.2, BR5.3; NFR2.5, NFR8.4, NFR8.11) -----

    @Test
    void theCopiesAndTheReasonsLeaveWithTheAccountAndLeaveNoValueAnywhere() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        Typed typed = register(person);
        UUID copy = seedCopy(person, typed);
        seedReason(person, deletion.admin(), "Pedido de " + typed.name() + ", " + typed.email());
        Map<String, String> values =
                Map.of("name", typed.name(), "email", typed.email(), "birth date", typed.birthDate());
        assertThat(placesHolding(values))
                .contains("data_subject_request.access_summary: birth date", "admin_action_reason.reason: email");

        var expected = (com.fasterxml.jackson.databind.node.ObjectNode)
                new com.fasterxml.jackson.databind.ObjectMapper().readTree(copyOf(copy));
        assertThat(expected.remove("registration")).isNotNull();

        anonymize(deletion);
        while (relay.relayBatch() > 0) {
            // deliver every pending event to the trail
        }

        assertThat(placesHolding(values)).isEmpty();
        assertThat(reasons(person)).isZero();
        assertThat(new com.fasterxml.jackson.databind.ObjectMapper().readTree(copyOf(copy)))
                .as("the rest of the copy stays, and it says nothing of a registration")
                .isEqualTo(expected);
    }

    // ----- 261229-cadastro-usuario U7, Step 8, written before the code (BR5.1, BR5.2; NFR2.4, NFR8.4, NFR8.10) -----

    @Test
    void theBlockAndItsReasonsLeaveWithTheAccountAlsoInARepetition() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        Principal other = newWalletGuest().principal();
        Map<String, String> reasons = Map.of("block", "Bloqueio de teste N1", "unblock", "Desbloqueio de teste N2");
        block(person, deletion.admin(), reasons.get("block"));
        seedReason(person, deletion.admin(), "ACCOUNT_UNBLOCKED", reasons.get("unblock"));
        block(other, deletion.admin(), "Bloqueio de outra conta");
        assertThat(placesHolding(reasons))
                .containsExactlyInAnyOrder("account_block.reason: block", "admin_action_reason.reason: unblock");

        anonymize(deletion);
        while (relay.relayBatch() > 0) {
            // deliver every pending event to the trail
        }

        assertThat(placesHolding(reasons)).isEmpty();
        assertThat(blocks(person)).isZero();

        // What a deletion made by the earlier version of the API would leave.
        block(person, deletion.admin(), reasons.get("block"));
        assertThat(anonymize(deletion).alreadyAnonymized()).isTrue();

        assertThat(blocks(person)).isZero();
        assertThat(blocks(other)).as("another account is not touched").isEqualTo(1);
    }

    /** BR5.2: the same person, wallet and CPF, by the real entry with a new invitation; the new account is ACTIVE. */
    @Test
    void whoWasDeletedBlockedComesBackWithANewInvitation() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        Typed typed = register(person);
        block(person, deletion.admin(), "Bloqueio de teste");
        anonymize(deletion);
        TestInvites.Created invite =
                TestInvites.pending(jdbc).email(typed.email()).insert();
        AuthFlow entry = new AuthFlow(mvc, json);
        TestWallet wallet = deletion.guest().wallet();
        String message = entry.challenge(wallet).get("message").asText();

        String token = entry.accessToken(entry.verifyWithRegistration(
                wallet,
                message,
                wallet.sign(message),
                invite.code(),
                "v1",
                TestRegistrations.json(json, typed.input())));

        assertThat(json.readTree(mvc.perform(get("/api/v1/account-standing").header("Authorization", "Bearer " + token))
                                .andReturn()
                                .getResponse()
                                .getContentAsString())
                        .get("state")
                        .asText())
                .isEqualTo("ACTIVE");
    }

    /** What a deletion made by the previous image leaves: found by the query of the runbook, cleaned by repeating it. */
    @Test
    void theQueryOfTheRunbookFindsADeletionOfThePreviousImageAndRepeatingItCleans() throws Exception {
        String runbook =
                java.nio.file.Files.readString(java.nio.file.Path.of("../../docs/runbooks/cadastro-publicacao.md"));
        String query = runbook.substring(runbook.indexOf("```sql\nselect min(r.request_id::text)") + 6);
        String toRepeat = query.substring(0, query.indexOf("```")).strip().replaceAll(";$", "");
        Deletion withReason = deletionInProgress();
        Deletion withCopy = deletionInProgress();
        Deletion withBlock = deletionInProgress();
        Deletion clean = deletionInProgress();
        for (Deletion deletion : List.of(withReason, withCopy, withBlock, clean)) {
            anonymize(deletion);
        }
        seedReason(withReason.guest().principal(), withReason.admin(), "Motivo de teste");
        seedCopy(withCopy.guest().principal(), Typed.next());
        block(withBlock.guest().principal(), withBlock.admin(), "Bloqueio de teste");
        Principal active = newWalletGuest().principal();
        seedReason(active, withReason.admin(), "Motivo de teste");

        assertThat(jdbc.sql(toRepeat).query(String.class).list())
                .contains(withReason.requestId(), withCopy.requestId(), withBlock.requestId())
                .doesNotContain(clean.requestId());

        for (Deletion deletion : List.of(withReason, withCopy, withBlock)) {
            assertThat(anonymize(deletion).alreadyAnonymized()).isTrue();
        }
        assertThat(jdbc.sql(toRepeat).query(String.class).list())
                .doesNotContain(withReason.requestId(), withCopy.requestId(), withBlock.requestId());
        assertThat(reasons(active)).as("another account is not touched").isEqualTo(1);
    }

    /** NFR8.4: whoever writes first, nothing of the person is left after both. */
    @Test
    void aChangeACorrectionACopyAndABlockAtTheSameTimeLeaveNothingInEitherOrder() throws Exception {
        for (Writer writer : Writer.values()) {
            for (boolean deletionFirst : new boolean[] {true, false}) {
                Deletion deletion = deletionInProgress();
                Principal person = deletion.guest().principal();
                Typed typed = register(person);
                UUID access =
                        seedRequest(person, "ACCESS", "ACCOUNT", "IN_PROGRESS", "Pedido", null, null, null, false);
                String admin = sessionOf(deletion.admin()).bearer();
                if (writer == Writer.UNBLOCK) {
                    block(person, deletion.admin(), typed.text());
                }
                Runnable erase = () -> anonymize(deletion);
                Runnable write = () -> write(writer, person, deletion.admin(), admin, access, typed);

                CompletableFuture<Void> second;
                try (HeldAccount first = HeldAccount.nothingYet(transactionManager, jdbc)) {
                    first.run(deletionFirst ? erase : write);
                    second = CompletableFuture.runAsync(deletionFirst ? write : erase);
                    first.awaitAWaiter();
                }
                second.join();

                String what = writer + ", deletion first: " + deletionFirst;
                assertThat(registrations(person)).as(what).isZero();
                assertThat(reasons(person)).as(what).isZero();
                assertThat(blocks(person)).as(what).isZero();
                assertThat(jdbc.sql("select count(*) from data_subject_request where user_id = :u"
                                        + " and access_summary -> 'registration' is not null")
                                .param("u", person.userId())
                                .query(Long.class)
                                .single())
                        .as(what)
                        .isZero();
                assertThat(placesHolding(Map.of("name", typed.name(), "email", typed.email())))
                        .as(what)
                        .isEmpty();
            }
        }
    }

    private enum Writer {
        CHANGE,
        CORRECTION,
        COPY,
        BLOCK,
        UNBLOCK
    }

    private void write(
            Writer writer, Principal person, Principal administrator, String adminBearer, UUID access, Typed typed) {
        switch (writer) {
            case CHANGE ->
                changes.change(new RegistrationChange.Submission(
                        person,
                        new RegistrationInput(typed.name() + " Mudada", typed.email(), "PT", null, null),
                        1,
                        new IdempotencyKey(UUID.randomUUID()),
                        "d".repeat(64),
                        "corr"));
            case CORRECTION ->
                corrections.correct(new CorrectRegistration.Command(
                        administrator,
                        person.userId(),
                        new RegistrationCorrections.Correction(
                                typed.name() + " Corrigida", typed.email(), "BR", typed.birthDate(), null, 1),
                        "Pedido de " + typed.email(),
                        new IdempotencyKey(UUID.randomUUID()),
                        "d".repeat(64),
                        "corr"));
            case COPY -> {
                try {
                    calls.transition(adminBearer, access.toString(), "DONE", null, null, true);
                } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                }
            }
            case BLOCK -> accountBlock.block(blockCommand(administrator, person));
            case UNBLOCK -> accountBlock.unblock(blockCommand(administrator, person));
        }
    }

    private static ChangeAccountBlock.Command blockCommand(Principal administrator, Principal person) {
        return new ChangeAccountBlock.Command(
                administrator,
                person.userId(),
                "Motivo de teste",
                new IdempotencyKey(UUID.randomUUID()),
                "d".repeat(64),
                "corr");
    }

    // ------------------------------------------------------------------ helpers

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    private void block(Principal person, Principal admin, String reason) {
        jdbc.sql("insert into account_block (user_id, tenant_id, reason, admin_id, blocked_at)"
                        + " values (:u, :t, :reason, :admin, now())")
                .param("u", person.userId())
                .param("t", person.tenantId())
                .param("reason", reason)
                .param("admin", admin.userId())
                .update();
    }

    private long blocks(Principal person) {
        return jdbc.sql("select count(*) from account_block where user_id = :u")
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }

    /** An ACCESS request with a whole stored copy: the row stays in the shared database, and the lists read it. */
    private UUID seedCopy(Principal person, Typed typed) {
        UUID request = seedRequest(person, "ACCESS", "ACCOUNT", "DONE", "Pedido", null, null, null, false);
        jdbc.sql("update data_subject_request set access_summary = jsonb_build_object('walletMasked', 'Abcd…wxyz',"
                        + " 'provider', 'PHANTOM', 'accountCreatedAt', '2026-01-01T00:00:00Z', 'lastLoginAt', null,"
                        + " 'acceptedVersions', '[]'::jsonb, 'botCount', 0, 'paperOrderCount', 0, 'feedbackCount', 0,"
                        + " 'requests', '[]'::jsonb, 'registration', jsonb_build_object('fullName', :name::text,"
                        + " 'email', :email::text, 'country', 'PT', 'birthDate', :birth::text, 'cpfMasked', null))"
                        + " where request_id = :id")
                .param("name", typed.name())
                .param("email", typed.email())
                .param("birth", typed.birthDate())
                .param("id", request)
                .update();
        return request;
    }

    private String copyOf(UUID request) {
        return jdbc.sql("select access_summary::text from data_subject_request where request_id = :id")
                .param("id", request)
                .query(String.class)
                .single();
    }

    private void seedReason(Principal person, Principal admin, String reason) {
        seedReason(person, admin, "REGISTRATION_CORRECTED", reason);
    }

    private void seedReason(Principal person, Principal admin, String action, String reason) {
        jdbc.sql("insert into admin_action_reason (reason_id, tenant_id, user_id, action, reason, admin_id, created_at)"
                        + " values (:id, :t, :u, :action, :reason, :admin, now())")
                .param("id", UUID.randomUUID())
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("action", action)
                .param("reason", reason)
                .param("admin", admin.userId())
                .update();
    }

    private long reasons(Principal person) {
        return jdbc.sql("select count(*) from admin_action_reason where user_id = :u")
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }

    private Typed register(Principal person) {
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", person.userId())
                .update();
        Typed typed = Typed.next();
        assertThat(create(person, typed)).isInstanceOf(RegistrationService.Creation.Created.class);
        return typed;
    }

    private RegistrationService.Creation create(Principal person, Typed typed) {
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", person.userId())
                .update();
        return transaction()
                .execute(status -> registrations.create(
                        person.tenantId(), person.userId(), typed.input(), EmailAddress.parse(typed.email())));
    }

    /** A used invitation that kept its e-mail, which only an earlier version of the API leaves. */
    private void seedUsedInvite(Principal person, String email) {
        TestInvites.Created invite =
                TestInvites.pending(jdbc).tenant(person.tenantId()).email(email).insert();
        jdbc.sql("""
                        update invite set status = 'USED', used_at = created_at, used_by_user_id = :u
                        where invite_id = :id
                        """).param("u", person.userId()).param("id", invite.inviteId()).update();
    }

    private UUID seedRequest(
            Principal person,
            String type,
            String origin,
            String status,
            String details,
            String response,
            String reason,
            String contact,
            boolean replySent) {
        UUID id = UUID.randomUUID();
        Timestamp now = Timestamp.from(clock.instant());
        boolean closed = status.equals("DONE") || status.equals("REFUSED");
        jdbc.sql("""
                        insert into data_subject_request
                            (request_id, tenant_id, user_id, type, origin, details, contact, status, received_at, due_at,
                             response, refusal_reason, closed_at, identity_verified, reply_sent_at)
                        values (:id, :t, :u, :type, :origin, :details, :contact, :status, :now,
                                cast(:now as timestamptz) + interval '15 days', :response, :reason, :closed, false, :sent)
                        """)
                .param("id", id)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("type", type)
                .param("origin", origin)
                .param("details", details)
                .param("contact", contact)
                .param("status", status)
                .param("now", now)
                .param("response", response)
                .param("reason", reason)
                .param("closed", closed ? now : null)
                .param("sent", replySent ? now : null)
                .update();
        return id;
    }

    private record Texts(String details, String response, String reason, String contact) {}

    private Texts texts(UUID requestId) {
        return jdbc.sql("""
                        select details, response, refusal_reason as reason, contact from data_subject_request
                        where request_id = :id
                        """).param("id", requestId).query(Texts.class).single();
    }

    /** Everything of a request that the deletion never changes. */
    private Map<String, Object> facts(UUID requestId) {
        return jdbc.sql("""
                        select type, origin, status, received_at, due_at, closed_at, reply_sent_at
                        from data_subject_request where request_id = :id
                        """).param("id", requestId).query().singleRow();
    }

    private Map<String, Object> registrationRow(Principal person) {
        return jdbc.sql("select * from user_registration where user_id = :u")
                .param("u", person.userId())
                .query()
                .singleRow();
    }

    private long registrations(Principal person) {
        return jdbc.sql("select count(*) from user_registration where user_id = :u")
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }

    private void refuse(Principal person) {
        jdbc.sql("insert into registration_refusal (user_id, tenant_id, reason, refused_at)"
                        + " values (:u, :t, 'CPF_IN_USE', now())")
                .param("u", person.userId())
                .param("t", person.tenantId())
                .update();
    }

    private long refusals(Principal person) {
        return jdbc.sql("select count(*) from registration_refusal where user_id = :u")
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }

    private long inviteEmails(Principal person) {
        return jdbc.sql("select count(*) from invite where used_by_user_id = :u and email is not null")
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }

    /** Every {@code table.column} with one of the values, in text, JSON, binary and date columns; never the value. */
    private List<String> placesHolding(Map<String, String> values) {
        JdbcClient superuser = connect(SUPERUSER);
        List<Map<String, Object>> columns = superuser.sql("""
                        select c.table_name, c.column_name, c.data_type
                        from information_schema.columns c
                        join information_schema.tables t
                          on t.table_schema = c.table_schema and t.table_name = c.table_name
                        where c.table_schema = 'public' and t.table_type = 'BASE TABLE'
                          and c.data_type in ('text', 'character varying', 'character', 'jsonb', 'json', 'bytea', 'date',
                                              'ARRAY')
                        order by c.table_name, c.column_name
                        """).query().listOfRows();
        assertThat(columns).as("the catalog lists the columns").hasSizeGreaterThan(20);
        List<String> found = new ArrayList<>();
        for (Map<String, Object> column : columns) {
            String name = "\"" + column.get("column_name") + "\"";
            String readable = "bytea".equals(column.get("data_type"))
                    ? "encode(" + name + ", 'hex') || ' ' || encode(" + name + ", 'escape')"
                    : name + "::text";
            values.forEach((what, value) -> {
                Optional<Integer> hit = superuser
                        .sql("select 1 from public.\"" + column.get("table_name") + "\" where position(:value in "
                                + readable + ") > 0 limit 1")
                        .param("value", value)
                        .query(Integer.class)
                        .optional();
                if (hit.isPresent()) {
                    found.add(column.get("table_name") + "." + column.get("column_name") + ": " + what);
                }
            });
        }
        return found;
    }
}
