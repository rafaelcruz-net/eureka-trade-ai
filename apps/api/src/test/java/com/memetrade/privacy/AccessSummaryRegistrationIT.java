package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.privacy.domain.request.AccessSummary;
import com.memetrade.privacy.domain.request.AccessSummary.CopiedRegistration;
import com.memetrade.privacy.domain.request.DataRequestStorageException;
import com.memetrade.privacy.domain.request.DataRequestStore;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestStandings;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261229-cadastro-usuario U6, Step 7, written before the code (BR5.1; US7.2; NFR1.2, NFR2.4): the registration in the
 * copy of the data, from the preview of the administrator to what the person reads later.
 */
class AccessSummaryRegistrationIT extends AbstractDataRequestIT {

    @Autowired
    private RegistrationService registrations;

    @Autowired
    private DataRequestStore requests;

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @Test
    void theCopyHasTheRegistrationWithTheCpfMaskedAndDoesNotFollowLaterChanges() throws Exception {
        WalletGuest guest = newWalletGuest();
        register(guest.principal(), 8301);
        String admin = adminBearer();
        String id = created(guest.bearer(), "ACCESS");
        JsonNode expected = json.createObjectNode()
                .put("fullName", TestRegistrations.FULL_NAME)
                .put("email", TestRegistrations.EMAIL)
                .put("country", "BR")
                .put("birthDate", TestRegistrations.BIRTH_DATE)
                .put("cpfMasked", "***." + TestCpfs.punctuated(8301).substring(4, 11) + "-**");

        JsonNode preview = body(calls.adminGet(admin, id), 200).get("accessSummaryPreview");
        body(calls.transition(admin, id, "IN_PROGRESS", null, null, false), 200);
        body(calls.transition(admin, id, "DONE", "Segue o resumo.", null, true), 200);
        jdbc.sql("update user_registration set full_name = 'Outra Pessoa' where user_id = :u")
                .param("u", guest.principal().userId())
                .update();
        String seen = calls.get(guest.bearer(), id).getContentAsString();

        assertThat(preview.get("registration")).isEqualTo(expected);
        assertThat(json.readTree(seen).at("/accessSummary/registration")).isEqualTo(expected);
        assertThat(seen).doesNotContain(TestCpfs.number(8301), TestCpfs.punctuated(8301));
        assertThat(storedSummary(id)).doesNotContain(TestCpfs.number(8301), TestCpfs.punctuated(8301));
    }

    @Test
    void whoHasNoRegistrationHasNullAndAnOldCopyHasNoField() throws Exception {
        WalletGuest guest = newWalletGuest();
        String admin = adminBearer();
        String id = created(guest.bearer(), "ACCESS");
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", guest.principal().userId())
                .update();

        JsonNode preview = body(calls.adminGet(admin, id), 200).get("accessSummaryPreview");
        assertThat(preview.has("registration")).isTrue();
        assertThat(preview.get("registration").isNull()).isTrue();
        body(calls.transition(admin, id, "IN_PROGRESS", null, null, false), 200);
        body(calls.transition(admin, id, "DONE", "Segue o resumo.", null, true), 200);
        TestRegistrations.insert(
                jdbc, guest.principal().tenantId(), guest.principal().userId());
        assertThat(copySeenBy(guest, id).get("registration").isNull()).isTrue();

        // What the previous image stored, and what is left of a copy after a deletion.
        jdbc.sql("update data_subject_request set access_summary = access_summary - 'registration'"
                        + " where request_id = :id")
                .param("id", UUID.fromString(id))
                .update();
        assertThat(copySeenBy(guest, id).has("registration")).isFalse();
        assertThat(copySeenBy(guest, id).get("walletMasked").asText()).isNotBlank();
    }

