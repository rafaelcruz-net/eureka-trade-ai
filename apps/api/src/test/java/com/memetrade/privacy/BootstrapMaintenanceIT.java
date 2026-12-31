package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestWallet;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.testcontainers.containers.Container;

/**
 * 261229-cadastro-usuario U3, Step 5, written BEFORE the steps of {@code bootstrap.sh} (AC8.2.3, AC8.2.4; NFR8.3,
 * NFR8.4; SD-6): what a rollback or a restored copy brought back is erased again. The script of the repository runs
 * inside the PostgreSQL container, as the db-bootstrap task runs it, and the deletions are concluded by the service the
 * admin uses. Every date of an invitation is far from now, because the script reads the clock of the database.
 */
@Tag("u3-publication-readiness")
class BootstrapMaintenanceIT extends AbstractAnonymizationIT {

    private static final String ERASE = "BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS=";
    private static final String REOPEN = "BOOTSTRAP_REOPEN_DELETIONS=";
    private static final Instant PAST = Instant.now().minus(Duration.ofDays(60));
    private static final Instant FUTURE = Instant.now().plus(Duration.ofDays(20));

    @Autowired
    private InviteRepository invites;

    /** What other test classes left in the shared database is erased first, so each count is of this test only. */
    @BeforeEach
    void noClosedInvitationKeepsAnEmail() {
        jdbc.sql("update invite set email = null where status <> 'PENDING' or expires_at < now()")
                .update();
    }

    @Test
    void withoutTheVariablesNothingIsErasedNorCreatedAndNothingIsSaid() throws Exception {
        List<UUID> closed = closedInvitations();
        long requests = requests();

        for (List<String> off : List.of(List.<String>of(), List.of(ERASE + "false"), List.of(ERASE, REOPEN))) {
            Container.ExecResult result = run(off);

            assertThat(result.getExitCode()).as(off + ": " + result.getStderr()).isZero();
            assertThat(ours(result)).as("%s", off).isEmpty();
        }

        assertThat(closed).allMatch(this::hasEmail);
        assertThat(requests()).isEqualTo(requests);
    }

    @Test
    void onItErasesTheEmailOfUsedRevokedAndExpiredInvitationsAndSaysOnlyTheCount() throws Exception {
        List<UUID> closed = closedInvitations();
        UUID open = pending(FUTURE);

        Container.ExecResult first = run(List.of(ERASE + "true"));
        Container.ExecResult second = run(List.of(ERASE + "true"));

        assertThat(first.getExitCode()).as(first.getStderr()).isZero();
        assertThat(ours(first)).containsExactly("db-bootstrap: e-mails of closed invitations erased: 3");
        assertThat(first.getStdout() + first.getStderr()).doesNotContain("@");
        assertThat(closed).noneMatch(this::hasEmail);
        assertThat(hasEmail(open)).as("the open invitation").isTrue();
        assertThat(ours(second)).containsExactly("db-bootstrap: e-mails of closed invitations erased: 0");
    }

    /** NFR8.3: one condition, in two places; the same rows leave through the script and through the purge of the api. */
    @Test
    void theConditionIsTheOneOfThePurgeOfTheApi() throws Exception {
        List<UUID> byTheScript = everyKindOfInvitation();
        assertThat(run(List.of(ERASE + "true")).getExitCode()).isZero();
        List<Boolean> keptByTheScript = byTheScript.stream().map(this::hasEmail).toList();

        List<UUID> byTheApi = everyKindOfInvitation();
        invites.eraseEmailOfClosedInvites(Instant.now(), 1000);

        assertThat(keptByTheScript)
                .isEqualTo(byTheApi.stream().map(this::hasEmail).toList())
                .containsExactly(false, false, false, true, false);
    }

    /** SD-6: the master login of RDS has no sure right on the tables, so both steps use the login of the application. */
    @Test
    void theStepsRunWithTheLoginOfTheApplication() throws Exception {
        UUID person = person();
        pending(PAST);
        connect(OWNER).sql("revoke update on invite from " + APP.user()).update();
        connect(OWNER)
                .sql("revoke insert on data_subject_request from " + APP.user())
                .update();
        try {
            assertThat(run(List.of(ERASE + "true")).getExitCode())
                    .as("the superuser would have passed")
                    .isNotZero();
            assertThat(run(List.of(REOPEN + person)).getExitCode())
                    .as("the superuser would have passed")
                    .isNotZero();
        } finally {
            connect(OWNER).sql("grant update on invite to " + APP.user()).update();
            connect(OWNER)
                    .sql("grant insert on data_subject_request to " + APP.user())
                    .update();
        }
        assertThat(requestsOf(person)).isEmpty();
    }

