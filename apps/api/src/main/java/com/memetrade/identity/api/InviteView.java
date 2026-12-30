package com.memetrade.identity.api;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * An invitation as the administration sees it (C17 {@code Invite}, BR1.3): derived state, validity and the last 4
 * characters of the code, NEVER the code nor who issued it. {@code usedAt} and {@code revokedAt} are {@code null}
 * when they do not apply. Instants are UTC.
 *
 * @param email who the invitation is for, only while it is open (261229-cadastro-usuario C7). It is never written as
 *     JSON, because the answer of an issuance is stored for its idempotency key and must not keep personal data
 */
public record InviteView(
        UUID inviteId,
        UUID tenantId,
        InviteStatus status,
        Instant expiresAt,
        Instant createdAt,
        Instant usedAt,
        Instant revokedAt,
        String codeSuffix,
        @JsonIgnore Optional<String> email) {

    public InviteView {
        Objects.requireNonNull(inviteId, "inviteId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(codeSuffix, "codeSuffix");
        // Absent from the JSON of a stored answer, so a repetition reads it as null.
        email = email == null ? Optional.empty() : email;
    }

    /** Never the e-mail. */
    @Override
    public String toString() {
        return "InviteView[inviteId=" + inviteId + ", status=" + status + ", codeSuffix=" + codeSuffix + "]";
    }
}
