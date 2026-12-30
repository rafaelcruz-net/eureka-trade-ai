package com.memetrade.identity.domain.invite;

import com.memetrade.identity.api.InviteStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Persistence port of invitations (identity module table {@code invite}). Lookups are by digest, never by code. */
public interface InviteRepository {

    void insert(Invite invite);

    /** Read without a lock (the guest lookup, F4). */
    Optional<Invite> findByDigest(String codeDigest);

    /** Read without a lock (the repetition of an issuance, 261229-cadastro-usuario U2 BR4.1). */
    Optional<Invite> findById(UUID inviteId);

    /** {@code SELECT … FOR UPDATE}: the verification with an invitation locks the row before reading its state. */
    Optional<Invite> findByDigestForUpdate(String codeDigest);

    /** {@code SELECT … FOR UPDATE}: the revocation locks the same row (F3.4, NFR4.4). */
    Optional<Invite> findByIdForUpdate(UUID inviteId);

    /** PENDING → USED; false when the row was no longer PENDING. */
    boolean markUsed(UUID inviteId, UUID userId, Instant usedAt);

    /** Erases the e-mail of the invitation the account used, when an earlier version left it (BR5.3). */
    void eraseEmailUsedBy(UUID tenantId, UUID userId);

    /** PENDING → REVOKED, erasing the e-mail in the same command; false when the row was no longer PENDING. */
    boolean markRevoked(UUID inviteId, Instant revokedAt);

    /**
     * Erases the e-mail of up to {@code limit} invitations that ended: used, revoked or past their validity at
     * {@code now}, by the comparison of {@link Invite#statusAt(Instant)}. One transaction of its own; a row held by
     * another one is skipped (261229-cadastro-usuario U2 BR3.2).
     *
     * @return how many were erased; fewer than {@code limit} when there is nothing left to take
     * @throws InviteStorageException any failure of the database, with its state only
     */
    int eraseEmailOfClosedInvites(Instant now, int limit);

    /**
     * Up to {@code limit} invitations ordered by {@code createdAt} descending and {@code inviteId}, strictly after
     * {@code after} when present (keyset pagination, NFR2.2).
     */
    List<Invite> page(Optional<InviteCursor> after, int limit);

    /** Invitations per DERIVED state at {@code now} (BR1.2); a state without rows is absent from the map. */
    Map<InviteStatus, Long> countByStatusAt(Instant now);
}