    /** AC8.2.4: the restored copy knows nothing of the deletion; the admin concludes the new request as any other. */
    @Test
    void theAccountsNamedGetADeletionInProgressThatTheAdministratorConcludes() throws Exception {
        UUID first = person();
        UUID second = person();

        Container.ExecResult result = run(List.of(REOPEN + first + "," + second + " " + first));

        assertThat(result.getExitCode()).as(result.getStderr()).isZero();
        assertThat(ours(result)).containsExactly("db-bootstrap: deletion requests opened: 2 of 2 account(s)");
        for (UUID person : List.of(first, second)) {
            assertThat(requestsOf(person)).containsExactly("DELETION ACCOUNT IN_PROGRESS");
            assertThat(jdbc.sql("select details from data_subject_request where user_id = :id")
                            .param("id", person)
                            .query(String.class)
                            .single())
                    .isEqualTo("Exclusão refeita depois de uma restauração do banco.");
            String request = jdbc.sql("select request_id::text from data_subject_request where user_id = :id")
                    .param("id", person)
                    .query(String.class)
                    .single();

            anonymize(newAdministrator(), request, UUID.randomUUID());

            assertThat(requestsOf(person)).containsExactly("DELETION ACCOUNT DONE");
            assertThat(status(person)).isEqualTo("ANONYMIZED");
        }
    }

    @Test
    void anAccountAlreadyDeletedOrWithAnOpenRequestIsSkipped() throws Exception {
        Deletion deleted = deletionInProgress();
        anonymize(deleted);
        Deletion open = deletionInProgress();
        UUID restored = person();

        Container.ExecResult result =
                run(List.of(REOPEN + String.join(" ", "" + deleted.userId(), "" + open.userId(), "" + restored)));

        assertThat(result.getExitCode()).as(result.getStderr()).isZero();
        assertThat(ours(result)).containsExactly("db-bootstrap: deletion requests opened: 1 of 3 account(s)");
        assertThat(requestsOf(deleted.userId())).containsExactly("DELETION ACCOUNT DONE");
        assertThat(requestsOf(open.userId())).containsExactly("DELETION ACCOUNT IN_PROGRESS");
        assertThat(requestsOf(restored)).containsExactly("DELETION ACCOUNT IN_PROGRESS");
    }

    @Test
    void anUnknownOrMalformedIdentifierFailsAndNothingIsWritten() throws Exception {
        UUID person = person();
        UUID closed = pending(PAST);
        long requests = requests();
        String admin = newAdministrator().userId().toString();

        for (String wrong : List.of(
                UUID.randomUUID().toString(),
                admin,
                "not-an-identifier",
                person.toString().substring(1),
                "'); delete from data_subject_request; --",
                "*")) {
            Container.ExecResult result = run(List.of(REOPEN + person + " " + wrong, ERASE + "true"));

            assertThat(result.getExitCode()).as(wrong).isNotZero();
            assertThat(result.getStderr())
                    .as(wrong)
                    .contains("BOOTSTRAP_REOPEN_DELETIONS")
                    .contains("2")
                    .doesNotContain(wrong);
        }

        assertThat(requests()).isEqualTo(requests);
        assertThat(hasEmail(closed)).as("the other step did not run either").isTrue();
    }

    /** A typing mistake must not pass for "off": the person would believe the e-mails had been erased. */
    @Test
    void anotherValueOfTheSwitchFailsInsteadOfPassingForOff() throws Exception {
        UUID closed = pending(PAST);

        for (String wrong : List.of("True", "yes", "1")) {
            Container.ExecResult result = run(List.of(ERASE + wrong));

            assertThat(result.getExitCode()).as(wrong).isNotZero();
            assertThat(result.getStderr()).as(wrong).contains("BOOTSTRAP_ERASE_CLOSED_INVITE_EMAILS");
        }

        assertThat(hasEmail(closed)).isTrue();
    }

