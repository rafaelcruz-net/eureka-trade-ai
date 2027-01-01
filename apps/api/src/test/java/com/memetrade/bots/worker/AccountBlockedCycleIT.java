package com.memetrade.bots.worker;

import static com.memetrade.testsupport.U5Cycles.buySignal;
import static com.memetrade.testsupport.U5Cycles.flat;
import static com.memetrade.testsupport.U5Cycles.orders;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.bots.api.AccountBotRelease;
import com.memetrade.bots.api.BotAdministration;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.api.PauseReason;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.standing.AccountBlockService;
import com.memetrade.identity.domain.standing.AccountBlockStore;
import com.memetrade.identity.domain.standing.AccountHold;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.U5Bots;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U7, written before the code (BR1.1, BR2.4, BR2.5, BR3.3, BR3.4; NFR8.2, NFR8.3,
 * NFR8.6, NFR8.11): the block of an account whose bots run, and its end. Here with the registration on; {@link
 * AccountBlockedCycleOffIT} repeats everything with it off.
 */
class AccountBlockedCycleIT extends AbstractU5WorkerIT {

    private static final Instant SLOT = Instant.parse("2026-10-28T12:05:00Z");

    @Autowired
    private CycleRunner cycles;

    @Autowired
    private AccountStandings standings;

    @Autowired
    private AccountHold accounts;

    @Autowired
    private AccountBlockStore store;

    @Autowired
    private AuditEventPublisher audit;

    @Autowired
    private LockOrder locks;

    @Autowired
    private AccountBotRelease release;

    @Autowired
    private BotAdministration administration;

