package com.memetrade.identity.domain.login;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.account.GuestAccountRepository;
import com.memetrade.identity.domain.account.GuestAccountRepository.TermsAcceptance;
import com.memetrade.identity.domain.invite.IdentityDirectory;
import com.memetrade.identity.domain.invite.Invite;
import com.memetrade.identity.domain.invite.InviteCodes;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.ratelimit.InviteAttemptWindows;
import com.memetrade.identity.domain.registration.CpfInUseException;
import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.session.Account;
import com.memetrade.identity.domain.session.AccountRepository;
import com.memetrade.identity.domain.session.OpenedSession;
import com.memetrade.identity.domain.session.SessionService;
import com.memetrade.identity.domain.terms.CurrentTerms;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * F5: creation of the account in the verification with an invitation, INSIDE the verification transaction of U1,
 * after the signature was accepted and the challenge CONSUMED (BR3.6). The invitation row is locked before its state
 * is read (BR3.4, AC7.1.3); the checks run in the order of BR3.2 and stop at the first refusal; on success person,
 * wallet, used invitation, acceptance, ACCOUNT_CREATED and session are written together (BR3.3). The tenant always
 * comes from the invitation, never from the request (NFR5.1).
 */
public class InviteAccountCreation {

    /** Name of the registration in the body of the verification, and prefix of its fields. */
    static final String REGISTRATION_FIELD = "registration";

    private final InviteRepository invites;
    private final IdentityDirectory directory;
    private final AccountRepository accounts;
    private final GuestAccountRepository guests;
    private final CurrentTerms terms;
    private final SessionService sessions;
    private final AuditEventPublisher audit;
    private final LoginSettings settings;
    private final Optional<RegistrationService> registrations;
    private final InviteAttemptWindows attempts;

    /** @param registrations present only with the registration of the person switched on (261229-cadastro-usuario) */
    public InviteAccountCreation(
            InviteRepository invites,
            IdentityDirectory directory,
            AccountRepository accounts,
            GuestAccountRepository guests,
            CurrentTerms terms,
            SessionService sessions,
            AuditEventPublisher audit,
            LoginSettings settings,
            Optional<RegistrationService> registrations,
            InviteAttemptWindows attempts) {
        this.invites = invites;
        this.directory = directory;
        this.accounts = accounts;
        this.guests = guests;
        this.terms = terms;
        this.sessions = sessions;
        this.audit = audit;
        this.settings = settings;
        this.registrations = registrations;
        this.attempts = attempts;
    }

    /** Outcome of the creation: the opened session, or the reason of the first failed check of BR3.2. */
    public sealed interface Result {

        record Created(OpenedSession session) implements Result {}

        record Refused(RejectionReason reason) implements Result {}

        /** The invitation already used its attempts of the hour (261229-cadastro-usuario BR4.4). */
        record AttemptsExhausted(Duration retryAfter) implements Result {}
    }

    /**
     * Request data of the creation; the wallet is the one of the consumed challenge.
     *
     * @param registration {@code null} with the registration off
     */
    public record Request(
            String walletAddress,
            String provider,
            String inviteCode,
            String acceptedTermsVersion,
            String correlationId,
            RegistrationInput registration) {

        @Override
        public String toString() {
            // The invitation code never reaches a log line (BR2.3).
            return "Request[provider=" + provider + "]";
        }
    }

    /** 261229-cadastro-usuario BR4.2: with it on, an entrance by invitation must bring the registration. */
    boolean requiresRegistration() {
        return registrations.isPresent();
    }

    /**
     * The fields refused of the registration, before the message is touched (F3 step c); empty when they are right or
     * nobody asks for them. Only what the person sent is read, so the answer says nothing about anyone.
     */
    List<FieldProblem> registrationProblems(RegistrationInput registration) {
        if (registrations.isEmpty()) {
            return List.of();
        }
        if (registration == null) {
            return List.of(new FieldProblem(REGISTRATION_FIELD, "is required with an invitation"));
        }
        if (registrations.get().check(registration, Optional.empty())
                instanceof RegistrationChecks.Result.Invalid(List<FieldProblem> fields)) {
            return fields.stream()
                    .map(problem -> new FieldProblem(REGISTRATION_FIELD + "." + problem.field(), problem.message()))
                    .toList();
        }
        return List.of();
    }

