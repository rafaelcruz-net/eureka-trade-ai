package com.memetrade.identity.domain.invite;

import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.api.InviteView;
import com.memetrade.shared.email.EmailAddress;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Stored invitation (entities.md Invite). {@code storedStatus} is PENDING, USED or REVOKED; the state shown everywhere
 * is derived at a given instant by {@link #statusAt(Instant)} (BR1.2). {@code issuedBy} is the masked administrator
 * wallet and never leaves the identity module. {@code email} is who the invitation is for (261229-cadastro-usuario
 * BR2.2): empty when it was issued without one, and always empty once used, because the use erases it (BR4.7).
 */
public record Invite(
        UUID inviteId,
        UUID tenantId,
        String codeDigest,
        String codeSuffix,
        InviteStatus storedStatus,
        String issuedBy,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt,
        UUID usedByUserId,
        Instant revokedAt,
        Optional<EmailAddress> email) {

    public Invite {
        Objects.requireNonNull(inviteId, "inviteId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(storedStatus, "storedStatus");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(email, "email");
        if (storedStatus == InviteStatus.EXPIRED) {
            throw new IllegalArgumentException("EXPIRED is derived on read and never stored (BR1.2)");
        }
    }

    /**
     * BR1.2: a PENDING invitation is valid up to and INCLUDING {@code expiresAt} and reads as EXPIRED one instant
     * later; USED and REVOKED are final and never become EXPIRED.
     */
    public InviteStatus statusAt(Instant now) {
        if (storedStatus == InviteStatus.PENDING && now.isAfter(expiresAt)) {
            return InviteStatus.EXPIRED;
        }
        return storedStatus;
    }

    /**
     * The administrator view at {@code now}: never the code (it is not stored) nor {@code issuedBy} (BR1.3); the e-mail
     * only while the invitation is open (261229-cadastro-usuario C7).
     */
    public InviteView viewAt(Instant now) {
        InviteStatus status = statusAt(now);
        return new InviteView(
                inviteId,
                tenantId,
                status,
                expiresAt,
                createdAt,
                usedAt,
                revokedAt,
                codeSuffix,
                email.filter(address -> status == InviteStatus.PENDING).map(EmailAddress::value));
    }
}