    /** NFR8.4: the query of the runbook, run as it is written, lists who has to be deleted again after a restored copy. */
    @Test
    void theQueryOfTheRunbookListsTheDeletionsAfterTheCopy() throws Exception {
        Deletion before = deletionInProgress();
        anonymize(before);
        jdbc.sql("update data_subject_request set received_at = received_at - interval '10 years',"
                        + " due_at = due_at - interval '10 years', closed_at = closed_at - interval '10 years'"
                        + " where user_id = :id")
                .param("id", before.userId())
                .update();
        Deletion after = deletionInProgress();
        anonymize(after);
        Deletion open = deletionInProgress();
        UUID nobody = person();
        for (UUID older : List.of(before.userId(), after.userId(), open.userId(), nobody)) {
            jdbc.sql("update app_user set created_at = created_at - interval '20 years' where user_id = :id")
                    .param("id", older)
                    .update();
        }
        Deletion bornAfter = deletionInProgress();
        anonymize(bornAfter);
        String runbook = Files.readString(Path.of("../../docs/runbooks/cadastro-publicacao.md"));
        String query = runbook.substring(runbook.indexOf("```sql\nselect r.user_id") + 6);
        query = query.substring(0, query.indexOf("```")).strip().replace("<instante da cópia, em UTC>", "2020-01-01Z");

        assertThat(jdbc.sql(query.replaceAll(";$", "")).query(UUID.class).list())
                .contains(after.userId(), open.userId())
                .as("an account born after the copy is not in the restored database, and one unknown id stops the step")
                .doesNotContain(before.userId(), nobody, bornAfter.userId());
    }

    // ----- helpers -----

    private static Container.ExecResult run(List<String> variables) throws Exception {
        List<String> command = new ArrayList<>(List.of("env", "POSTGRES_DB=memetrade"));
        command.addAll(variables);
        command.addAll(List.of("sh", "/bootstrap/bootstrap.sh"));
        return POSTGRES.execInContainer(command.toArray(String[]::new));
    }

    /** The lines of the two new steps, without the one the preparation of the roles always writes. */
    private static List<String> ours(Container.ExecResult result) {
        return result.getStdout()
                .lines()
                .filter(line -> line.startsWith("db-bootstrap:"))
                .filter(line -> !line.equals("db-bootstrap: roles, ownership and default privileges are in place"))
                .toList();
    }

    private UUID person() {
        return TestAccounts.betaUser(jdbc, TestWallet.generate().address()).userId();
    }

    private UUID pending(Instant expiresAt) {
        return TestInvites.pending(jdbc).expiresAt(expiresAt).insert().inviteId();
    }

    private UUID used() {
        UUID invite = pending(FUTURE);
        jdbc.sql("update invite set status = 'USED', used_at = :at, used_by_user_id = :user where invite_id = :id")
                .param("at", Timestamp.from(Instant.now()))
                .param("user", person())
                .param("id", invite)
                .update();
        return invite;
    }

    private UUID revoked() {
        return TestInvites.pending(jdbc)
                .expiresAt(FUTURE)
                .revokedAt(Instant.now())
                .insert()
                .inviteId();
    }

    /** As a previous image leaves them: ended, with the e-mail still there. */
    private List<UUID> closedInvitations() {
        return List.of(used(), revoked(), pending(PAST));
    }

    /** Used, revoked, expired, open and, last, one revoked after it had expired. */
    private List<UUID> everyKindOfInvitation() {
        UUID revokedLate = TestInvites.pending(jdbc)
                .expiresAt(PAST)
                .revokedAt(Instant.now())
                .insert()
                .inviteId();
        return Stream.concat(closedInvitations().stream(), Stream.of(pending(FUTURE), revokedLate))
                .toList();
    }

    private boolean hasEmail(UUID invite) {
        return jdbc.sql("select email is not null from invite where invite_id = :id")
                .param("id", invite)
                .query(Boolean.class)
                .single();
    }

    private long requests() {
        return jdbc.sql("select count(*) from data_subject_request")
                .query(Long.class)
                .single();
    }

    private List<String> requestsOf(UUID person) {
        return jdbc.sql("select type || ' ' || origin || ' ' || status from data_subject_request where user_id = :id")
                .param("id", person)
                .query(String.class)
                .list();
    }

    private String status(UUID person) {
        return jdbc.sql("select status from app_user where user_id = :id")
                .param("id", person)
                .query(String.class)
                .single();
    }
}
