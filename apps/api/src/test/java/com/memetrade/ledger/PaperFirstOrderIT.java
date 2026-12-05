package com.memetrade.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.ledger.api.PaperFirstOrder;
import com.memetrade.ledger.infra.JdbcPaperFirstOrder;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.U5AdminRows;
import com.memetrade.testsupport.U5AdminRows.Guest;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 6 of 261201-bot-delete-discovery U5 (BR4.4; NFR4.10, NFR11.2; scalability-design.md SC-2): the first EXECUTED
 * PAPER order of a bot, one case per status of {@code paper_order}, and the plan of the query on 2,000 orders through
 * the existing index. Every row lives in a transaction that is rolled back.
 */
class PaperFirstOrderIT extends AbstractPostgresIT {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    @Autowired
    private PaperFirstOrder firstOrders;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private U5AdminRows rows;

    @BeforeEach
    void rows() {
        rows = new U5AdminRows(jdbc);
    }

    private void rolledBack(Runnable body) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            body.run();
            status.setRollbackOnly();
        });
    }

    /** FILLED and PARTIALLY_FILLED are executed orders; NOT_FILLED and CLOSE_PENDING are not. */
    @ParameterizedTest
    @CsvSource({"FILLED, true", "PARTIALLY_FILLED, true", "NOT_FILLED, false", "CLOSE_PENDING, false"})
    void onlyAnExecutedOrderIsAFirstOrder(String status, boolean counts) {
        rolledBack(() -> {
            Guest guest = rows.guest(AT);
            UUID bot = rows.createdBot(guest, "PAPER", "DISCOVERY", AT);
            rows.paperOrder(guest, bot, status, AT.plusSeconds(600));

            Map<UUID, Instant> first = firstOrders.firstOrderAt(List.of(bot));

            if (counts) {
                assertThat(first).containsExactlyEntriesOf(Map.of(bot, AT.plusSeconds(600)));
            } else {
                assertThat(first).isEmpty();
            }
        });
    }

    private final List<UUID> seeded = new ArrayList<>();

    /**
     * The 2,000 orders are committed in their own tenant (the planner reads the statistics of committed rows only, and
     * {@code ANALYZE} needs the owner login of the table); no other test reads that tenant.
     */
    @Test
    void theEarliestExecutedOrderOfEachBotIsReadInOneQueryThroughTheIndex() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Guest guest = rows.guest(AT);
            List<UUID> bots = new ArrayList<>();
            for (int index = 0; index < 20; index++) {
                bots.add(rows.createdBot(guest, "PAPER", "DISCOVERY", AT));
            }
            rows.paperOrder(guest, bots.get(0), "NOT_FILLED", AT.plusSeconds(10));
            rows.paperOrder(guest, bots.get(0), "FILLED", AT.plusSeconds(20));
            jdbc.sql("""
                            insert into paper_account (bot_id, tenant_id, owner_user_id, status, created_at)
                            select unnest(cast(:bots as uuid[])), :t, :u, 'OPEN', :at
                            on conflict (bot_id) do nothing""")
                    .param("bots", bots.toArray(UUID[]::new))
                    .param("t", guest.tenantId())
                    .param("u", guest.userId())
                    .param("at", Timestamp.from(AT))
                    .update();
            jdbc.sql("""
                            insert into paper_order (order_id, tenant_id, owner_user_id, bot_id, decision_id,
                              idempotency_key, content_digest, kind, side, chain, token_mint, requested_quantity,
                              limits_version, status, created_at)
                            select gen_random_uuid(), :t, :u, (cast(:bots as uuid[]))[1 + (n % 20)],
                              gen_random_uuid(), 'u5-plan-' || gen_random_uuid(), repeat('0', 64), 'TRADE', 'BUY',
                              'solana', 'U5PlanMint' || n, 1, 1, 'FILLED',
                              cast(:at as timestamptz) + make_interval(mins => n)
                            from generate_series(1, 2000) as n""")
                    .param("t", guest.tenantId())
                    .param("u", guest.userId())
                    .param("bots", bots.toArray(UUID[]::new))
                    .param("at", Timestamp.from(AT.plusSeconds(3600)))
                    .update();

            seeded.addAll(bots);
        });
        AbstractPostgresIT.connect(AbstractPostgresIT.OWNER)
                .sql("analyze paper_order")
                .update();
        List<UUID> bots = seeded;

        Map<UUID, Instant> first = firstOrders.firstOrderAt(bots);

        assertThat(first).hasSize(20).containsEntry(bots.get(0), AT.plusSeconds(20));
        rolledBack(() -> {
            jdbc.sql("set local enable_seqscan = off").update();
            String plan = String.join(
                    "\n",
                    jdbc.sql("explain " + JdbcPaperFirstOrder.FIRST_ORDER_SQL)
                            .param("ids", bots.toArray(UUID[]::new))
                            .query(String.class)
                            .list());
            assertThat(plan).contains("paper_order_bot_created_idx").doesNotContain("Seq Scan on paper_order");
        });
    }
}
