package com.memetrade.realexecution;

import com.memetrade.botwallet.api.RealChain;
import com.memetrade.pnl.RealPnlSeed;
import com.memetrade.realexecution.api.CloseQuantitySource;
import com.memetrade.realexecution.api.PositionClose;
import com.memetrade.realexecution.api.PositionExitGuard;
import com.memetrade.realexecution.infra.CloseRequestJob;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 261201-bot-delete-discovery U4 (test support of the Steps 7 to 17): the REAL execution with the close requests
 * switched on ({@code memetrade.real.close-requests.enabled=true}, the REAL on as in every REAL test), a stopped REAL
 * bot holding the synthetic mint of its setup in the ledger of its bot wallet, the request written as the bots module
 * writes it, and the job of the closing with test doubles at its edges: the quantity of the bot
 * ({@link CountingSource}, which fails when it is called inside a transaction), the flags and the guard of the exits.
 */
@TestPropertySource(properties = "memetrade.real.close-requests.enabled=true")
@org.springframework.context.annotation.Import(SwitchableHoldings.Config.class)
public abstract class AbstractRealCloseIT extends AbstractRealExecutionIT {

    protected static final long UNITS = 100_000_000L;

    @Autowired
    protected SwitchableHoldings holdings;

    /** The read of the positions of the bot answers unavailable while {@code call} runs (deterministic 503). */
    protected <T> T withHoldingsUnavailable(java.util.concurrent.Callable<T> call) throws Exception {
        holdings.unavailable();
        try {
            return call.call();
        } finally {
            holdings.reset();
        }
    }

    @org.junit.jupiter.api.AfterEach
    void readTheRealHoldingsAgain() {
        holdings.reset();
    }

    @Autowired
    protected PositionClose positionClose;

    @Autowired
    protected CloseRequestJob closeJob;

    /**
     * Isolation (team.md: no test depends on another): the items left open by earlier tests end here, so the job of
     * this test only sees the requests this test creates.
     */
    @org.junit.jupiter.api.BeforeEach
    void endTheItemsOfEarlierTests() {
        jdbc.sql("update real_close_item set ended_at = now(), end_reason = 'POSITIONS_UNAVAILABLE',"
                        + " lease_owner = null, lease_until = null where ended_at is null")
                .update();
    }

    /** A stopped REAL bot of a person, and the seed of the ledger of its bot wallet. */
    protected record Stopped(Setup setup, RealPnlSeed seed) {
        public UUID botId() {
            return setup.botId();
        }

        public String mint() {
            return setup.mint();
        }

        public UUID tenantId() {
            return setup.tenantId();
        }

        public UUID userId() {
            return setup.userId();
        }
    }

    /** A stopped REAL bot that bought {@code units} of the mint of its setup (the REAL ledger of its wallet). */
    protected Stopped stoppedWith(long units) {
        Setup setup = realBot("AUTO_FULL");
        RealPnlSeed seed = new RealPnlSeed(
                jdbc,
                setup.tenantId(),
                setup.userId(),
                setup.botWalletId(),
                clock.instant().minusSeconds(7_200),
                100);
        if (units > 0) {
            seed.buy(setup.botId(), setup.mint(), units, 100_000_000L, 5_000);
        }
        stop(setup.botId());
        return new Stopped(setup, seed);
    }

    protected void stop(UUID botId) {
        jdbc.sql("update bot set state = 'STOPPED', version = version + 1 where bot_id = :b")
                .param("b", botId)
                .update();
    }

    /** The request written as the bots module writes it: the row of the request and its items, in one transaction. */
    protected UUID request(Setup setup, UUID botId, List<PositionClose.Item> items) {
        UUID requestId = UUID.randomUUID();
        transactions.executeWithoutResult(status -> {
            jdbc.sql("""
                            insert into bot_position_close_request (request_id, bot_id, tenant_id, user_id,
                              requested_at)
                            values (:r, :b, :t, :u, :at)""")
                    .param("r", requestId)
                    .param("b", botId)
                    .param("t", setup.tenantId())
                    .param("u", setup.userId())
                    .param("at", Timestamp.from(clock.instant()))
                    .update();
            positionClose.requestClose(setup.tenantId(), setup.userId(), botId, requestId, items);
        });
        return requestId;
    }

    protected UUID request(Stopped stopped, long planned) {
        return request(stopped.setup(), stopped.botId(), List.of(new PositionClose.Item(stopped.mint(), planned)));
    }

    /** The job of the closing with these doubles and its own lease owner. */
    protected CloseRequestJob job(CloseQuantitySource source, boolean flagsOn, PositionExitGuard exits, String owner) {
        return closeJob.withDoubles(source, () -> flagsOn, exits, owner);
    }

    protected CloseRequestJob job(CloseQuantitySource source) {
        return job(source, true, (tenant, user, mint) -> PositionExitGuard.ExitRelease.READY, "job-a");
    }

    /** The CLOSE_REQUEST orders of the request: key, state and base units sold. */
    protected List<Map<String, Object>> orders(UUID requestId) {
        return jdbc.sql("select idempotency_key, state, input_base_units, bot_id, close_request_id, origin"
                        + " from real_order where close_request_id = :r order by created_at")
                .param("r", requestId)
                .query()
                .listOfRows();
    }

    protected UUID orderOf(UUID requestId, String mint) {
        return jdbc.sql("select real_order_id from real_order where idempotency_key = :k")
                .param("k", requestId + ":" + mint)
                .query(UUID.class)
                .single();
    }

    /** The end and the wait of one item: {@code ended|endReason|waiting|lastWaitReason}. */
    protected String item(UUID requestId, String mint) {
        return jdbc.sql("""
                        select (ended_at is not null) || '|' || coalesce(end_reason, '-') || '|'
                          || (wait_started_at is not null) || '|' || coalesce(last_wait_reason, '-')
                        from real_close_item where request_id = :r and mint = :m""")
                .param("r", requestId)
                .param("m", mint)
                .query(String.class)
                .single();
    }

    protected long outcomes(UUID requestId) {
        return jdbc.sql("select count(*) from real_close_outcome where request_id = :r")
                .param("r", requestId)
                .query(Long.class)
                .single();
    }

    /** Takes the order of an item through the driver and the confirmation: the sale of {@code units} confirms. */
    protected void settle(UUID orderId, long units) {
        driver.runOnce();
        String signature = txSignature(orderId);
        chain.effect(signature, new RealChain.SwapEffect(1_000_000L, -units, 5_000L, true, OptionalLong.of(900_000L)));
        chain.finalize(signature);
        confirmation.runOnce();
    }

    /**
     * The quantity of the bot by mint, counted by call; any call inside a transaction is recorded as a violation (RD-2:
     * the read of the holdings never runs inside a transaction).
     */
    public static final class CountingSource implements CloseQuantitySource {

        public final Map<String, Quantity> answers = new ConcurrentHashMap<>();
        public final AtomicInteger calls = new AtomicInteger();
        public final AtomicInteger insideTransaction = new AtomicInteger();

        public CountingSource answer(String mint, Quantity quantity) {
            answers.put(mint, quantity);
            return this;
        }

        public CountingSource available(String mint, long units) {
            return answer(mint, new Quantity.Available(units));
        }

        @Override
        public Quantity available(UUID tenantId, UUID userId, UUID botId, String mint) {
            calls.incrementAndGet();
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                insideTransaction.incrementAndGet();
            }
            return answers.getOrDefault(mint, new Quantity.Unavailable("NOT_SCRIPTED"));
        }
    }
}