    /**
     * Checks in the order of BR3.2 and creates the account. With the registration on, the e-mail of the invitation is
     * required right after its state, and the age, the e-mail and the attempts of the invitation come last, before the
     * first write (261229-cadastro-usuario F3).
     *
     * @throws com.memetrade.identity.domain.account.WalletAlreadyLinkedException when a concurrent creation linked
     *     the same wallet first (the caller rolls back and records the refusal in a new transaction, BR3.7)
     * @throws CpfInUseException when the CPF is in another account (same treatment, 261229-cadastro-usuario BR4.6)
     */
    public Result create(Request request, Instant now) {
        Optional<Invite> locked = InviteCodes.isWellFormed(request.inviteCode())
                ? invites.findByDigestForUpdate(InviteCodes.digest(request.inviteCode()))
                : Optional.empty();
        if (locked.isEmpty()) {
            return refused(RejectionReason.INVITE_NOT_FOUND);
        }
        Invite invite = locked.get();
        Optional<RejectionReason> refusal = firstRefusal(invite, request, now);
        if (refusal.isPresent()) {
            return refused(refusal.get());
        }
        if (registrations.isPresent()) {
            Optional<RejectionReason> refusedPerson =
                    switch (registrations.get().check(request.registration(), invite.email())) {
                        case RegistrationChecks.Result.Valid valid -> Optional.empty();
                        case RegistrationChecks.Result.Underage underage -> Optional.of(RejectionReason.UNDERAGE);
                        case RegistrationChecks.Result.EmailMismatch mismatch ->
                            Optional.of(RejectionReason.INVITE_EMAIL_MISMATCH);
                        case RegistrationChecks.Result.Invalid invalid -> throw checkedBefore();
                    };
            if (refusedPerson.isPresent()) {
                return refused(refusedPerson.get());
            }
            Optional<Duration> wait = attempts.acquire(invite.inviteId());
            if (wait.isPresent()) {
                return new Result.AttemptsExhausted(wait.get());
            }
        }
        return new Result.Created(createAccount(invite, request, now));
    }

    /** The fields were accepted at the start of this same verification; whoever calls {@link #create} checks them. */
    private static IllegalStateException checkedBefore() {
        return new IllegalStateException("The fields of the registration must be checked before the creation");
    }

    /** BR3.2 checks 2 to 6; the invitation (check 1) was found and is locked. */
    private Optional<RejectionReason> firstRefusal(Invite invite, Request request, Instant now) {
        InviteStatus status = invite.statusAt(now);
        if (status != InviteStatus.PENDING) {
            return Optional.of(
                    switch (status) {
                        case EXPIRED -> RejectionReason.INVITE_EXPIRED;
                        case REVOKED -> RejectionReason.INVITE_REVOKED;
                        default -> RejectionReason.INVITE_USED;
                    });
        }
        if (registrations.isPresent() && invite.email().isEmpty()) {
            return Optional.of(RejectionReason.INVITE_EMAIL_MISSING);
        }
        if (settings.adminWalletAddresses().contains(request.walletAddress())) {
            return Optional.of(RejectionReason.ADMIN_WALLET);
        }
        if (accounts.findByWallet(request.walletAddress()).isPresent()) {
            return Optional.of(RejectionReason.WALLET_ALREADY_LINKED);
        }
        boolean tenantActive = directory
                .tenant(invite.tenantId())
                .map(IdentityDirectory.TenantState::active)
                .orElse(false);
        if (!tenantActive) {
            return Optional.of(RejectionReason.TENANT_INACTIVE);
        }
        if (!terms.current().version().equals(request.acceptedTermsVersion())) {
            return Optional.of(RejectionReason.TERMS_NOT_ACCEPTED);
        }
        return Optional.empty();
    }

    private OpenedSession createAccount(Invite invite, Request request, Instant now) {
        UUID userId = UUID.randomUUID();
        String version = terms.current().version();
        guests.createGuest(userId, invite.tenantId(), request.walletAddress(), request.provider(), now);
        registrations.ifPresent(service -> register(service, invite, userId, request));
        if (!invites.markUsed(invite.inviteId(), userId, now)) {
            throw new IllegalStateException("The locked pending invitation could not be marked USED");
        }
        guests.recordAcceptance(
                new TermsAcceptance(UUID.randomUUID(), userId, invite.tenantId(), version, now, invite.inviteId()));
        // u2-retention (BR2.1): the wallet goes by its own field; the trail keeps only its HMAC.
        audit.publish(AuditEventCommand.person(
                        invite.tenantId(),
                        userId,
                        AuditActions.ACCOUNT_CREATED,
                        "invite:" + invite.inviteId(),
                        request.correlationId(),
                        now,
                        Map.of("termsVersion", version, "acceptedAt", now.toString(), "provider", request.provider()))
                .withWallet(request.walletAddress()));
        if (registrations.isPresent()) {
            // 261229-cadastro-usuario BR6.1: only the person and the account, never a value of the registration.
            audit.publish(AuditEventCommand.person(
                    invite.tenantId(),
                    userId,
                    AuditActions.REGISTRATION_COMPLETED,
                    "user:" + userId,
                    request.correlationId(),
                    now,
                    Map.of()));
        }
        return sessions.open(new Account(userId, invite.tenantId(), Role.BETA_USER, true, true), now);
    }

    private static void register(RegistrationService service, Invite invite, UUID userId, Request request) {
        RegistrationService.Creation creation =
                service.create(invite.tenantId(), userId, request.registration(), invite.email());
        if (creation instanceof RegistrationService.Creation.CpfInUse) {
            throw new CpfInUseException();
        }
        if (!(creation instanceof RegistrationService.Creation.Created)) {
            throw checkedBefore();
        }
    }

    private static Result refused(RejectionReason reason) {
        return new Result.Refused(reason);
    }
}
