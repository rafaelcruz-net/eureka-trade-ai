package com.memetrade.identity.domain.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.memetrade.audit.api.ActorType;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.account.GuestAccountRepository;
import com.memetrade.identity.domain.idempotency.IdempotencyService;
import com.memetrade.identity.domain.idempotency.InMemoryIdempotencyStore;
import com.memetrade.identity.domain.invite.IdentityDirectory;
import com.memetrade.identity.domain.invite.Invite;
import com.memetrade.identity.domain.invite.InviteCodes;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.login.ChallengeService.IssuedChallenge;
import com.memetrade.identity.domain.login.LoginVerificationService.VerifyCommand;
import com.memetrade.identity.domain.ratelimit.InviteAttemptWindows;
import com.memetrade.identity.domain.registration.CpfInUseException;
import com.memetrade.identity.domain.registration.CpfProtector;
import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.session.Account;
import com.memetrade.identity.domain.session.AccountRepository;
import com.memetrade.identity.domain.session.FakeAccessTokens;
import com.memetrade.identity.domain.session.InMemorySessionRepository;
import com.memetrade.identity.domain.session.RefreshTokens;
import com.memetrade.identity.domain.session.SessionService;
import com.memetrade.identity.domain.session.SessionSettings;
import com.memetrade.identity.domain.signature.Ed25519SignatureVerifier;
import com.memetrade.identity.domain.terms.CurrentTerms;
import com.memetrade.identity.domain.terms.TermsDocument;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.shared.wallet.WalletAddress;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.testsupport.RecordingAuditPublisher;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.net.URI;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** U1 login verification; u2-retention adds the wallet minimization of its audit events (BR2.1, BR2.15). */
@Tag("u1")
class LoginVerificationServiceTest {

    private final MutableClock clock = new MutableClock();
    private final InMemoryLoginChallengeRepository challenges = new InMemoryLoginChallengeRepository();
    private final InMemorySessionRepository sessions = new InMemorySessionRepository();
    private final RecordingAuditPublisher audit = new RecordingAuditPublisher();
    private final Map<String, Account> accounts = new HashMap<>();
    private final Set<String> admins = new HashSet<>();
    private final LoginSettings settings =
            new LoginSettings(URI.create("http://localhost:3000"), "solana:mainnet", Duration.ofMinutes(5), admins);
    private final ChallengeService challengeService = new ChallengeService(
            challenges,
            new NonceGenerator(new SecureRandom()),
            new IdempotencyService(new InMemoryIdempotencyStore(), clock, Duration.ofHours(24)),
            settings,
            clock,
            new ObjectMapper().findAndRegisterModules().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
    private final LoginVerificationService service = new LoginVerificationService(
            challenges,
            new com.memetrade.identity.domain.session.AccountRepository() {
                @Override
                public Optional<Account> findByWallet(String address) {
                    return Optional.ofNullable(accounts.get(address));
                }

                @Override
                public boolean lockActiveForSession(UUID userId) {
                    return accounts.values().stream()
                            .anyMatch(account -> account.userId().equals(userId) && account.userActive());
                }
            },
            new SessionService(
                    sessions,
                    new FakeAccessTokens(),
                    new RefreshTokens(new SecureRandom()),
                    new SessionSettings(Duration.ofMinutes(15), Duration.ofHours(8), Duration.ofHours(12)),
                    audit,
                    clock),
            new Ed25519SignatureVerifier(),
            audit,
            settings,
            clock);
    private final TestWallet wallet = TestWallet.generate();
    private final UUID tenant = UUID.randomUUID();

    @Test
    void acceptedVerificationConsumesTheNonceOpensASessionAndRecordsLoginSucceeded() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);

        VerificationOutcome outcome = service.verify(signed(wallet, issued.message()));

