package com.memetrade.identity.domain.invite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.api.InviteView;
import com.memetrade.identity.api.IssuedInvite;
import com.memetrade.identity.api.TenantOption;
import com.memetrade.identity.domain.invite.InviteService.AdminActor;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.testsupport.RecordingAuditPublisher;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261229-cadastro-usuario U2, Steps 2 and 3, written before the code (BR1.1 to BR1.4, BR3.1, BR3.3): the e-mail of an
 * invitation with the registration on and off, without a database.
 */
class InviteServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T12:00:00Z");
    private static final Instant VALID = NOW.plus(Duration.ofDays(1));
    private static final Optional<EmailAddress> EMAIL = EmailAddress.parse(" Pessoa@Example.TEST ");
    private static final AdminActor ADMIN = new AdminActor(UUID.randomUUID(), "Adm1…test", "invite-service-test");

    private final UUID tenant = UUID.randomUUID();
    private final Rows rows = new Rows();
    private final RecordingAuditPublisher audit = new RecordingAuditPublisher();
    private final MutableClock clock = startingClock();
    private final InviteService on = service(true);
    private final InviteService off = service(false);

    // ----- the issuance (BR1.1 to BR1.4) -----

    @Test
    void withTheRegistrationOnAnInvitationWithoutAnEmailIsRefusedOnTheEmailAndNothingIsWritten() {
        assertRefused(() -> on.issue(tenant, VALID, Optional.empty(), ADMIN), "email");

        assertThat(rows.stored).isEmpty();
        assertThat(audit.events()).isEmpty();
    }

    @Test
    void withTheRegistrationOnTheInvitationKeepsTheNormalizedEmailAndTheEventDoesNot() {
        IssuedInvite issued = on.issue(tenant, VALID, EMAIL, ADMIN);

        assertThat(issued.invite().email()).contains("pessoa@example.test");
        assertThat(rows.only().email().orElseThrow().value()).isEqualTo("pessoa@example.test");
        assertThat(audit.withAction(AuditActions.INVITE_ISSUED))
                .singleElement()
                .satisfies(event -> assertThat(event.details()).containsOnlyKeys("tenantId", "expiresAt"));
    }

    @Test
    void withTheRegistrationOffNoInvitationKeepsAnEmailEvenWhenItComesWithOne() {
        IssuedInvite with = off.issue(tenant, VALID, EMAIL, ADMIN);
        IssuedInvite without = off.issue(tenant, VALID, Optional.empty(), ADMIN);

        assertThat(with.invite().email()).isEmpty();
        assertThat(without.invite().email()).isEmpty();
        assertThat(rows.stored.values()).hasSize(2).allMatch(invite -> invite.email()
                .isEmpty());
    }

    @Test
    void theEmailIsCheckedBeforeTheTenantAndTheTenantBeforeTheValidity() {
        UUID unknown = UUID.randomUUID();

        assertRefused(() -> on.issue(unknown, NOW, Optional.empty(), ADMIN), "email");
        assertRefused(() -> on.issue(unknown, NOW, EMAIL, ADMIN), "tenantId");
        assertRefused(() -> on.issue(tenant, NOW, EMAIL, ADMIN), "expiresAt");
        assertThat(rows.stored).isEmpty();
    }

    @Test
    void twoOpenInvitationsMayHaveTheSameEmail() {
        on.issue(tenant, VALID, EMAIL, ADMIN);
        on.issue(tenant, VALID, EMAIL, ADMIN);

        assertThat(rows.stored.values()).hasSize(2).allMatch(invite -> invite.email()
                .equals(EMAIL));
    }

    // ----- the revocation (BR3.1, BR3.3) -----

    @Test
    void aRevokedInvitationComesWithoutTheEmailWithTheRegistrationOnAndOff() {
        for (InviteService service : List.of(on, off)) {
            UUID invite = on.issue(tenant, VALID, EMAIL, ADMIN).invite().inviteId();

            InviteView first = service.revoke(invite, ADMIN);
            InviteView again = service.revoke(invite, ADMIN);

            assertThat(first.status()).isEqualTo(InviteStatus.REVOKED);
            assertThat(first.email()).isEmpty();
            assertThat(again).isEqualTo(first);
            assertThat(rows.stored.get(invite).email()).isEmpty();
        }
    }

    // ----- helpers -----

    private InviteService service(boolean registrationRequired) {
        return new InviteService(
                rows, new OneTenant(), new InviteCodes(new SecureRandom()), audit, clock, registrationRequired);
    }

    private static void assertRefused(Runnable call, String field) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(ApiException.class, refused -> {
            assertThat(refused.code()).isEqualTo(ErrorCode.UNPROCESSABLE_FIELDS);
            assertThat(refused.fields()).extracting("field").containsExactly(field);
            assertThat(refused.getMessage()).doesNotContain("example.test");
        });
    }

    private static MutableClock startingClock() {
        MutableClock clock = new MutableClock();
        clock.set(NOW);
        return clock;
    }

    private final class OneTenant implements IdentityDirectory {
        @Override
        public Optional<TenantState> tenant(UUID tenantId) {
            return tenant.equals(tenantId)
                    ? Optional.of(new TenantState(tenantId, "Invite test", true))
                    : Optional.empty();
        }

        @Override
        public List<TenantOption> activeTenants() {
            return List.of();
        }

        @Override
        public long countActiveGuests() {
            return 0;
        }

        @Override
        public Optional<String> walletOf(UUID userId) {
            return Optional.empty();
        }
    }

    /** The invitations in memory; the revocation does what the port promises (BR3.1). */
    private static final class Rows implements InviteRepository {
        private final Map<UUID, Invite> stored = new LinkedHashMap<>();

        Invite only() {
            assertThat(stored).hasSize(1);
            return stored.values().iterator().next();
        }

        @Override
        public void insert(Invite invite) {
            stored.put(invite.inviteId(), invite);
        }

        @Override
        public Optional<Invite> findByDigest(String codeDigest) {
            return stored.values().stream()
                    .filter(invite -> invite.codeDigest().equals(codeDigest))
                    .findFirst();
        }

        @Override
        public Optional<Invite> findByDigestForUpdate(String codeDigest) {
            return findByDigest(codeDigest);
        }

        @Override
        public Optional<Invite> findById(UUID inviteId) {
            return Optional.ofNullable(stored.get(inviteId));
        }

        @Override
        public Optional<Invite> findByIdForUpdate(UUID inviteId) {
            return Optional.ofNullable(stored.get(inviteId));
        }

        @Override
        public boolean markUsed(UUID inviteId, UUID userId, Instant usedAt) {
            throw new UnsupportedOperationException("not used here");
        }

        @Override
        public void eraseEmailUsedBy(UUID tenantId, UUID userId) {
            throw new UnsupportedOperationException("not used here");
        }

        @Override
        public boolean markRevoked(UUID inviteId, Instant revokedAt) {
            Invite invite = stored.get(inviteId);
            stored.put(
                    inviteId,
                    new Invite(
                            inviteId,
                            invite.tenantId(),
                            invite.codeDigest(),
                            invite.codeSuffix(),
                            InviteStatus.REVOKED,
                            invite.issuedBy(),
                            invite.createdAt(),
                            invite.expiresAt(),
                            null,
                            null,
                            revokedAt,
                            Optional.empty()));
            return true;
        }

        @Override
        public int eraseEmailOfClosedInvites(Instant now, int limit) {
            throw new UnsupportedOperationException("not used here");
        }

        @Override
        public List<Invite> page(Optional<InviteCursor> after, int limit) {
            return List.copyOf(stored.values());
        }

        @Override
        public Map<InviteStatus, Long> countByStatusAt(Instant now) {
            return Map.of();
        }
    }
}
