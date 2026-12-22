package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdentityAdministration;
import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.waitlist.api.WaitlistRequests;
import com.memetrade.waitlist.domain.WaitlistAdministration;
import com.memetrade.waitlist.domain.WaitlistAdministration.Invitation;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261221-site-comercial U3, Step 2, written before the code (BR2.1 to BR2.5, BR3.2, BR4.5; S1 to S7): a request for an
 * invite becomes at most one invitation and leaves the list in the same transaction, or nothing changes. The
 * concurrent cases hold one transaction open by a latch and see the other wait for its lock; nothing sleeps.
 */
class WaitlistAdministrationIT extends AbstractU3IT {

    private static final long WAIT_SECONDS = 20;
    private static final String PERSON = "converted-4417";
    private static final String EMAIL = PERSON + "@example.com";

    @Autowired
    private WaitlistRequests requests;

    @Autowired
    private IdentityAdministration identity;

    @Autowired
    private IdempotencyGuard idempotency;

    @Autowired
    private AuditEventPublisher audit;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private ObjectMapper json;

    private final Principal admin = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.ADMIN);

    private WaitlistAdministration waitlist;
    private Instant requestedAt;
    private Instant expiresAt;
    private UUID tenant;
    private UUID request;

    @BeforeEach
    void oneRequestInTheList() {
        WaitlistTables.clear();
        waitlist = with(audit);
        requestedAt = clock.instant().minus(Duration.ofDays(3));
        expiresAt = clock.instant().plus(Duration.ofDays(7));
        tenant = TestInvites.tenant(jdbc, "ACTIVE");
        request = WaitlistTables.insert(jdbc, EMAIL, requestedAt);
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    // ----- BR2.1, BR4.5: together, and audited without the e-mail -----

    @Test
    void theInvitationIsIssuedAndTheRequestLeavesTheListAndBothAreAudited() {
        Invitation issued = invite(key());

        assertThat(issued.code())
                .hasValueSatisfying(code ->
                        assertThat(code).hasSize(43).endsWith(issued.invite().codeSuffix()));
        assertThat(issued.invite().status()).isEqualTo(InviteStatus.PENDING);
        assertThat(issued.invite().tenantId()).isEqualTo(tenant);
        assertThat(issued.invite().expiresAt()).isEqualTo(expiresAt);
        assertThat(WaitlistTables.exists(jdbc, request)).isFalse();
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(OutboxEvents.count(
                        jdbc,
                        AuditActions.INVITE_ISSUED,
                        "invite:" + issued.invite().inviteId()))
                .isEqualTo(1);
        assertThat(invitedEvents()).isEqualTo(1);
    }

    @Test
    void theInvitationAndTheAuditNeverHoldTheEmailNorTheCode() throws Exception {
        Invitation issued = invite(key());

        String invite = jdbc.sql("select to_jsonb(i)::text from invite i where invite_id = :id")
                .param("id", issued.invite().inviteId())
                .query(String.class)
                .single();
        String event = OutboxEvents.payloads(jdbc, AuditActions.WAITLIST_REQUEST_INVITED).stream()
                .filter(payload -> payload.contains(request.toString()))
                .findFirst()
                .orElseThrow();

        assertThat(invite)
                .doesNotContain(PERSON, request.toString(), issued.code().orElseThrow());
        assertThat(event).doesNotContain(PERSON, issued.code().orElseThrow());
        JsonNode payload = json.readTree(event);
        assertThat(payload.get("actor").asText()).isEqualTo(admin.userId().toString());
        assertThat(payload.get("details").properties())
                .extracting(
                        java.util.Map.Entry::getKey, entry -> entry.getValue().asText())
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        "inviteId", issued.invite().inviteId().toString()));
        assertThat(issued.toString()).doesNotContain(issued.code().orElseThrow());
    }

    /** S1 (BR2.4): the refusal of the Identity undoes the deletion, and the key is free for a corrected attempt. */
    @Test
    void anInactiveTenantIsRefusedAndTheRequestStaysWithItsDate() {
        UUID suspended = TestInvites.tenant(jdbc, "SUSPENDED");
        IdempotencyKey key = key();

        assertRefused(
                () -> waitlist.invite(request, suspended, expiresAt, admin, key),
                ErrorCode.UNPROCESSABLE_FIELDS,
                "tenantId");

        assertNothingChanged();
        assertThat(waitlist.invite(request, tenant, expiresAt, admin, key).code())
                .isPresent();
    }

    @Test
    void aValidityOutOfRangeIsRefusedAndTheRequestStaysWithItsDate() {
        for (Duration validity :
                new Duration[] {Duration.ofMinutes(59), Duration.ofDays(30).plusSeconds(1)}) {
            Instant outOfRange = clock.instant().plus(validity);
            assertRefused(
                    () -> waitlist.invite(request, tenant, outOfRange, admin, key()),
                    ErrorCode.UNPROCESSABLE_FIELDS,
                    "expiresAt");
        }

        assertNothingChanged();
    }

    /** S2: the audit is part of the action. */
    @Test
    void aFailureOfTheAuditUndoesTheInvitationAndTheDeletion() {
        WaitlistAdministration failing = with(event -> {
            if (event.action().startsWith("WAITLIST_")) {
                throw new IllegalStateException("audit is down");
            }
            audit.publish(event);
        });

        assertThatThrownBy(() -> failing.invite(request, tenant, expiresAt, admin, key()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("audit is down");
        assertNothingChanged();
        assertThatThrownBy(() -> failing.delete(request, admin, key()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("audit is down");
        assertNothingChanged();
    }

    // ----- BR2.2, BR2.3: at most one invitation per request -----

    /** S3: both find the request; the second waits for the deletion of the first and issues nothing. */
    @Test
    void twoIssuancesOfTheSameRequestGiveOneInvitationAndA404() throws Exception {
        Held first = hold(held -> held.invite(request, tenant, expiresAt, admin, key()), false);
        CompletableFuture<Invitation> second =
                CompletableFuture.supplyAsync(() -> waitlist.invite(request, tenant, expiresAt, admin, key()));
        waitUntilBlocked();
        first.release();

        first.await();
        assertThat(refusalOf(second)).isEqualTo(ErrorCode.WAITLIST_REQUEST_NOT_FOUND);
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(invitedEvents()).isEqualTo(1);
    }

    /** BR2.2: when the first one is undone, the second one goes on. */
    @Test
    void whenTheFirstIssuanceIsUndoneTheWaitingOneIssuesTheOnlyInvitation() throws Exception {
        Held first = hold(held -> held.invite(request, tenant, expiresAt, admin, key()), true);
        CompletableFuture<Invitation> second =
                CompletableFuture.supplyAsync(() -> waitlist.invite(request, tenant, expiresAt, admin, key()));
        waitUntilBlocked();
        first.release();

        assertThatThrownBy(first::await).hasRootCauseMessage("held and undone");
        assertThat(second.get(WAIT_SECONDS, TimeUnit.SECONDS).code()).isPresent();
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(WaitlistTables.exists(jdbc, request)).isFalse();
    }

    /** S4, both orders. */
    @Test
    void ofAnIssuanceAndADeletionAtTheSameTimeOnlyOneHappens() throws Exception {
        Held deletion = hold(held -> held.delete(request, admin, key()), false);
        CompletableFuture<Invitation> issuance =
                CompletableFuture.supplyAsync(() -> waitlist.invite(request, tenant, expiresAt, admin, key()));
        waitUntilBlocked();
        deletion.release();
        deletion.await();

        assertThat(refusalOf(issuance)).isEqualTo(ErrorCode.WAITLIST_REQUEST_NOT_FOUND);
        assertThat(invitesOfTheTenant()).isZero();
        assertThat(deletedEvents(request)).isEqualTo(1);

        UUID other = WaitlistTables.insert(jdbc, "other-" + EMAIL, requestedAt);
        Held held = hold(administration -> administration.invite(other, tenant, expiresAt, admin, key()), false);
        CompletableFuture<Boolean> late = CompletableFuture.supplyAsync(() -> waitlist.delete(other, admin, key()));
        waitUntilBlocked();
        held.release();
        held.await();

        assertThat(refusalOf(late)).isEqualTo(ErrorCode.WAITLIST_REQUEST_NOT_FOUND);
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(deletedEvents(other)).isZero();
    }

    /** BR2.3: the list is checked before the tenant and the validity. */
    @Test
    void anUnknownRequestIsA404EvenWithAnInvalidTenantAndNothingIsIssued() {
        UUID unknown = UUID.randomUUID();

        assertRefused(
                () -> waitlist.invite(unknown, UUID.randomUUID(), clock.instant(), admin, key()),
                ErrorCode.WAITLIST_REQUEST_NOT_FOUND);
        assertRefused(() -> waitlist.delete(unknown, admin, key()), ErrorCode.WAITLIST_REQUEST_NOT_FOUND);

        assertThat(invitesOfTheTenant()).isZero();
        assertThat(deletedEvents(unknown)).isZero();
    }

    /** S7: past its term and not purged yet. */
    @Test
    void aRequestThatCompletedItsTermIsNotInvitedButCanBeDeleted() {
        UUID expired =
                WaitlistTables.insert(jdbc, "expired-" + EMAIL, clock.instant().minus(Duration.ofDays(90)));

        assertRefused(
                () -> waitlist.invite(expired, tenant, expiresAt, admin, key()), ErrorCode.WAITLIST_REQUEST_NOT_FOUND);
        assertThat(WaitlistTables.exists(jdbc, expired)).isTrue();
        assertThat(invitesOfTheTenant()).isZero();

        waitlist.delete(expired, admin, key());

        assertThat(WaitlistTables.exists(jdbc, expired)).isFalse();
        assertThat(deletedEvents(expired)).isEqualTo(1);
    }

    // ----- BR2.5, BR3.2: repetition -----

    /** S5. */
    @Test
    void theSameKeyGivesTheSameInvitationWithoutTheCodeAndWithoutANewRecord() {
        IdempotencyKey key = key();
        Invitation first = invite(key);

        Invitation again = invite(key);

        assertThat(again.code()).isEmpty();
        assertThat(again.invite()).isEqualTo(first.invite());
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(invitedEvents()).isEqualTo(1);
        String stored = jdbc.sql("select response_body::text from idempotency_record where idempotency_key = :key")
                .param("key", key.value())
                .query(String.class)
                .single();
        assertThat(stored)
                .contains(first.invite().inviteId().toString())
                .doesNotContain(PERSON, first.code().orElseThrow());
    }

    /** The same key at the same time: the second one waits and repeats the answer, without the code. */
    @Test
    void theSameKeyTwiceAtTheSameTimeIssuesOnlyOnce() throws Exception {
        IdempotencyKey key = key();
        Held first = hold(held -> held.invite(request, tenant, expiresAt, admin, key), false);
        CompletableFuture<Invitation> second = CompletableFuture.supplyAsync(() -> invite(key));
        waitUntilBlocked();
        first.release();
        first.await();

        assertThat(second.get(WAIT_SECONDS, TimeUnit.SECONDS).code()).isEmpty();
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(invitedEvents()).isEqualTo(1);
    }

    /** S6. */
    @Test
    void theSameKeyWithAnotherRequestTenantOrValidityIsAConflictAndChangesNothing() {
        IdempotencyKey key = key();
        invite(key);
        UUID other = WaitlistTables.insert(jdbc, "other-" + EMAIL, requestedAt);
        UUID otherTenant = TestInvites.tenant(jdbc, "ACTIVE");

        assertRefused(() -> waitlist.invite(other, tenant, expiresAt, admin, key), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertRefused(
                () -> waitlist.invite(request, otherTenant, expiresAt, admin, key), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertRefused(
                () -> waitlist.invite(request, tenant, expiresAt.plusSeconds(1), admin, key),
                ErrorCode.IDEMPOTENCY_CONFLICT);

        assertThat(WaitlistTables.exists(jdbc, other)).isTrue();
        assertThat(invitesOfTheTenant()).isEqualTo(1);
        assertThat(invitedEvents()).isEqualTo(1);
    }

    @Test
    void deletingAgainWithTheSameKeySucceedsWithoutANewRecordAndAnotherRequestIsAConflict() {
        IdempotencyKey key = key();
        UUID other = WaitlistTables.insert(jdbc, "other-" + EMAIL, requestedAt);

        assertThat(waitlist.delete(request, admin, key)).as("replayed").isFalse();
        assertThat(waitlist.delete(request, admin, key)).as("replayed").isTrue();

        assertThat(WaitlistTables.exists(jdbc, request)).isFalse();
        assertThat(deletedEvents(request)).isEqualTo(1);
        assertThat(OutboxEvents.payloads(jdbc, AuditActions.WAITLIST_REQUEST_DELETED))
                .allSatisfy(payload -> assertThat(payload).doesNotContain(PERSON));
        assertRefused(() -> waitlist.delete(other, admin, key), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThat(WaitlistTables.exists(jdbc, other)).isTrue();
        assertRefused(() -> waitlist.delete(request, admin, key()), ErrorCode.WAITLIST_REQUEST_NOT_FOUND);
    }

    // ----- helpers -----

    private WaitlistAdministration with(AuditEventPublisher publisher) {
        return new WaitlistAdministration(
                requests,
                identity,
                idempotency,
                publisher,
                transactions,
                json,
                clock,
                () -> "waitlist-administration-it");
    }

    private Invitation invite(IdempotencyKey key) {
        return waitlist.invite(request, tenant, expiresAt, admin, key);
    }

    private static IdempotencyKey key() {
        return new IdempotencyKey(UUID.randomUUID());
    }

    private void assertNothingChanged() {
        assertThat(jdbc.sql("select requested_at from waitlist_request where request_id = :id and email = :email")
                        .param("id", request)
                        .param("email", EMAIL)
                        .query(Timestamp.class)
                        .single()
                        .toInstant())
                .isEqualTo(requestedAt);
        assertThat(invitesOfTheTenant()).isZero();
        assertThat(invitedEvents()).isZero();
        assertThat(deletedEvents(request)).isZero();
        assertThat(OutboxEvents.payloads(jdbc, AuditActions.INVITE_ISSUED))
                .noneMatch(payload -> payload.contains(tenant.toString()));
    }

    private static void assertRefused(Runnable call, ErrorCode code, String... fields) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(ApiException.class, refused -> {
            assertThat(refused.code()).isEqualTo(code);
            assertThat(refused.fields()).extracting(FieldViolation::field).containsExactly(fields);
        });
    }

    private long invitesOfTheTenant() {
        return jdbc.sql("select count(*) from invite where tenant_id = :tenant")
                .param("tenant", tenant)
                .query(Long.class)
                .single();
    }

    private long invitedEvents() {
        return OutboxEvents.count(jdbc, AuditActions.WAITLIST_REQUEST_INVITED, "waitlist-request:" + request);
    }

    private long deletedEvents(UUID requestId) {
        return OutboxEvents.count(jdbc, AuditActions.WAITLIST_REQUEST_DELETED, "waitlist-request:" + requestId);
    }

    private static ErrorCode refusalOf(CompletableFuture<?> call) throws Exception {
        try {
            call.get(WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof ApiException refused) {
                return refused.code();
            }
            throw failed;
        }
        throw new AssertionError("the call was not refused");
    }

    /** An action stopped after its last write and before its commit, holding its locks. */
    private interface Held {
        void release();

        void await() throws Exception;
    }

    private interface Action {
        void run(WaitlistAdministration administration);
    }

    private Held hold(Action action, boolean undone) throws Exception {
        CountDownLatch written = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        WaitlistAdministration paused = with(event -> {
            audit.publish(event);
            if (event.action().startsWith("WAITLIST_")) {
                written.countDown();
                pause(release);
                if (undone) {
                    throw new IllegalStateException("held and undone");
                }
            }
        });
        CompletableFuture<Void> run = CompletableFuture.runAsync(() -> action.run(paused));
        // A failure before the pause ends the wait at once, with its own cause.
        run.whenComplete((done, failure) -> written.countDown());
        assertThat(written.await(WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
        if (run.isDone()) {
            run.get();
        }
        return new Held() {
            @Override
            public void release() {
                release.countDown();
            }

            @Override
            public void await() throws Exception {
                run.get(WAIT_SECONDS, TimeUnit.SECONDS);
            }
        };
    }

    private static void pause(CountDownLatch latch) {
        try {
            if (!latch.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("the pause was never released");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new CompletionException(interrupted);
        }
    }

    /** Returns when the other transaction waits for a lock of the held one. */
    private static void waitUntilBlocked() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        while (System.nanoTime() < deadline) {
            Long waiting = connect(SUPERUSER)
                    .sql("select count(*) from pg_stat_activity where wait_event_type = 'Lock'")
                    .query(Long.class)
                    .single();
            if (waiting != null && waiting > 0) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("the second transaction never waited for the first");
    }
}
