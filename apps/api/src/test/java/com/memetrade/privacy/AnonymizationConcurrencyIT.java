package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.UnauthenticatedException;
import com.memetrade.identity.domain.completion.RegistrationCompletion;
import com.memetrade.identity.domain.login.LoginChallengeRepository;
import com.memetrade.identity.domain.login.LoginSettings;
import com.memetrade.identity.domain.login.LoginVerificationService;
import com.memetrade.identity.domain.login.VerificationOutcome;
import com.memetrade.identity.domain.session.AccessTokens;
import com.memetrade.identity.domain.session.Account;
import com.memetrade.identity.domain.session.AccountRepository;
import com.memetrade.identity.domain.session.RefreshOutcome;
import com.memetrade.identity.domain.session.RefreshTokens;
import com.memetrade.identity.domain.session.Session;
import com.memetrade.identity.domain.session.SessionAuthView;
import com.memetrade.identity.domain.session.SessionRepository;
import com.memetrade.identity.domain.session.SessionService;
import com.memetrade.identity.domain.session.SessionSettings;
import com.memetrade.identity.domain.session.SessionState;
import com.memetrade.identity.domain.signature.Ed25519SignatureVerifier;
import com.memetrade.privacy.domain.anonymization.AnonymizationResult;
import com.memetrade.riskcontrol.real.infra.WalletLock;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Passo 2 of u5-anonymization, written BEFORE the code (BR5.6; NFR5.5, NFR5.6; AC6.2.6): two anonymizations of the same
 * request, a login held between its read of the account and the opening of its session, a refresh held after its
 * session lock and a cycle of a bot holding the bot lock, each against an anonymization. Synchronisation by test pause
 * points ({@link CountDownLatch}), never by sleeping. After the commit of the anonymization there is never an ACTIVE
 * session nor a new order of the person, and exactly one ACCOUNT_ANONYMIZED.
 */
class AnonymizationConcurrencyIT extends AbstractAnonymizationIT {

    private static final long WAIT_SECONDS = 20;

    @Autowired
    private LoginChallengeRepository challenges;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private AccessTokens accessTokens;

    @Autowired
    private RefreshTokens refreshTokens;

    @Autowired
    private SessionSettings sessionSettings;

    @Autowired
    private Ed25519SignatureVerifier signatures;

    @Autowired
    private AuditEventPublisher audit;

    @Autowired
    private LoginSettings loginSettings;

    @Autowired
    private LockOrder lockOrder;

    @Autowired
    private WalletLock walletLock;

    @Autowired
    private AccountStandings standings;

    @Autowired
    private RegistrationCompletion completion;

    @Test
    void twoAnonymizationsOfTheSameRequestMakeOneChangeAndOneEvent() throws Exception {
        Deletion deletion = deletionInProgress();

        List<Concurrently.Outcome<AnonymizationResult>> outcomes = Concurrently.run(
                () -> anonymize(deletion.admin(), deletion.requestId(), UUID.randomUUID()),
                () -> anonymize(deletion.admin(), deletion.requestId(), UUID.randomUUID()));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(outcomes)
                .extracting(outcome -> outcome.value().alreadyAnonymized())
                .containsExactlyInAnyOrder(true, false);
        assertThat(outcomes)
                .extracting(outcome -> outcome.value().anonymizedAt())
                .containsOnly(clock.instant());
        assertThat(anonymizedEvents(deletion.userId())).isEqualTo(1);
        assertThat(status(deletion.requestId())).isEqualTo("DONE");
    }

    @Test
    void twoCallsWithTheSameKeyAnswerTheSameResult() throws Exception {
        Deletion deletion = deletionInProgress();
        UUID key = UUID.randomUUID();

        List<Concurrently.Outcome<AnonymizationResult>> outcomes = Concurrently.run(
                () -> anonymize(deletion.admin(), deletion.requestId(), key),
                () -> anonymize(deletion.admin(), deletion.requestId(), key));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(outcomes.get(0).value()).isEqualTo(outcomes.get(1).value());
        assertThat(outcomes.get(0).value().alreadyAnonymized()).isFalse();
        assertThat(anonymizedEvents(deletion.userId())).isEqualTo(1);
    }