    /** U7 (BR3.5, NFR2.1): the copy of a blocked person has no word about the block, in any place it is kept or read. */
    @Test
    void theCopyOfABlockedPersonSaysNothingOfTheBlock() throws Exception {
        WalletGuest guest = newWalletGuest();
        TestStandings.block(
                jdbc, guest.principal().tenantId(), guest.principal().userId());
        String admin = adminBearer();
        try {
            String id = created(guest.bearer(), "ACCESS");
            body(calls.transition(admin, id, "IN_PROGRESS", null, null, false), 200);
            body(calls.transition(admin, id, "DONE", "Segue o resumo.", null, true), 200);

            assertThat(calls.get(guest.bearer(), id).getContentAsString() + storedSummary(id))
                    .contains("walletMasked")
                    .doesNotContainIgnoringCase("block")
                    .doesNotContain(TestStandings.BLOCK_REASON);
        } finally {
            TestStandings.noBlocks(jdbc);
        }
    }

    /** SD-8: PostgreSQL puts the whole row, with the copy, in the message of a constraint. */
    @Test
    void aFailureOfTheDatabaseNeverCarriesTheCopy() throws Exception {
        WalletGuest guest = newWalletGuest();
        UUID id = UUID.fromString(created(guest.bearer(), "ACCESS"));
        var concluded = requests.findById(id)
                .orElseThrow()
                .inProgress(true)
                .done(
                        Optional.of("Segue."),
                        Optional.of(new AccessSummary(
                                "Abcd…wxyz",
                                "PHANTOM",
                                Instant.parse("2026-01-01T00:00:00Z"),
                                Optional.empty(),
                                List.of(),
                                0,
                                0,
                                0,
                                List.of(),
                                new CopiedRegistration.Present(
                                        "Pessoa de Teste",
                                        "pessoa@example.test",
                                        "PT",
                                        java.time.LocalDate.parse("1990-05-17"),
                                        Optional.empty()))),
                        clock.instant());
        connect(OWNER)
                .sql("alter table data_subject_request add constraint synthetic_ck check"
                        + " (access_summary is null or access_summary ->> 'provider' <> 'PHANTOM') not valid")
                .update();
        try {
            assertThatThrownBy(() -> new org.springframework.transaction.support.TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> requests.update(concluded)))
                    .isInstanceOf(DataRequestStorageException.class)
                    .hasMessage("The storage of the data requests failed (SQLState 23514)")
                    .hasNoCause();
        } finally {
            connect(OWNER)
                    .sql("alter table data_subject_request drop constraint synthetic_ck")
                    .update();
        }
    }

    /** The anonymization answers 503 LOCK_TIMEOUT only if it still sees that kind of failure. */
    @Test
    void aLockNotObtainedKeepsItsKindAndCarriesNothingElse() throws Exception {
        WalletGuest guest = newWalletGuest();
        UUID id = UUID.fromString(created(guest.bearer(), "ACCESS"));
        var inProgress = requests.findById(id).orElseThrow().inProgress(true);
        var holder = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        var other = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        other.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        holder.executeWithoutResult(held -> {
            requests.lockById(id);
            assertThatThrownBy(() -> other.executeWithoutResult(status -> {
                        jdbc.sql("set local lock_timeout = '200ms'").update();
                        requests.update(inProgress);
                    }))
                    .isInstanceOf(org.springframework.dao.CannotAcquireLockException.class)
                    .hasMessage("The storage of the data requests failed (SQLState 55P03)")
                    .hasNoCause();
        });
    }

    private JsonNode copySeenBy(WalletGuest guest, String id) throws Exception {
        return body(calls.get(guest.bearer(), id), 200).get("accessSummary");
    }

    private String storedSummary(String id) {
        return jdbc.sql("select access_summary::text from data_subject_request where request_id = :id")
                .param("id", UUID.fromString(id))
                .query(String.class)
                .single();
    }

    private void register(Principal person, int cpf) {
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", person.userId())
                .update();
        new org.springframework.transaction.support.TransactionTemplate(transactionManager)
                .executeWithoutResult(status -> assertThat(registrations.create(
                                person.tenantId(), person.userId(), TestRegistrations.brazil(cpf), Optional.empty()))
                        .isInstanceOf(RegistrationService.Creation.Created.class));
    }
}
