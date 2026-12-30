package com.memetrade.identity.domain.invite;

import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.domain.terms.CurrentTerms;
import com.memetrade.identity.domain.terms.TermsDocument;
import com.memetrade.shared.email.EmailAddress;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

/**
 * F4: the invitation lookup of the guest, without a session (BR2.1, BR2.3, NFR6.7). A malformed code is answered
 * exactly like an unknown one and never reaches the database. The answer carries only the derived state, the validity
 * and the current terms: never the tenant, the invitation id or anything about a person.
 */
public class InviteLookupService {

    /** The reason of an open invitation issued without an e-mail (261229-cadastro-usuario BR2.3). */
    public static final String EMAIL_MISSING = "EMAIL_MISSING";

    private final InviteRepository invites;
    private final IdentityDirectory directory;
    private final CurrentTerms terms;
    private final Clock clock;
    private final boolean registrationRequired;

    public InviteLookupService(
            InviteRepository invites,
            IdentityDirectory directory,
            CurrentTerms terms,
            Clock clock,
            boolean registrationRequired) {
        this.invites = invites;
        this.directory = directory;
        this.terms = terms;
        this.clock = clock;
        this.registrationRequired = registrationRequired;
    }

    /** Empty for a malformed or unknown code (the same {@code 404 INVITE_NOT_FOUND} for both). */
    @Transactional(readOnly = true)
    public Optional<InviteLookup> lookup(String code) {
        return find(code)
                .map(invite -> new InviteLookup(
                        shownStatus(invite), invite.expiresAt(), terms.current(), registrationRequired));
    }

    /**
     * The invitation as the check of a registration needs it (261229-cadastro-usuario BR4.1): whether it still serves,
     * in the same order of the creation, and who it is for. Reads only.
     */
    @Transactional(readOnly = true)
    public Optional<InviteForCheck> forCheck(String code) {
        return find(code).map(invite -> new InviteForCheck(refusal(invite), invite.email()));
    }

    private Optional<Invite> find(String code) {
        return InviteCodes.isWellFormed(code) ? invites.findByDigest(InviteCodes.digest(code)) : Optional.empty();
    }

    private String shownStatus(Invite invite) {
        InviteStatus status = invite.statusAt(clock.instant());
        boolean cannotRegister = registrationRequired
                && status == InviteStatus.PENDING
                && invite.email().isEmpty();
        return cannotRegister ? EMAIL_MISSING : status.name();
    }

    private Optional<String> refusal(Invite invite) {
        String status = shownStatus(invite);
        if (!status.equals(InviteStatus.PENDING.name())) {
            return Optional.of(status);
        }
        boolean tenantActive = directory
                .tenant(invite.tenantId())
                .map(IdentityDirectory.TenantState::active)
                .orElse(false);
        return tenantActive ? Optional.empty() : Optional.of("TENANT_INACTIVE");
    }

    /**
     * What the guest sees before connecting the wallet.
     *
     * @param status the derived state, or {@link #EMAIL_MISSING}
     */
    public record InviteLookup(String status, Instant expiresAt, TermsDocument terms, boolean registrationRequired) {}

    /**
     * @param refusal the {@code reason} of {@code INVITE_INVALID}; empty when the invitation serves
     * @param email who the invitation is for; never shown to the caller
     */
    public record InviteForCheck(Optional<String> refusal, Optional<EmailAddress> email) {

        @Override
        public String toString() {
            return "InviteForCheck[refusal=" + refusal + "]";
        }
    }
}
