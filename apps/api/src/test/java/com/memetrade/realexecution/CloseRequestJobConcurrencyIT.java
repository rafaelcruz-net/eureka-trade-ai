package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.realexecution.api.PositionClose;
import com.memetrade.realexecution.api.PositionExitGuard;
import com.memetrade.realexecution.infra.CloseRequestJob;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.OutboxEvents;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 7, written BEFORE the code (reliability-design.md RD-2; NFR4.14): the job is safe
 * in several instances. Two instances over the same request create one sale per item and one single finished event; a
 * lease that expired (an instance that died) is taken over; the read of the quantity of the bot never runs inside a
 * transaction.
 */
class CloseRequestJobConcurrencyIT extends AbstractRealCloseIT {

    private static final PositionExitGuard READY = (tenant, user, mint) -> PositionExitGuard.ExitRelease.READY;

    @Test
    void twoInstancesOverTheSameRequestCreateOneSalePerItemAndOneFinishedEvent() {
        Stopped stopped = stoppedWith(UNITS);
        String second = token("0.0002", 6, 5);
        stopped.seed().buy(stopped.botId(), second, UNITS, 100_000_000L, 5_000);
        UUID requestId = request(
                stopped.setup(),
                stopped.botId(),
                List.of(new PositionClose.Item(stopped.mint(), UNITS), new PositionClose.Item(second, UNITS)));
        CountingSource source =
                new CountingSource().available(stopped.mint(), UNITS).available(second, UNITS);
        CloseRequestJob a = job(source, true, READY, "instance-a");
        CloseRequestJob b = job(source, true, READY, "instance-b");

        for (int round = 0; round < 3; round++) {
            List<Concurrently.Outcome<Integer>> outcomes = Concurrently.run(a::runOnce, b::runOnce);
            assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
            jdbc.sql("select real_order_id from real_order where close_request_id = :r and state = 'PROPOSED'")
                    .param("r", requestId)
                    .query(UUID.class)
                    .list()
                    .forEach(order -> settle(order, UNITS));
        }
        Concurrently.run(a::runOnce, b::runOnce);

        assertThat(orders(requestId)).hasSize(2);
        assertThat(jdbc.sql("select count(distinct idempotency_key) from real_order where close_request_id = :r")
                        .param("r", requestId)
                        .query(Long.class)
                        .single())
                .isEqualTo(2);
        assertThat(outcomes(requestId)).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "REAL_CLOSE_FINISHED", "real-close-request:" + requestId))
                .isEqualTo(1);
        assertThat(source.insideTransaction)
                .as("never read inside a transaction")
                .hasValue(0);
    }

    @Test
    void aLeaseHeldByAnotherLiveInstanceIsSkippedAndAnExpiredOneIsTakenOver() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        jdbc.sql("update real_close_item set lease_owner = 'instance-dead', lease_until = now() + interval '30 seconds'"
                        + " where request_id = :r")
                .param("r", requestId)
                .update();

        job(source).runOnce();
        assertThat(orders(requestId)).as("held by a live lease").isEmpty();
        assertThat(source.calls).hasValue(0);

        jdbc.sql("update real_close_item set lease_until = now() - interval '1 second' where request_id = :r")
                .param("r", requestId)
                .update();
        job(source).runOnce();

        assertThat(orders(requestId)).hasSize(1);
        assertThat(jdbc.sql("select lease_owner is null from real_close_item where request_id = :r")
                        .param("r", requestId)
                        .query(Boolean.class)
                        .single())
                .as("the lease is cleared after the step")
                .isTrue();
    }

    @Test
    void theReadOfTheQuantityNeverRunsInsideATransactionEvenWhileWaiting() {
        Stopped stopped = stoppedWith(UNITS);
        request(stopped, UNITS);
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        PositionExitGuard waiting = (tenant, user, mint) -> PositionExitGuard.ExitRelease.WAIT;

        job(source, true, waiting, "instance-a").runOnce();
        job(source, true, waiting, "instance-a").runOnce();

        assertThat(source.calls).hasValueGreaterThanOrEqualTo(2);
        assertThat(source.insideTransaction).hasValue(0);
    }
}