    @Autowired
    private MidnightJob midnight;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    /** Without a pause between the cycles, which is worse than production, the block still enters in its wait of 2 s. */
    @Test
    void aBlockEntersWhileFourBotsOfTheAccountRunNonStop() throws Exception {
        Principal person = newPerson();
        List<Running> running = fourActiveBots(person);
        clock.set(SLOT.plusSeconds(60));
        for (Running bot : running) {
            flat(market, assessments, bot.token(), SLOT, "1.00", "100000000");
        }
        AtomicBoolean stop = new AtomicBoolean();
        CountDownLatch warm = new CountDownLatch(running.size() * 5);
        ExecutorService pool = Executors.newFixedThreadPool(running.size());
        try {
            List<Future<?>> loops = new ArrayList<>();
            for (Running bot : running) {
                loops.add(pool.submit(() -> {
                    for (Instant slot = SLOT; !stop.get(); slot = slot.plusMillis(1)) {
                        cycles.run(bot.ref(), slot);
                        warm.countDown();
                    }
                }));
            }
            assertThat(warm.await(60, TimeUnit.SECONDS)).isTrue();

            AccountBlocks.Outcome outcome = new TransactionTemplate(transactionManager)
                    .execute(status -> blocks().block(
                                    person.userId(), TestStandings.BLOCK_REASON, administratorOf(person), "corr"));

            assertThat(outcome).isEqualTo(new AccountBlocks.Outcome.Changed(person.tenantId()));
            assertThat(standings.standing(person.tenantId(), person.userId())).isEqualTo(AccountStanding.BLOCKED);
            stop.set(true);
            for (Future<?> loop : loops) {
                loop.get(30, TimeUnit.SECONDS);
            }
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
    }

    /** BR3.3: the only reason is the account, and the bot goes on: a block pauses nobody. */
    @Test
    void aBlockedAccountDoesNotBuyAndItsBotKeepsRunning() {
        Running bot = running(newPerson());
        block(bot.person());

        assertThat(buyAt(SLOT, bot).outcome()).contains("REJECTED");

        assertThat(orders(jdbc, bot.id())).isZero();
        assertThat(jdbc.sql("select reasons from order_rejection where bot_id = :bot")
                        .param("bot", bot.id())
                        .query(String.class)
                        .list())
                .containsExactly("ACCOUNT_RESTRICTED");
        assertThat(fixtures.bot(bot.person(), bot.id()).status()).isEqualTo(BotStatus.of(BotState.ACTIVE));
    }

    /** BR3.4: the target (up) and the stop (down) of a bot with a position. */
    @ParameterizedTest
    @ValueSource(strings = {"1.20", "0.80"})
    void theTargetAndTheStopOfABlockedAccountSell(String price) {
        Running bot = running(newPerson());
        assertThat(buyAt(SLOT, bot).outcome()).contains("FILLED");
        block(bot.person());
        Instant next = SLOT.plus(Duration.ofMinutes(5));

        clock.set(next.plusSeconds(60));
        flat(market, assessments, bot.token(), next, price, "100000000");

        assertThat(cycles.run(bot.ref(), next).outcome()).contains("FILLED");
    }

    /** NFR8.2: the block was first; the cycle that waited for it does not buy. */
    @Test
    void aCycleThatWaitedForABlockInProgressDoesNotBuy() {
        Running bot = running(newPerson());
        clock.set(SLOT.plusSeconds(60));
        buySignal(market, assessments, bot.token(), SLOT);
        CompletableFuture<CycleResult> cycle;
        try (HeldAccount block = HeldAccount.nothingYet(transactionManager, jdbc)) {
            block.run(() -> TestStandings.blockHoldingTheAccount(
                    jdbc, bot.person().tenantId(), bot.person().userId()));
            cycle = CompletableFuture.supplyAsync(() -> cycles.run(bot.ref(), SLOT));
            block.awaitAWaiter();
        }

        assertThat(cycle.join().outcome()).contains("REJECTED");
        assertThat(orders(jdbc, bot.id())).isZero();
    }

    /** NFR8.2: the cycle was first; the block is only confirmed after what it bought. */
    @Test
    void aBlockWaitsForTheCycleThatIsBuying() {
        Principal person = newPerson();
        CompletableFuture<AccountBlocks.Outcome> block;
        try (HeldAccount cycle = HeldAccount.nothingYet(transactionManager, jdbc)) {
            cycle.run(() -> locks.lockAccountShared(TenantScope.of(person)));
            block = CompletableFuture.supplyAsync(
                    () -> new TransactionTemplate(transactionManager).execute(status -> blocks().block(
                                    person.userId(), TestStandings.BLOCK_REASON, administratorOf(person), "corr")));
            cycle.awaitAWaiter();
            assertThat(standings.standing(person.tenantId(), person.userId())).isEqualTo(AccountStanding.ACTIVE);
        }
        assertThat(block.join()).isEqualTo(new AccountBlocks.Outcome.Changed(person.tenantId()));
    }

    /** NFR8.3: the cycle that runs when the block leaves ends first; its bot is then paused like the others. */
    @Test
    void theUnblockWaitsForACycleInProgressAndThenPausesItsBot() {
        Principal person = newPerson();
        UUID botId = fixtures.active(person, newToken());
        block(person);
        CompletableFuture<Integer> unblock;
        try (HeldAccount cycle = HeldAccount.shared(transactionManager, jdbc, person.userId())) {
            unblock = CompletableFuture.supplyAsync(() -> unblock(person));
            cycle.awaitAWaiter();
            assertThat(fixtures.bot(person, botId).status()).isEqualTo(BotStatus.of(BotState.ACTIVE));
        }

        assertThat(unblock.join()).isEqualTo(1);
        assertThat(fixtures.bot(person, botId).status())
                .isEqualTo(BotStatus.of(BotState.PAUSED, PauseReason.ADMIN_RELEASED));
    }

    /** NFR8.3: a resume and an unblock, whoever is first: both end, and the last one to write is what stays. */
    @Test
    void aResumeAtTheSameTimeEndsBeforeOrAfterTheUnblock() {
        for (int round = 0; round < 10; round++) {
            Principal person = newPerson();
            UUID botId = fixtures.active(person, newToken());
            fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));
            block(person);

            List<Concurrently.Outcome<Object>> outcomes = Concurrently.run(
                    () -> unblock(person),
                    () -> fixtures.as(person, () -> commands.resume(person, botId, U5Bots.key())));

            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            assertThat(fixtures.bot(person, botId).status())
                    .isIn(BotStatus.of(BotState.ACTIVE), BotStatus.of(BotState.PAUSED, PauseReason.ADMIN_RELEASED));
            assertThat(OutboxEvents.count(jdbc, "BOT_RESUMED", "bot:" + botId)).isOne();
        }
    }

    /** NFR8.3, NFR8.11: whoever is first, the kill switch and the unblock leave both reasons. */
    @Test
    void theKillSwitchAtTheSameTimeLeavesBothReasonsAndItsEndActivatesNothing() {
        Principal person = newPerson();
        UUID botId = fixtures.active(person, newToken());
        block(person);
        try {
            List<Concurrently.Outcome<Object>> outcomes =
                    Concurrently.run(() -> unblock(person), () -> administration.applySystemPause("kill-on"));

            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            assertThat(fixtures.bot(person, botId).status())
                    .isEqualTo(BotStatus.of(BotState.PAUSED, PauseReason.SYSTEM, PauseReason.ADMIN_RELEASED));
        } finally {
            administration.liftSystemPause("kill-off");
        }
        assertThat(fixtures.bot(person, botId).status())
                .isEqualTo(BotStatus.of(BotState.PAUSED, PauseReason.ADMIN_RELEASED));
    }

    /** NFR8.11: the turn of the day takes only the daily loss; the person resumes, and only then the bot runs. */
    @Test
    void theTurnOfTheDayActivatesNothingAndThePersonResumes() {
        Principal person = newPerson();
        UUID botId = fixtures.active(person, newToken());
        jdbc.sql("update bot set state = 'PAUSED', pause_reasons = 'DAILY_LOSS' where bot_id = :bot")
                .param("bot", botId)
                .update();
        block(person);
        unblock(person);

        clock.set(Instant.parse("2026-10-29T00:00:00Z"));
        midnight.runOnce();

        assertThat(fixtures.bot(person, botId).status())
                .isEqualTo(BotStatus.of(BotState.PAUSED, PauseReason.ADMIN_RELEASED));
        fixtures.as(person, () -> commands.resume(person, botId, U5Bots.key()));
        assertThat(fixtures.bot(person, botId).status()).isEqualTo(BotStatus.of(BotState.ACTIVE));
    }

    // ----- helpers -----

    private Running running(Principal person) {
        TokenId token = newToken();
        return new Running(fixtures.active(person, token, U5Bots.wideLimits()), person, token);
    }

    private CycleResult buyAt(Instant slot, Running bot) {
        clock.set(slot.plusSeconds(60));
        buySignal(market, assessments, bot.token(), slot);
        return cycles.run(bot.ref(), slot);
    }

    private void block(Principal person) {
        TestStandings.block(jdbc, person.tenantId(), person.userId());
    }

    /** The unblock as the api does it: the account and the block first, then the bots, in one transaction. */
    private int unblock(Principal person) {
        Integer paused = new TransactionTemplate(transactionManager).execute(status -> {
            assertThat(blocks().unblock(person.userId(), administratorOf(person), "corr"))
                    .isEqualTo(new AccountBlocks.Outcome.Changed(person.tenantId()));
            return release.pauseForRelease(person.tenantId(), person.userId());
        });
        return paused;
    }

    /** Any account will do for the foreign key; the role is what the interface asks. */
    private static Principal administratorOf(Principal person) {
        return new Principal(person.tenantId(), person.userId(), Role.ADMIN);
    }

    private record Running(UUID id, Principal person, TokenId token) {
        BotRef ref() {
            return new BotRef(id, TenantScope.of(person));
        }
    }

    /** One more than a person may start: the first is paused while the fourth starts, and is set active again. */
    private List<Running> fourActiveBots(Principal person) {
        List<Running> bots = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (i == 3) {
                UUID first = bots.getFirst().id();
                fixtures.as(person, () -> commands.pause(person, first, U5Bots.key()));
            }
            bots.add(running(person));
        }
        jdbc.sql("update bot set state = 'ACTIVE', pause_reasons = '' where bot_id = :bot")
                .param("bot", bots.getFirst().id())
                .update();
        return bots;
    }

    /** The interface is of the api process only; here it is put together with what the worker has. */
    private AccountBlocks blocks() {
        AdminAccess admins = mock(AdminAccess.class);
        when(admins.isAdministrator(any())).thenReturn(true);
        return new AccountBlockService(admins, accounts, store, body -> "unused", audit, clock);
    }
}