        assertThat(outcome).isInstanceOf(VerificationOutcome.Accepted.class);
        assertThat(state(issued)).isEqualTo(ChallengeState.CONSUMED);
        assertThat(sessions.size()).isEqualTo(1);
        AuditEventCommand event = audit.withAction(AuditActions.LOGIN_SUCCEEDED).getFirst();
        assertThat(event.tenantId()).contains(tenant);
        assertThat(event.actorType()).isEqualTo(ActorType.PERSON);
        assertThat(audit.withAction(AuditActions.LOGIN_REJECTED)).isEmpty();
    }

    @Test
    void aReusedNonceIsRejectedWithoutAnyStateChange() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        service.verify(signed(wallet, issued.message()));

        assertThat(rejection(service.verify(signed(wallet, issued.message()))))
                .isEqualTo(RejectionReason.NONCE_ALREADY_USED);
        assertThat(state(issued)).isEqualTo(ChallengeState.CONSUMED);
        assertThat(sessions.size()).isEqualTo(1);
        assertThat(audit.withAction(AuditActions.LOGIN_REJECTED)).hasSize(1);
    }

    @Test
    void aSignatureSentAfterExpiryIsRejectedAndTheChallengeBecomesExpired() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        clock.advance(Duration.ofMinutes(5).plusSeconds(1));

        assertThat(rejection(service.verify(signed(wallet, issued.message())))).isEqualTo(RejectionReason.EXPIRED);
        assertThat(state(issued)).isEqualTo(ChallengeState.EXPIRED);
        assertThat(rejection(service.verify(signed(wallet, issued.message()))))
                .as("EXPIRED is final")
                .isEqualTo(RejectionReason.NONCE_ALREADY_USED);
    }

    @Test
    void verificationExactlyAtTheExpiryInstantIsStillAccepted() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        clock.advance(Duration.ofMinutes(5));

        assertThat(service.verify(signed(wallet, issued.message()))).isInstanceOf(VerificationOutcome.Accepted.class);
    }

    @Test
    void anAlteredButWellFormedMessageIsRejectedAndConsumesTheNonce() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        String altered = issued.message().replace("Chain: solana:mainnet", "Chain: solana:devnet");

        assertThat(rejection(service.verify(signed(wallet, altered)))).isEqualTo(RejectionReason.MESSAGE_MISMATCH);
        assertThat(state(issued)).isEqualTo(ChallengeState.CONSUMED);
        assertThat(rejection(service.verify(signed(wallet, issued.message()))))
                .as("the nonce cannot be retried after a mismatch")
                .isEqualTo(RejectionReason.NONCE_ALREADY_USED);
    }

    @Test
    void aSignatureFromAnotherWalletIsRejectedAndConsumesTheNonce() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        TestWallet attacker = TestWallet.generate();
        VerifyCommand forged = new VerifyCommand(
                wallet.address(), issued.message(), attacker.sign(issued.message()), "PHANTOM", "corr");

        assertThat(rejection(service.verify(forged))).isEqualTo(RejectionReason.WRONG_SIGNER);
        assertThat(state(issued)).isEqualTo(ChallengeState.CONSUMED);
        assertThat(sessions.size()).isZero();
    }

    @Test
    void aMessageWhoseNonceMatchesNoChallengeIsRejectedWithoutTouchingAnyChallenge() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        String unknown = issued.message().replace(issued.nonce(), "ZZZZZZZZZZZZZZZZZZZZZZ");

        assertThat(rejection(service.verify(signed(wallet, unknown)))).isEqualTo(RejectionReason.UNKNOWN_CHALLENGE);
        assertThat(state(issued)).isEqualTo(ChallengeState.ISSUED);
    }

    @Test
    void aMessageOutsideTheTemplateIsMalformed() {
        assertThat(rejection(service.verify(signed(wallet, "sign in please"))))
                .isEqualTo(RejectionReason.MALFORMED_MESSAGE);
        assertThat(audit.withAction(AuditActions.LOGIN_REJECTED)).hasSize(1);
    }

    @Test
    void theAdministratorWalletIsForbiddenOnTheGuestEntry() {
        registerBetaUser(wallet, true, true);
        admins.add(wallet.address());
        IssuedChallenge issued = issue(wallet);

        VerificationOutcome outcome = service.verify(signed(wallet, issued.message()));

        assertThat(rejection(outcome)).isEqualTo(RejectionReason.ADMIN_WALLET);
        assertThat(((VerificationOutcome.Rejected) outcome).forbiddenRole()).isTrue();
        assertThat(state(issued)).isEqualTo(ChallengeState.CONSUMED);
        assertThat(sessions.size()).isZero();
    }

    @Test
    void aWalletWithoutAnActiveAccountOrWithASuspendedTenantIsRejected() {
        IssuedChallenge noAccount = issue(wallet);
        assertThat(rejection(service.verify(signed(wallet, noAccount.message()))))
                .isEqualTo(RejectionReason.UNKNOWN_ACCOUNT);
        assertThat(state(noAccount)).isEqualTo(ChallengeState.CONSUMED);

        registerBetaUser(wallet, true, false);
        IssuedChallenge suspended = issue(wallet);
        assertThat(rejection(service.verify(signed(wallet, suspended.message()))))
                .isEqualTo(RejectionReason.UNKNOWN_ACCOUNT);

        registerBetaUser(wallet, false, true);
        IssuedChallenge disabled = issue(wallet);
        assertThat(rejection(service.verify(signed(wallet, disabled.message()))))
                .isEqualTo(RejectionReason.UNKNOWN_ACCOUNT);
        assertThat(sessions.size()).isZero();
    }

    @Test
    void aChallengeIssuedToAnotherWalletIsAMismatch() {
        TestWallet other = TestWallet.generate();
        registerBetaUser(other, true, true);
        IssuedChallenge issuedToWallet = issue(wallet);

        VerifyCommand command = new VerifyCommand(
                other.address(), issuedToWallet.message(), other.sign(issuedToWallet.message()), "SOLFLARE", "c");

        assertThat(rejection(service.verify(command))).isEqualTo(RejectionReason.MESSAGE_MISMATCH);
    }

    @Test
    void eachRejectionRecordsExactlyOneAnonymousEventWithReasonAndMaskedActor() {
        IssuedChallenge issued = issue(wallet);
        clock.advance(Duration.ofMinutes(6));

        service.verify(signed(wallet, issued.message()));

        List<AuditEventCommand> rejected = audit.withAction(AuditActions.LOGIN_REJECTED);
        assertThat(rejected).hasSize(1);
        AuditEventCommand event = rejected.getFirst();
        assertThat(event.tenantId()).isEmpty();
        assertThat(event.actorType()).isEqualTo(ActorType.ANONYMOUS);
        assertThat(event.actor()).isEqualTo(WalletAddress.mask(wallet.address()));
        // u2-retention (BR2.1): the wallet travels in its own field, never in details.
        assertThat(event.details()).containsEntry("reason", "EXPIRED").doesNotContainKey("walletAddress");
        assertThat(event.details().values()).noneMatch(value -> value.contains(wallet.address()));
        assertThat(event.wallet()).isEqualTo(wallet.address());
        assertThat(String.join(",", event.details().values())).doesNotContain(issued.nonce());
        assertThat(event.correlationId()).isEqualTo("corr");
    }

    // ----- u2-retention Passo 5, written before the code (BR2.1, BR2.15, NFR1.1, NFR1.3). -----

    @Test
    void theAcceptedLoginCarriesTheWalletInItsOwnFieldAndNeverInDetails() {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);

        service.verify(signed(wallet, issued.message()));

        AuditEventCommand event = audit.withAction(AuditActions.LOGIN_SUCCEEDED).getFirst();
        assertThat(event.wallet()).isEqualTo(wallet.address());
        assertThat(event.details()).containsEntry("provider", "PHANTOM").doesNotContainKey("walletAddress");
        assertThat(event.details().values()).noneMatch(value -> value.contains(wallet.address()));
        assertThat(event.toString()).doesNotContain(wallet.address());
    }

    @Test
    void aRejectionWithTextThatIsNotAWalletIsAnonymousWithoutWalletAndWithoutTheText() {
        String notAWallet = "not-a-wallet <script>";

        service.verify(new VerifyCommand(notAWallet, "sign in please", "sig", "PHANTOM", "corr"));

        AuditEventCommand event = audit.withAction(AuditActions.LOGIN_REJECTED).getFirst();
        assertThat(event.actor()).isEqualTo("anonymous");
        assertThat(event.actorType()).isEqualTo(ActorType.ANONYMOUS);
        assertThat(event.wallet()).isNull();
        assertThat(event.details())
                .containsEntry("reason", "MALFORMED_MESSAGE")
                .containsEntry("addressFormat", "INVALID")
                .doesNotContainKey("walletAddress");
        assertThat(event.details().values()).noneMatch(value -> value.contains(notAWallet));
    }

    @Test
    void aRejectionWithoutAnyAddressIsAlsoMarkedInvalid() {
        service.verify(new VerifyCommand(null, "sign in please", "sig", "PHANTOM", "corr"));

        AuditEventCommand event = audit.withAction(AuditActions.LOGIN_REJECTED).getFirst();
        assertThat(event.actor()).isEqualTo("anonymous");
        assertThat(event.wallet()).isNull();
        assertThat(event.details()).containsEntry("addressFormat", "INVALID");
    }

    @Test
    void twoSimultaneousVerificationsOfTheSameNonceOpenASingleSession() throws Exception {
        registerBetaUser(wallet, true, true);
        IssuedChallenge issued = issue(wallet);
        VerifyCommand command = signed(wallet, issued.message());
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<VerificationOutcome> call = () -> service.verify(command);
            List<Future<VerificationOutcome>> results = pool.invokeAll(List.of(call, call));

            long accepted = 0;
            for (Future<VerificationOutcome> result : results) {
                accepted += result.get() instanceof VerificationOutcome.Accepted ? 1 : 0;
            }
            assertThat(accepted).isEqualTo(1);
            assertThat(sessions.size()).isEqualTo(1);
            assertThat(audit.withAction(AuditActions.LOGIN_REJECTED)).hasSize(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void theCommandNeverPrintsTheMessageOrSignature() {
        VerifyCommand command = signed(wallet, "Nonce: secret-nonce-value");

        assertThat(command.toString()).doesNotContain("secret-nonce-value").doesNotContain(command.signature());
    }

    // ----- 261229-cadastro-usuario U1, Step 10, written before the code (F3; BR4.2, BR4.4, BR4.8, BR6.2). -----

    /** The verification with an invitation, over fakes; {@code on} says whether the registration is required. */
    private final class Entrance {

        private final UUID inviteId = UUID.randomUUID();
        private final String code = "A".repeat(43);
        private final GuestAccountRepository guests = mock(GuestAccountRepository.class);
        private final RegistrationStore store = mock(RegistrationStore.class);
        private final InviteRepository invites = mock(InviteRepository.class);
        private final LoginVerificationService entrance;

        private Entrance(boolean on, String inviteEmail, Duration validity) {
            Invite invite = new Invite(
                    inviteId,
                    tenant,
                    InviteCodes.digest(code),
                    InviteCodes.suffix(code),
                    InviteStatus.PENDING,
                    "adm",
                    clock.instant().minus(Duration.ofDays(1)),
                    clock.instant().plus(validity),
                    null,
                    null,
                    null,
                    EmailAddress.parse(inviteEmail));
            when(invites.findByDigestForUpdate(InviteCodes.digest(code))).thenReturn(Optional.of(invite));
            when(invites.markUsed(any(), any(), any())).thenReturn(true);
            IdentityDirectory directory = mock(IdentityDirectory.class);
            when(directory.tenant(tenant))
                    .thenReturn(Optional.of(new IdentityDirectory.TenantState(tenant, "Teste", true)));
            CurrentTerms terms = mock(CurrentTerms.class);
            when(terms.current()).thenReturn(new TermsDocument("v1", "termos", "aviso"));
            when(store.insert(any(), any(), any(), any(), any())).thenReturn(true);
            CpfProtector protector = mock(CpfProtector.class);
            when(protector.protect(any(), any())).thenReturn(new ProtectedCpf(new byte[] {1}, 1, "mark"));
            AccountRepository noAccount = mock(AccountRepository.class);
            when(noAccount.findByWallet(any())).thenReturn(Optional.empty());
            SessionService sessionService = new SessionService(
                    sessions,
                    new FakeAccessTokens(),
                    new RefreshTokens(new SecureRandom()),
                    new SessionSettings(Duration.ofMinutes(15), Duration.ofHours(8), Duration.ofHours(12)),
                    audit,
                    clock);
            entrance = new LoginVerificationService(
                    challenges,
                    noAccount,
                    sessionService,
                    new Ed25519SignatureVerifier(),
                    audit,
                    settings,
                    clock,
                    new InviteAccountCreation(
                            invites,
                            directory,
                            noAccount,
                            guests,
                            terms,
                            sessionService,
                            audit,
                            settings,
                            on
                                    ? Optional.of(new RegistrationService(
                                            new RegistrationChecks(clock), store, protector, clock))
                                    : Optional.empty(),
                            new InviteAttemptWindows(5, clock)));
        }

        private VerifyCommand command(IssuedChallenge issued, String terms, RegistrationInput registration) {
            return new VerifyCommand(
                    wallet.address(),
                    issued.message(),
                    wallet.sign(issued.message()),
                    "PHANTOM",
                    "corr",
                    code,
                    terms,
                    registration);
        }

        private void assertNothingOfTheAccountWasWritten() {
            verifyNoInteractions(guests, store);
            verify(invites, never()).markUsed(any(), any(), any());
            assertThat(sessions.size()).isZero();
            assertThat(audit.withAction(AuditActions.ACCOUNT_CREATED)).isEmpty();
        }
    }

    private Entrance entranceWithRegistration() {
        return new Entrance(true, TestRegistrations.EMAIL, Duration.ofDays(1));
    }

    @Test
    void aRegistrationNobodyAskedForIsRecognisedBeforeAnyOtherCheck() {
        IssuedChallenge issued = issue(wallet);
        Entrance on = entranceWithRegistration();
        Entrance off = new Entrance(false, null, Duration.ofDays(1));
        VerifyCommand withInvite = on.command(issued, "v1", TestRegistrations.portugal());
        VerifyCommand withoutInvite = new VerifyCommand(
                wallet.address(), issued.message(), "s", "PHANTOM", "corr", null, null, TestRegistrations.portugal());

        assertThat(on.entrance.carriesUnexpectedRegistration(withInvite)).isFalse();
        assertThat(on.entrance.carriesUnexpectedRegistration(withoutInvite)).isTrue();
        assertThat(off.entrance.carriesUnexpectedRegistration(withInvite)).isTrue();
        assertThat(off.entrance.carriesUnexpectedRegistration(off.command(issued, "v1", null)))
                .isFalse();
        assertThat(service.carriesUnexpectedRegistration(withInvite)).isTrue();
        assertThat(withInvite.toString()).doesNotContain(TestRegistrations.EMAIL);
    }

    @Test
    void aMissingRegistrationOrAWrongFieldSpendsNeitherTheMessageNorAnEvent() {
        Entrance on = entranceWithRegistration();
        IssuedChallenge issued = issue(wallet);

        assertThat(fields(on.entrance.verify(on.command(issued, "v1", null)))).containsExactly("registration");
        assertThat(fields(on.entrance.verify(on.command(
                        issued, "v1", new RegistrationInput("Pessoa", "sem-arroba", "BR", "1990-02-30", "123")))))
                .containsExactly(
                        "registration.fullName", "registration.email", "registration.birthDate", "registration.cpf");

        assertThat(state(issued)).isEqualTo(ChallengeState.ISSUED);
        assertThat(audit.events()).isEmpty();
        on.assertNothingOfTheAccountWasWritten();
        // The same message still serves once the fields are right.
        assertThat(on.entrance.verify(on.command(issued, "v1", TestRegistrations.brazil(1))))
                .isInstanceOf(VerificationOutcome.Accepted.class);
    }

    @Test
    void anInvitationWithoutAnEmailIsRefusedAfterItsStateAndBeforeTheTerms() {
        Entrance open = new Entrance(true, null, Duration.ofDays(1));
        assertRefused(open, "v0", TestRegistrations.portugal(), RejectionReason.INVITE_EMAIL_MISSING);
        Entrance expired = new Entrance(true, null, Duration.ofHours(-1));
        assertRefused(expired, "v0", TestRegistrations.portugal(), RejectionReason.INVITE_EXPIRED);
    }

    @Test
    void theAgeAndThenTheEmailAreRefusedAfterTheTermsWithTheMessageSpentAndOneEvent() {
        RegistrationInput minorWithOtherEmail =
                new RegistrationInput(TestRegistrations.FULL_NAME, "outra@example.test", "PT", "2015-01-01", null);
        assertRefused(entranceWithRegistration(), "v0", minorWithOtherEmail, RejectionReason.TERMS_NOT_ACCEPTED);
        assertRefused(entranceWithRegistration(), "v1", minorWithOtherEmail, RejectionReason.UNDERAGE);
        RegistrationInput otherEmail =
                new RegistrationInput(TestRegistrations.FULL_NAME, "outra@example.test", "PT", "1990-01-01", null);
        assertRefused(entranceWithRegistration(), "v1", otherEmail, RejectionReason.INVITE_EMAIL_MISMATCH);
    }

    @Test
    void theSixthCreationOfAnHourWithOneInvitationOnlySpendsTheMessage() {
        Entrance on = entranceWithRegistration();
        when(on.store.insert(any(), any(), any(), any(), any())).thenReturn(false);
        when(on.store.find(any(), any())).thenReturn(Optional.empty());
        for (int attempt = 0; attempt < 5; attempt++) {
            VerifyCommand command = on.command(issue(wallet), "v1", TestRegistrations.brazil(attempt));
            assertThatThrownBy(() -> on.entrance.verify(command)).isInstanceOf(CpfInUseException.class);
        }
        clearInvocations(on.guests, on.store);
        IssuedChallenge sixth = issue(wallet);

        VerificationOutcome outcome = on.entrance.verify(on.command(sixth, "v1", TestRegistrations.brazil(6)));

        assertThat(outcome).isEqualTo(new VerificationOutcome.AttemptsExhausted(Duration.ofHours(1)));
        assertThat(state(sixth)).isEqualTo(ChallengeState.CONSUMED);
        assertThat(audit.events()).isEmpty();
        on.assertNothingOfTheAccountWasWritten();
    }

    @Test
    void withTheRegistrationOffTheEntranceIsTheOneOfToday() {
        Entrance off = new Entrance(false, null, Duration.ofDays(1));

        for (int account = 0; account < 6; account++) {
            assertThat(off.entrance.verify(off.command(issue(wallet), "v1", null)))
                    .isInstanceOf(VerificationOutcome.Accepted.class);
        }

        verifyNoInteractions(off.store);
        assertThat(audit.withAction(AuditActions.REGISTRATION_COMPLETED)).isEmpty();
    }

    private void assertRefused(
            Entrance entrance, String terms, RegistrationInput registration, RejectionReason expected) {
        int events = audit.withAction(AuditActions.LOGIN_REJECTED).size();
        IssuedChallenge issued = issue(wallet);

        VerificationOutcome outcome = entrance.entrance.verify(entrance.command(issued, terms, registration));

        assertThat(rejection(outcome)).isEqualTo(expected);
        assertThat(state(issued)).isEqualTo(ChallengeState.CONSUMED);
        List<AuditEventCommand> rejected = audit.withAction(AuditActions.LOGIN_REJECTED);
        assertThat(rejected).hasSize(events + 1);
        assertThat(rejected.getLast().details()).containsExactly(Map.entry("reason", expected.name()));
        entrance.assertNothingOfTheAccountWasWritten();
    }

    private static List<String> fields(VerificationOutcome outcome) {
        assertThat(outcome).isInstanceOf(VerificationOutcome.InvalidRegistration.class);
        return ((VerificationOutcome.InvalidRegistration) outcome)
                .fields().stream().map(FieldProblem::field).toList();
    }

    private IssuedChallenge issue(TestWallet who) {
        return challengeService.issue(WalletAddress.of(who.address()), new IdempotencyKey(UUID.randomUUID()), "d");
    }

    private static VerifyCommand signed(TestWallet who, String message) {
        return new VerifyCommand(who.address(), message, who.sign(message), "PHANTOM", "corr");
    }

    private void registerBetaUser(TestWallet who, boolean userActive, boolean tenantActive) {
        accounts.put(who.address(), new Account(UUID.randomUUID(), tenant, Role.BETA_USER, userActive, tenantActive));
    }

    private ChallengeState state(IssuedChallenge issued) {
        return challenges.findByNonce(issued.nonce()).orElseThrow().state();
    }

    private static RejectionReason rejection(VerificationOutcome outcome) {
        assertThat(outcome).isInstanceOf(VerificationOutcome.Rejected.class);
        return ((VerificationOutcome.Rejected) outcome).reason();
    }
}
