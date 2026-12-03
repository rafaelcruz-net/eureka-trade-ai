package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.PaperEnums.OrderSide;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.U5Bots;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2, Step 14 (PD-3; NFR4.3): the time of the deletion and of the undo of a PAPER bot
 * STOPPED with orders, on the real PostgreSQL: 20 warm-ups discarded, then 200 measures of each route. The p95 is only
 * recorded in the log (the target is 300 ms, with no gate on time); the test fails only on a wrong answer.
 */
class BotDeletionTimingIT extends AbstractU5IT {

    private static final Logger log = LoggerFactory.getLogger(BotDeletionTimingIT.class);

    private static final int WARM_UP = 20;
    private static final int MEASURED = 200;

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private com.memetrade.bots.infra.JdbcBotRepository bots;

    @Autowired
    private PaperExecution paperExecution;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void theP95OfTheDeletionAndOfTheUndoIsRecorded() throws Exception {
        Principal person = newPerson();
        UUID botId = stoppedWithOrders(person);
        List<Long> deletes = new ArrayList<>();
        List<Long> undos = new ArrayList<>();

        for (int i = 0; i < WARM_UP + MEASURED; i++) {
            long start = System.nanoTime();
            String deleted = deletions
                    .delete(person, botId, Optional.empty(), U5Bots.key())
                    .body();
            long deleteNanos = System.nanoTime() - start;
            start = System.nanoTime();
            int undone = deletions.undo(person, botId, U5Bots.key()).status();
            long undoNanos = System.nanoTime() - start;
            assertThat(deleted).contains("MARKED");
            assertThat(undone).isEqualTo(200);
            if (i >= WARM_UP) {
                deletes.add(deleteNanos);
                undos.add(undoNanos);
            }
        }

        log.info(
                "event=BOT_DELETION_TIMING deleteP95Millis={} undoP95Millis={} targetMillis=300",
                p95(deletes) / 1_000_000.0,
                p95(undos) / 1_000_000.0);
        assertThat(deletes).hasSize(MEASURED);
    }

    private UUID stoppedWithOrders(Principal person) {
        U5Bots fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
        TokenId token = newToken();
        UUID botId = fixtures.active(person, token, U5Bots.wideLimits());
        market.values().set(token, "1.00", "100000000", 6);
        CycleAuthContext.as(person, () -> new TransactionTemplate(transactionManager)
                .execute(status -> paperExecution.execute(
                        new PaperExecution.PaperOrderRequest(
                                botId,
                                UUID.randomUUID(),
                                OrderSide.BUY,
                                token.chain(),
                                token.mint(),
                                new BigDecimal("50"),
                                1),
                        "test-buy:" + UUID.randomUUID())));
        fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));
        fixtures.as(person, () -> commands.stop(person, botId, U5Bots.key()));
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(com.memetrade.bots.api.BotState.STOPPED);
        return botId;
    }

    private static long p95(List<Long> samples) {
        List<Long> sorted = new ArrayList<>(samples);
        Collections.sort(sorted);
        return sorted.get((int) Math.ceil(sorted.size() * 0.95) - 1);
    }
}