    @Test
    void aLoginHeldBetweenItsReadAndItsSessionNeverLeavesAnActiveSession() throws Exception {
        Deletion deletion = deletionInProgress();
        TestWallet wallet = deletion.guest().wallet();
        String message =
                new AuthFlow(mvc, json).challenge(wallet).get("message").asText();
        CountDownLatch read = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        LoginVerificationService login = new LoginVerificationService(
                challenges,
                new PausingAccounts(accountRepository, read, release),
                sessionService(sessionRepository),
                signatures,
                audit,
                loginSettings,
                clock);

        CompletableFuture<VerificationOutcome> loginRun = CompletableFuture.supplyAsync(() -> transaction()
                .execute(status -> login.verify(new LoginVerificationService.VerifyCommand(
                        wallet.address(), message, wallet.sign(message), "PHANTOM", "corr-u5-login"))));
        assertThat(read.await(WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
        CompletableFuture<AnonymizationResult> anonymizationRun =
                CompletableFuture.supplyAsync(() -> anonymize(deletion));
        waitUntilBlocked();
        release.countDown();

        VerificationOutcome outcome = loginRun.get(WAIT_SECONDS, TimeUnit.SECONDS);
        AnonymizationResult result = anonymizationRun.get(WAIT_SECONDS, TimeUnit.SECONDS);

        assertThat(result.alreadyAnonymized()).isFalse();
        assertThat(accountStatus(deletion.userId())).isEqualTo("ANONYMIZED");
        assertThat(activeSessions(deletion.userId()))
                .as("whatever the login answered (%s), no session of the person is ACTIVE", outcome)
                .isZero();
    }

    @Test
    void aLoginAfterTheCommitFindsNoAccountForTheAddress() throws Exception {
        Deletion deletion = deletionInProgress();
        anonymize(deletion);

        MockHttpServletResponse login =
                new AuthFlow(mvc, json).login(deletion.guest().wallet());

        assertThat(login.getStatus()).isEqualTo(401);
        assertThat(activeSessions(deletion.userId())).isZero();
    }

    @Test
    void aRefreshHeldAfterItsSessionLockNeverLeavesAnActiveSession() throws Exception {
        Deletion deletion = deletionInProgress();
        MockHttpServletResponse login =
                new AuthFlow(mvc, json).login(deletion.guest().wallet());
        String refreshToken = AuthFlow.refreshToken(login);
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        SessionService refresh = sessionService(new PausingSessions(sessionRepository, locked, release));

        CompletableFuture<RefreshOutcome> refreshRun = CompletableFuture.supplyAsync(
                () -> transaction().execute(status -> refresh.refresh(refreshToken, "corr-u5-refresh")));
        assertThat(locked.await(WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
        CompletableFuture<AnonymizationResult> anonymizationRun =
                CompletableFuture.supplyAsync(() -> anonymize(deletion));
        waitUntilBlocked();
        release.countDown();

        RefreshOutcome outcome = refreshRun.get(WAIT_SECONDS, TimeUnit.SECONDS);
        anonymizationRun.get(WAIT_SECONDS, TimeUnit.SECONDS);

        assertThat(activeSessions(deletion.userId()))
                .as("whatever the refresh answered (%s), no session of the person is ACTIVE", outcome)
                .isZero();
    }

    @Test
    void aRefreshAfterTheCommitIsRefused() throws Exception {
        Deletion deletion = deletionInProgress();
        MockHttpServletResponse login =
                new AuthFlow(mvc, json).login(deletion.guest().wallet());
        String refreshToken = AuthFlow.refreshToken(login);
        anonymize(deletion);

        RefreshOutcome outcome = transaction()
                .execute(status -> sessionService(sessionRepository).refresh(refreshToken, "corr"));

        assertThat(outcome).isInstanceOf(RefreshOutcome.Refused.class);
        assertThat(activeSessions(deletion.userId())).isZero();
    }

    @Test
    void aCycleHoldingTheBotLockMakesTheAnonymizationWaitAndTheBotIsStoppedAfter() throws Exception {
        Deletion deletion = deletionInProgress();
        UUID botId = seedBot(deletion.guest().principal(), "ACTIVE");
        TenantScope scope = new TenantScope(deletion.tenantId(), deletion.userId());
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        CompletableFuture<String> cycle =
                CompletableFuture.supplyAsync(() -> transaction().execute(status -> {
                    Bot bot = lockOrder.lockBot(botId, scope).orElseThrow();
                    locked.countDown();
                    await(release);
                    return bot.status().state().name();
                }));
        assertThat(locked.await(WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
        CompletableFuture<AnonymizationResult> anonymizationRun =
                CompletableFuture.supplyAsync(() -> anonymize(deletion));
        waitUntilBlocked();
        assertThat(anonymizationRun)
                .as("the anonymization waits for the bot lock")
                .isNotDone();
        release.countDown();

        assertThat(cycle.get(WAIT_SECONDS, TimeUnit.SECONDS)).isEqualTo("ACTIVE");
        assertThat(anonymizationRun.get(WAIT_SECONDS, TimeUnit.SECONDS).botsStopped())
                .isEqualTo(1);
        String afterwards = transaction().execute(status -> lockOrder
                .lockBot(botId, scope)
                .orElseThrow()
                .status()
                .state()
                .name());
        assertThat(afterwards)
                .as("the next cycle rereads STOPPED under the lock and does nothing")
                .isEqualTo("STOPPED");
        assertThat(jdbc.sql("select count(*) from paper_order where bot_id = :b")
                        .param("b", botId)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    /**
     * 261229-cadastro-usuario U4, Step 6, written before the code (NFR8.5, RD-2): the cycle holds the account and then
     * asks for the bot. A deletion that held the bots before the account would wait in the opposite order.
     */
    @Test
    void aCycleHoldingTheAccountNeverWaitsInACircleWithTheDeletion() throws Exception {
        Deletion deletion = deletionInProgress();
        UUID botId = seedBot(deletion.guest().principal(), "ACTIVE");
        TenantScope scope = new TenantScope(deletion.tenantId(), deletion.userId());
        CompletableFuture<AnonymizationResult> anonymizationRun;
        try (HeldAccount cycle = HeldAccount.shared(transactionManager, jdbc, deletion.userId())) {
            anonymizationRun = CompletableFuture.supplyAsync(() -> anonymize(deletion));
            cycle.awaitAWaiter();
            cycle.run(() -> assertThat(lockOrder.lockBot(botId, scope)).isPresent());
        }

        assertThat(anonymizationRun.get(WAIT_SECONDS, TimeUnit.SECONDS).botsStopped())
                .isEqualTo(1);
    }

    /** U4, Step 6 (NFR8.5): the queue of the REAL orders takes the lock of the person and then the account. */
    @Test
    void theQueueOfTheRealOrdersAndTheDeletionBothFinish() throws Exception {
        Deletion deletion = deletionInProgress();
        CompletableFuture<AnonymizationResult> anonymizationRun;
        try (HeldAccount queue = HeldAccount.nothingYet(transactionManager, jdbc)) {
            queue.run(() -> {
                walletLock.acquire(deletion.userId());
                assertThat(standings.botsMayBuyLocked(deletion.tenantId(), deletion.userId()))
                        .isTrue();
            });
            anonymizationRun = CompletableFuture.supplyAsync(() -> anonymize(deletion));
            queue.awaitAWaiter();
        }

        assertThat(anonymizationRun.get(WAIT_SECONDS, TimeUnit.SECONDS).alreadyAnonymized())
                .isFalse();
        assertThatThrownBy(() -> transaction()
                        .execute(status -> standings.botsMayBuyLocked(deletion.tenantId(), deletion.userId())))
                .isInstanceOf(AccountStandingUnavailable.class);
    }

    /**
     * U4, Step 6 (NFR8.5, RD-2): the withdrawal holds the bot wallet and then writes a row that points to the account,
     * which the deletion already holds. Both finish, and the deletion refuses as it always did.
     */
    @Test
    void aWithdrawalWrittenDuringTheDeletionIsNotHeldByIt() throws Exception {
        Deletion deletion = deletionInProgress();
        UUID botWallet = seedBotWallet(deletion);
        CompletableFuture<AnonymizationResult> anonymizationRun;
        try (HeldAccount withdrawal = HeldAccount.nothingYet(transactionManager, jdbc)) {
            withdrawal.run(() -> insertWithdrawal(deletion, botWallet));
            anonymizationRun = CompletableFuture.supplyAsync(() -> anonymize(deletion));
            withdrawal.awaitAWaiter();
            withdrawal.run(() -> seedFeedback(deletion.guest().principal(), 1));
        }

        assertThatThrownBy(() -> anonymizationRun.get(WAIT_SECONDS, TimeUnit.SECONDS))
                .hasCauseInstanceOf(ApiException.class)
                .cause()
                .extracting(refused -> ((ApiException) refused).code())
                .isEqualTo(ErrorCode.ORDER_IN_PROGRESS);
        assertThat(accountStatus(deletion.userId())).isEqualTo("ACTIVE");
        assertThat(jdbc.sql("select count(*) from withdrawal where bot_wallet_id = :w")
                        .param("w", botWallet)
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    /** U4, Step 6 (BR7.1): a registration sent during the deletion waits for it and then writes nothing. */
    @Test
    void aRegistrationSentDuringTheDeletionWritesNothing() throws Exception {
        Deletion deletion = deletionInProgress();
        jdbc.sql("delete from user_registration where user_id = :u")
                .param("u", deletion.userId())
                .update();
        CompletableFuture<Object> submission;
        try (HeldAccount deleting = HeldAccount.exclusively(transactionManager, jdbc, deletion.userId())) {
            submission = CompletableFuture.supplyAsync(() -> completion.complete(new RegistrationCompletion.Submission(
                    deletion.guest().principal(),
                    TestRegistrations.brazil(5001),
                    new IdempotencyKey(UUID.randomUUID()),
                    "0".repeat(64),
                    "corr-u4-deletion")));
            deleting.awaitAWaiter();
            deleting.run(() -> jdbc.sql("update app_user set status = 'ANONYMIZED' where user_id = :u")
                    .param("u", deletion.userId())
                    .update());
        }

        assertThatThrownBy(() -> submission.get(WAIT_SECONDS, TimeUnit.SECONDS))
                .hasCauseInstanceOf(UnauthenticatedException.class);
        for (String table : List.of("user_registration", "registration_refusal")) {
            assertThat(jdbc.sql("select count(*) from " + table + " where user_id = :u")
                            .param("u", deletion.userId())
                            .query(Long.class)
                            .single())
                    .as(table)
                    .isZero();
        }
    }

    private UUID seedBotWallet(Deletion deletion) {
        UUID botWallet = UUID.randomUUID();
        jdbc.sql("""
                        insert into bot_wallet_account (bot_wallet_id, tenant_id, user_id, public_address,
                          main_wallet_address, network, created_at)
                        values (:id, :tenant, :user, :address, :main, 'LOCALNET', now())""")
                .param("id", botWallet)
                .param("tenant", deletion.tenantId())
                .param("user", deletion.userId())
                .param("address", SyntheticIds.mint())
                .param("main", deletion.wallet())
                .update();
        return botWallet;
    }

    private void insertWithdrawal(Deletion deletion, UUID botWallet) {
        jdbc.sql("insert into withdrawal (withdrawal_id, tenant_id, bot_wallet_id, kind, lamports, fee_lamports, state,"
                        + " idempotency_key, signing_request_id, next_attempt_at, requested_at, updated_at) values"
                        + " (gen_random_uuid(), :t, :w, 'TOTAL', 1000, 5000, 'REQUESTED', gen_random_uuid(),"
                        + " gen_random_uuid(), now(), now(), now())")
                .param("t", deletion.tenantId())
                .param("w", botWallet)
                .update();
    }

    // ------------------------------------------------------------------ pause points

    private SessionService sessionService(SessionRepository repository) {
        return new SessionService(repository, accessTokens, refreshTokens, sessionSettings, audit, clock);
    }

    /** Waits until another backend of the test database is blocked on a lock (pg_stat_activity), at most 10 s. */
    private void waitUntilBlocked() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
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
        throw new AssertionError("the anonymization never waited for the held lock");
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw new AssertionError("the pause point was never released");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    /** The login reads the account, signals, and waits before going on (before the lock and the session). */
    private record PausingAccounts(AccountRepository delegate, CountDownLatch read, CountDownLatch release)
            implements AccountRepository {
        @Override
        public Optional<Account> findByWallet(String walletAddress) {
            Optional<Account> account = delegate.findByWallet(walletAddress);
            read.countDown();
            await(release);
            return account;
        }

        @Override
        public boolean lockActiveForSession(UUID userId) {
            return delegate.lockActiveForSession(userId);
        }
    }

    /** The refresh locks its session, signals, and waits before reading the account. */
    private record PausingSessions(SessionRepository delegate, CountDownLatch locked, CountDownLatch release)
            implements SessionRepository {
        @Override
        public void insert(Session session) {
            delegate.insert(session);
        }

        @Override
        public Optional<Session> findById(UUID sessionId) {
            return delegate.findById(sessionId);
        }

        @Override
        public Optional<Session> findByRefreshDigestForUpdate(String digest) {
            Optional<Session> session = delegate.findByRefreshDigestForUpdate(digest);
            locked.countDown();
            await(release);
            return session;
        }

        @Override
        public Optional<UUID> findSessionOfUsedDigest(String digest) {
            return delegate.findSessionOfUsedDigest(digest);
        }

        @Override
        public boolean rotate(
                UUID sessionId, String oldDigest, String newDigest, Instant newRefreshExpiresAt, Instant now) {
            return delegate.rotate(sessionId, oldDigest, newDigest, newRefreshExpiresAt, now);
        }

        @Override
        public boolean close(UUID sessionId, SessionState target, Instant now) {
            return delegate.close(sessionId, target, now);
        }

        @Override
        public Optional<SessionAuthView> findAuthView(UUID sessionId) {
            return delegate.findAuthView(sessionId);
        }

        @Override
        public Optional<SessionAuthView> findAuthViewSharingAccount(UUID sessionId) {
            return delegate.findAuthViewSharingAccount(sessionId);
        }
    }
}
