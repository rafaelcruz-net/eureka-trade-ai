package com.memetrade.ledger.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperCountRead;
import com.memetrade.pnl.PnlViewsRows;
import com.memetrade.testsupport.AbstractU7IT;
import com.memetrade.testsupport.SyntheticIds;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261216-web-canvas-fidelity U3, Step 3 (test BEFORE the code: ledger of the financial core; F2; BR3.6, BR3.5;
 * NFR8.19, NFR8.21): the number of PAPER executions of the person in the period, read by the public read model of the
 * ledger on the real PostgreSQL. Known results: none, inside and outside the window ({@code [from, to)}: the start in,
 * the end out), ALL, the execution of a deleted bot counts, and the executions of another person, of another tenant and
 * the REAL orders never count. Every test creates its own people and bots.
 */
class PaperExecutionCountIT extends AbstractU7IT {

    private static final Instant T0 = Instant.parse("2026-12-10T09:00:00Z");

    @Autowired
    private LedgerReadModel readModel;

    @Test
    void aPersonWithoutExecutionsHasZeroInAllAndInARange() {
        Principal person = newPerson();

        assertThat(readModel.paperExecutionCount(
                        person.tenantId(), person.userId(), Optional.empty(), Optional.empty()))
                .isEqualTo(new PaperCountRead.Available(0));
        assertThat(readModel.paperExecutionCount(
                        person.tenantId(), person.userId(), Optional.of(T0), Optional.of(T0.plusSeconds(3_600))))
                .isEqualTo(new PaperCountRead.Available(0));
    }

    @Test
    void theRangeCountsTheStartAndLeavesTheEndOutWhileAllCountsEverything() {
        Principal person = newPerson();
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID bot = rows.paperBot(person.tenantId(), person.userId(), "A", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), bot, T0.minusSeconds(1), "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), bot, T0, "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), bot, T0.plusSeconds(1_800), "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), bot, T0.plusSeconds(3_599), "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), bot, T0.plusSeconds(3_600), "1.000000", "0.010000");

        PaperCountRead range = readModel.paperExecutionCount(
                person.tenantId(), person.userId(), Optional.of(T0), Optional.of(T0.plusSeconds(3_600)));
        PaperCountRead all =
                readModel.paperExecutionCount(person.tenantId(), person.userId(), Optional.empty(), Optional.empty());

        assertThat(range).isEqualTo(new PaperCountRead.Available(3));
        assertThat(all).isEqualTo(new PaperCountRead.Available(5));
    }

    @Test
    void theExecutionsOfADeletedBotStillCount() {
        Principal person = newPerson();
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID kept = rows.paperBot(person.tenantId(), person.userId(), "A", PnlViewsRows.STRATEGY);
        UUID deleted = rows.paperBot(person.tenantId(), person.userId(), "B", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), kept, T0, "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), deleted, T0.plusSeconds(60), "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), deleted, T0.plusSeconds(120), "1.000000", "0.010000");
        jdbc.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                          market, actor_user_id)
                        values (:bot, :tenant, :at, :deadline, 'STOPPED', 'PAPER', :user)""")
                .param("bot", deleted)
                .param("tenant", person.tenantId())
                .param("at", Timestamp.from(T0.plusSeconds(600)))
                .param("deadline", Timestamp.from(T0.plusSeconds(1_200)))
                .param("user", person.userId())
                .update();

        assertThat(readModel.paperExecutionCount(
                        person.tenantId(), person.userId(), Optional.empty(), Optional.empty()))
                .isEqualTo(new PaperCountRead.Available(3));
    }

    @Test
    void theExecutionsOfAnotherPersonOfAnotherTenantAndTheRealOrdersNeverCount() {
        Principal person = newPerson();
        Principal other = newPerson();
        Principal neighbour = samePersonTenant(person);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID own = rows.paperBot(person.tenantId(), person.userId(), "A", PnlViewsRows.STRATEGY);
        UUID theirs = rows.paperBot(other.tenantId(), other.userId(), "B", PnlViewsRows.STRATEGY);
        UUID next = rows.paperBot(neighbour.tenantId(), neighbour.userId(), "C", PnlViewsRows.STRATEGY);
        UUID real = rows.realBot(person.tenantId(), person.userId(), "R", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), own, T0, "1.000000", "0.010000");
        rows.paperFill(other.tenantId(), other.userId(), theirs, T0, "1.000000", "0.010000");
        rows.paperFill(other.tenantId(), other.userId(), theirs, T0, "1.000000", "0.010000");
        rows.paperFill(neighbour.tenantId(), neighbour.userId(), next, T0, "1.000000", "0.010000");
        realOrder(person, real, T0);

        assertThat(readModel.paperExecutionCount(
                        person.tenantId(), person.userId(), Optional.empty(), Optional.empty()))
                .isEqualTo(new PaperCountRead.Available(1));
        assertThat(readModel.paperExecutionCount(other.tenantId(), person.userId(), Optional.empty(), Optional.empty()))
                .as("the person of another tenant: nothing")
                .isEqualTo(new PaperCountRead.Available(0));
        assertThat(readModel.paperExecutionCount(
                        person.tenantId(), person.userId(), Optional.of(T0), Optional.of(T0.plus(Duration.ofDays(1)))))
                .isEqualTo(new PaperCountRead.Available(1));
    }

    private void realOrder(Principal person, UUID bot, Instant at) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        insert into real_order (real_order_id, tenant_id, user_id, bot_id, origin, idempotency_key,
                          side, mint, input_lamports, operation_mode, signing_mode, max_slippage_bps, reason, state,
                          tx_signature, created_at, updated_at)
                        values (:id, :t, :u, :b, 'BOT', :key, 'BUY', :mint, 1000, 'AUTO_FULL', 'AUTO_FULL', 100,
                          'teste', 'CONFIRMED', :sig, :at, :at)""")
                .param("id", id)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("b", bot)
                .param("key", "u3-count:" + id)
                .param("mint", SyntheticIds.mint())
                .param("sig", SyntheticIds.signature())
                .param("at", Timestamp.from(at))
                .update();
    }
}
