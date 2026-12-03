package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.JdbcBotDeletionRepository;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2, Step 13 (BR2.2, BR4.3, BR4.4; RD-2; NFR10.3; AC2.6.1, AC2.6.2): only the first write
 * wins. Fifty rounds, two threads and two connections released together by a barrier:
 *
 * <ul>
 *   <li>the deletion against the activation: the bot ends EITHER marked and VALIDATED OR active and unmarked, never
 *       both;
 *   <li>the deletion against the start of a cycle, which takes the lock of the bot exactly like {@code CycleRunner} (the
 *       same {@code LockOrder.lockBot}, then the mark under the lock) and holds it while it decides: either the cycle
 *       saw no mark and the deletion got {@code 409 BOT_CONFLICT}, or the deletion marked first and the cycle saw the
 *       mark (it is skipped; {@code CycleSkipsDeletedBotTest} covers the runner itself). A marked bot never gets a
 *       cycle that went on.
 * </ul>
 */
class BotDeletionRaceIT extends AbstractU5IT {

    private static final int ROUNDS = 50;

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private JdbcBotRepository bots;

    @Autowired
    private JdbcBotDeletionRepository marks;

    @Autowired
    private LockOrder locks;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private U5Bots fixtures;

    @BeforeEach
    void fixtures() {
        fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
    }

    @Test
    void theDeletionAgainstTheActivationHasExactlyOneWinnerFiftyTimes() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            Principal person = newPerson();
            UUID botId = fixtures.validated(person, newToken());
            CyclicBarrier barrier = new CyclicBarrier(2);

            CompletableFuture<Boolean> deleted = async(barrier, () -> {
                try {
                    deletions.delete(person, botId, Optional.empty(), U5Bots.key());
                    return true;
                } catch (BotRuleViolation | BotDeletionRefused lost) {
                    return false;
                }
            });
            CompletableFuture<Boolean> started = async(barrier, () -> {
                try {
                    fixtures.as(person, () -> commands.start(person, botId, U5Bots.key()));
                    return true;
                } catch (BotRuleViolation lost) {
                    return false;
                }
            });

            boolean marked = deleted.get(10, TimeUnit.SECONDS);
            boolean active = started.get(10, TimeUnit.SECONDS);
            BotState state = fixtures.bot(person, botId).status().state();
            boolean hasMark = marks.isMarked(botId, person.tenantId());

            assertThat(marked ^ active).as("round %d: exactly one wins", round).isTrue();
            assertThat(hasMark).isEqualTo(marked);
            assertThat(state).isEqualTo(marked ? BotState.VALIDATED : BotState.ACTIVE);
        }
    }

    @Test
    void theDeletionAgainstTheStartOfACycleHasExactlyOneWinnerFiftyTimes() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            Principal person = newPerson();
            UUID botId = fixtures.validated(person, newToken());
            TenantScope scope = TenantScope.of(person);
            CyclicBarrier barrier = new CyclicBarrier(2);

            CompletableFuture<Boolean> deleted = async(barrier, () -> {
                try {
                    deletions.delete(person, botId, Optional.empty(), U5Bots.key());
                    return true;
                } catch (BotRuleViolation lost) {
                    return false;
                }
            });
            CompletableFuture<Boolean> cycleWentOn =
                    async(barrier, () -> new TransactionTemplate(transactionManager).execute(status -> {
                        locks.applyCycleTimeouts();
                        locks.lockBot(botId, scope).orElseThrow();
                        boolean sawTheMark = marks.isMarked(botId, person.tenantId());
                        if (!sawTheMark) {
                            // The cycle decides while it holds the lock of the bot.
                            jdbc.sql("select pg_sleep(0.02)").query().listOfRows();
                        }
                        return !sawTheMark;
                    }));

            boolean marked = deleted.get(10, TimeUnit.SECONDS);
            boolean went = cycleWentOn.get(10, TimeUnit.SECONDS);

            assertThat(marked ^ went).as("round %d: exactly one wins", round).isTrue();
            assertThat(marks.isMarked(botId, person.tenantId())).isEqualTo(marked);
        }
    }

    /** Two threads of its own: the common pool may have a single thread, which would never pass the barrier. */
    private final java.util.concurrent.ExecutorService racers = java.util.concurrent.Executors.newFixedThreadPool(2);

    @org.junit.jupiter.api.AfterEach
    void stopTheRacers() {
        racers.shutdownNow();
    }

    private <T> CompletableFuture<T> async(CyclicBarrier barrier, Supplier<T> work) {
        return CompletableFuture.supplyAsync(
                () -> {
                    try {
                        barrier.await(5, TimeUnit.SECONDS);
                    } catch (Exception broken) {
                        throw new IllegalStateException("The barrier of the race broke", broken);
                    }
                    return work.get();
                },
                racers);
    }
}
