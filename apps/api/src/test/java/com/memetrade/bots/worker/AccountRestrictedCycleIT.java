package com.memetrade.bots.worker;

import static com.memetrade.testsupport.U5Cycles.buySignal;
import static com.memetrade.testsupport.U5Cycles.flat;
import static com.memetrade.testsupport.U5Cycles.orders;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import com.memetrade.identity.domain.standing.AccountHold;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import com.memetrade.testsupport.HeldAccount;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U4, Step 9, written before the code (BR5.1, BR5.2, BR5.6 to BR5.8; NFR4.3, NFR5.3, NFR7.6,
 * NFR7.8, NFR8.4; RD-2, RD-3): the PAPER cycle of an account that is pending, refused, or being refused at that moment.
 */
@Import(CountingDataSourceConfig.class)
class AccountRestrictedCycleIT extends AbstractU5WorkerIT {

    private static final Instant SLOT = Instant.parse("2026-10-28T12:05:00Z");
    private static final Duration FIVE_MINUTES = Duration.ofMinutes(5);

    @Autowired
    private CycleRunner cycles;

    @Autowired
    private LockOrder locks;

    @Autowired
    private AccountHold accounts;

    @Autowired
    private RefusalStore refusals;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private AccountStandings standings;

    @AfterEach
    void readable() {
        reset(standings);
    }

    @Test
    void aRefusedAccountDoesNotBuyAndItsBotKeepsRunning() {
        Bot bot = bot(newPerson(), newToken());
        TestStandings.makeRefused(jdbc, bot.person().tenantId(), bot.person().userId());

        CycleResult result = buyAt(SLOT, bot);

        assertThat(result.outcome()).contains("REJECTED");
        assertThat(orders(jdbc, bot.id())).isZero();
        assertThat(jdbc.sql("select reasons from order_rejection where bot_id = :bot")
                        .param("bot", bot.id())
                        .query(String.class)
                        .list())
                .containsExactly("ACCOUNT_RESTRICTED");
        assertThat(fixtures.bot(bot.person(), bot.id()).status().state()).isEqualTo(BotState.ACTIVE);
    }

    @Test
    void aPendingAccountBuys() {
        Bot bot = bot(newPerson(), newToken());
        TestStandings.makePending(jdbc, bot.person().userId());

        assertThat(buyAt(SLOT, bot).outcome()).contains("FILLED");
    }

    @Test
    void theSaleOfARefusedAccountLeavesAlsoWithTheReadFailing() {
        Bot bot = bot(newPerson(), newToken());
        buyAt(SLOT, bot);
        TestStandings.makeRefused(jdbc, bot.person().tenantId(), bot.person().userId());
        failTheRead();

        assertThat(sellAt(SLOT.plus(FIVE_MINUTES), bot).outcome()).contains("FILLED");
    }

    /** RD-3: without an answer about the standing, the cycle of a buy is undone, and the next one tries again. */
    @Test
    void aBuyWithoutAnAnswerIsUndoneAndTheNextCycleBuys() {
        Bot bot = bot(newPerson(), newToken());
        failTheRead();

        assertThat(buyAt(SLOT, bot).kind()).isEqualTo(CycleResult.Kind.FAILED);
        assertThat(orders(jdbc, bot.id())).isZero();
        reset(standings);
        assertThat(buyAt(SLOT.plus(FIVE_MINUTES), bot).outcome()).contains("FILLED");
    }

    /** NFR5.3: the row of the account held for longer than the wait; the sale leaves in the next cycle. */
    @Test
    void withTheAccountHeldInOneCycleTheSaleLeavesInTheNext() {
        Bot bot = bot(newPerson(), newToken());
        buyAt(SLOT, bot);
        try (HeldAccount held =
                HeldAccount.exclusively(transactionManager, jdbc, bot.person().userId())) {
            assertThat(sellAt(SLOT.plus(FIVE_MINUTES), bot).kind()).isEqualTo(CycleResult.Kind.FAILED);
        }

        assertThat(sellAt(SLOT.plus(FIVE_MINUTES.multipliedBy(2)), bot).outcome())
                .contains("FILLED");
    }

    /** NFR7.8: what one cycle holds of the account does not stop the cycle of another bot of the same person. */
    @Test
    void twoBotsOfOnePersonDoNotWaitForEachOther() {
        Principal person = newPerson();
        Bot bot = bot(person, newToken());
        try (HeldAccount otherCycle = HeldAccount.shared(transactionManager, jdbc, person.userId())) {
            assertThat(buyAt(SLOT, bot).outcome()).contains("FILLED");
        }
    }

