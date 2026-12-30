package com.memetrade.identity.api;

import com.memetrade.shared.email.EmailAddress;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Administration of invitations and identity counts (contract C17), provided by U3 to the administrative routes
 * ({@code /api/v1/admin/...}, C8) and to U8. Every operation receives the authenticated administrator and refuses any
 * other role itself ({@code 403 FORBIDDEN_ROLE}), besides the administrative route rule (defence in depth, BR1.5).
 * Never used by a guest route (ArchUnit rule).
 */
public interface IdentityAdministration {

    /**
     * Issues a single-use PENDING invitation for an ACTIVE tenant with a validity of 1 hour to 30 days (BR1.1). Must
     * run inside the caller's transaction, together with the idempotency record (NFR6.3): the invitation, the
     * {@code INVITE_ISSUED} event and the stored response commit together.
     *
     * @param email who the invitation is for (261229-cadastro-usuario C7); required with the registration on, not kept
     *     with it off, and never in the event nor in the stored response
     * @throws com.memetrade.shared.error.ApiException {@code 422 VALIDATION_FAILED} on {@code email}, {@code tenantId}
     *     or {@code expiresAt}, checked in this order
     */
    IssuedInvite issue(UUID tenantId, Instant expiresAt, Optional<EmailAddress> email, Principal admin);

    /**
     * An invitation as it is now, for the repetition of an issuance (261229-cadastro-usuario U2 BR4.1): the stored
     * response has no e-mail and keeps the state of the first answer. The e-mail comes only while the invitation is
     * open, whatever the switch of the registration.
     *
     * @throws com.memetrade.shared.error.ApiException {@code 404 NOT_FOUND}
     */
    InviteView current(UUID inviteId, Principal admin);

    /**
     * Revokes a PENDING invitation (BR1.4) and erases its e-mail; a REVOKED one is returned as it is, without a new
     * event. Must run inside the caller's transaction.
     *
     * @throws com.memetrade.shared.error.ApiException {@code 404 NOT_FOUND} or {@code 409 INVITE_NOT_REVOCABLE}
     */
    InviteView revoke(UUID inviteId, Principal admin);

    /** One page by {@code createdAt} descending, with the state derived at one instant for the whole page (BR1.3). */
    InvitePage list(Optional<String> cursor, int limit, Principal admin);

    /** Guests and invitations per derived state, numbers only (BR1.6). */
    IdentityCounts counts(Principal admin);

    /** The ACTIVE tenants, for the invitation form of U8 (Q1). */
    List<TenantOption> activeTenants(Principal admin);

    /**
     * U8 addition (C8 feedback list, BR6.6): the names of the given tenants, ACTIVE or not, keyed by id; an unknown id is
     * absent from the map. Never a person, a wallet or a count.
     */
    java.util.Map<UUID, String> tenantNames(java.util.Collection<UUID> tenantIds, Principal admin);

    /**
     * U8 addition (BR2.7): the MASKED wallet (4 + 4 characters) of an administrator account, for "who changed the kill
     * switch"; empty when the account has no wallet. The full address never leaves the identity module here.
     */
    Optional<String> maskedAdministratorWallet(UUID adminUserId, Principal admin);
}