    /** BR5.8, NFR8.4: the buyer that waited for a refusal in progress sees it. */
    @Test
    void aCycleThatWaitedForARefusalInProgressDoesNotBuy() {
        Bot bot = bot(newPerson(), newToken());
        atCycleOf(SLOT);
        buySignal(market, assessments, bot.token(), SLOT);
        HeldAccount refusal = HeldAccount.nothingYet(transactionManager, jdbc);
        CompletableFuture<CycleResult> cycle;
        try (refusal) {
            refusal.run(() -> refuse(bot.person()));
            cycle = CompletableFuture.supplyAsync(() -> cycles.run(bot.ref(), SLOT));
            refusal.awaitAWaiter();
        }

        assertThat(cycle.join().outcome()).contains("REJECTED");
        assertThat(orders(jdbc, bot.id())).isZero();
    }

    /** RD-2: several bots of the account without a pause between their cycles; the refusal still enters in its wait. */
    @Test
    void aRefusalEntersWhileSeveralBotsOfTheAccountRunNonStop() throws Exception {
        Principal person = newPerson();
        List<Bot> running = new ArrayList<>();
        for (int i = 0; i < 3; i++) { // As many as a person may have active.
            running.add(bot(person, newToken()));
        }
        atCycleOf(SLOT);
        for (Bot bot : running) {
            flat(market, assessments, bot.token(), SLOT, "1.00", "100000000");
        }
        AtomicBoolean stop = new AtomicBoolean();
        CountDownLatch warm = new CountDownLatch(running.size() * 5);
        ExecutorService pool = Executors.newFixedThreadPool(running.size());
        try {
            List<Future<?>> loops = new ArrayList<>();
            for (Bot bot : running) {
                loops.add(pool.submit(() -> {
                    for (Instant slot = SLOT; !stop.get(); slot = slot.plusMillis(1)) {
                        cycles.run(bot.ref(), slot);
                        warm.countDown();
                    }
                }));
            }
            assertThat(warm.await(60, TimeUnit.SECONDS)).isTrue();

            new TransactionTemplate(transactionManager).executeWithoutResult(status -> refuse(person));

            assertThat(standings.standing(person.tenantId(), person.userId()).botsMayBuy())
                    .isFalse();
            stop.set(true);
            for (Future<?> loop : loops) {
                loop.get(30, TimeUnit.SECONDS);
            }
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
    }

    /** NFR7.6, PD-3: two trips more for a buy, one for a sell. */
    @Test
    void aBuyMakesTwoTripsMoreAndASellOne() {
        Bot bot = bot(newPerson(), newToken());

        CountingDataSourceConfig.LOG.clear();
        buyAt(SLOT, bot);
        assertThat(CountingDataSourceConfig.LOG.count("app_user u")).isEqualTo(2);

        CountingDataSourceConfig.LOG.clear();
        assertThat(sellAt(SLOT.plus(FIVE_MINUTES), bot).outcome()).contains("FILLED");
        assertThat(CountingDataSourceConfig.LOG.count("app_user u")).isEqualTo(1);
    }

    /** RD-2: the account comes first; asking for it after the bot is a programming error. */
    @Test
    void theAccountAfterTheBotIsRefusedBeforeAnyLock() {
        Bot bot = bot(newPerson(), newToken());

        assertThatThrownBy(() -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                    locks.lockBot(bot.id(), bot.ref().scope());
                    locks.lockAccountShared(bot.ref().scope());
                }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ACCOUNT");
    }

    // ----- helpers -----

    private record Bot(UUID id, Principal person, TokenId token) {
        BotRef ref() {
            return new BotRef(id, TenantScope.of(person));
        }
    }

    private Bot bot(Principal person, TokenId token) {
        return new Bot(fixtures.active(person, token, U5Bots.wideLimits()), person, token);
    }

    private CycleResult buyAt(Instant slot, Bot bot) {
        atCycleOf(slot);
        buySignal(market, assessments, bot.token(), slot);
        return cycles.run(bot.ref(), slot);
    }

    private CycleResult sellAt(Instant slot, Bot bot) {
        atCycleOf(slot);
        flat(market, assessments, bot.token(), slot, "1.20", "100000000");
        return cycles.run(bot.ref(), slot);
    }

    private void atCycleOf(Instant slot) {
        clock.set(slot.plusSeconds(60));
    }

    /** What the refusal of a registration does to the account, inside the transaction of the caller. */
    private void refuse(Principal person) {
        accounts.holdExclusively(person.tenantId(), person.userId());
        TestStandings.makePending(jdbc, person.userId()); // Only a person without a registration is refused.
        refusals.save(person.tenantId(), person.userId(), RegistrationRefusal.CPF_IN_USE, clock.instant());
    }

    private void failTheRead() {
        AccountStandings real = AopTestUtils.getUltimateTargetObject(standings);
        doThrow(new AccountStandingUnavailable("synthetic")).when(real).standing(any(), any());
    }
}
