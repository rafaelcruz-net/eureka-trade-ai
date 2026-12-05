package com.memetrade.realexecution.infra;

import com.memetrade.audit.api.ActorType;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.bots.api.RealBotOwnership;
import com.memetrade.botwallet.api.RealExecutionWallet;
import com.memetrade.botwallet.api.RealWalletInfo;
import com.memetrade.ledger.api.RealLedger;
import com.memetrade.ledger.api.RealPosition;
import com.memetrade.realexecution.api.CloseQuantitySource;
import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.PositionExitGuard;
import com.memetrade.realexecution.api.RealFailureCode;
import com.memetrade.realexecution.api.RealOrderState;
import com.memetrade.realexecution.api.RealSide;
import com.memetrade.realexecution.domain.QuoteMath;
import com.memetrade.realexecution.infra.JdbcCloseItemRepository.ItemRow;
import com.memetrade.realexecution.infra.JdbcCloseItemRepository.OpenRequest;
import com.memetrade.riskcontrol.api.GateDecision;
import com.memetrade.riskcontrol.api.OrderIntent;
import com.memetrade.riskcontrol.api.RealGateUnavailable;
import com.memetrade.riskcontrol.api.RealRiskGate;
import com.memetrade.shared.web.CorrelationId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U4 (functional-spec.md F2; rules.md BR1.6 to BR1.9, BR3.1; reliability-design.md RD-1 to
 * RD-3; security-design.md SD-1, SD-2): the job of the closing, every 5 s in the worker ({@link RealExecutionSchedule}),
 * safe in several instances. Each pass takes at most {@value #REQUEST_BATCH} requests without a receipt, the oldest
 * first; in each request the items are handled in the order of the mint and ONE sale goes out at a time (BR1.8). For
 * an item without sale and without end:
 *
 * <ol>
 *   <li>the lease of the item (30 s, the clock of the database) in a short statement; another live instance means skip;
 *   <li>outside any transaction: the flags, the owner (the tenant, the person and the bot recorded in the item, SD-1),
 *       then the quantity of the bot through {@link CloseQuantitySource} (never inside a transaction);
 *   <li>in a short transaction, the item locked: another order of the bot, another sale of the mint of the person, then
 *       under the person lock the guard of the exits and the position of the wallet, the barrier (origin
 *       {@code CLOSE_REQUEST}) and the sale with the key {@code requestId:mint} ({@code ON CONFLICT DO NOTHING}).
 * </ol>
 *
 * A wait records its first instant and its reason; 10 minutes after the first wait the item ends with that reason
 * (BR1.7). A quantity of zero ends it with NOTHING_TO_SELL. When no position of the request is closing any more, the
 * receipt is written once and only then go out the event {@code REAL_CLOSE_FINISHED}, the metric and the log (RD-2).
 * The logs carry ids, counts and reasons only: never a mint, a quantity, an address, a signature nor the name of a bot.
 */
@Component
public class CloseRequestJob {

    private static final Logger log = LoggerFactory.getLogger(CloseRequestJob.class);

    /** PD-3: at most 50 requests per pass. */
    static final int REQUEST_BATCH = 50;

    /** BR1.7: the longest wait of an item. */
    static final Duration WAIT_LIMIT = Duration.ofMinutes(10);

    static final String REASON_TEXT = "Encerrar posições";

    private final JdbcCloseItemRepository items;
    private final JdbcRealExecutionStore store;
    private final ObjectProvider<CloseQuantitySource> sources;
    private final CloseQuantitySource source;
    private final RealBotOwnership bots;
    private final RealExecutionWallet wallets;
    private final RealLedger ledger;
    private final RealRiskGate gate;
    private final PositionExitGuard exits;
    private final RealExecutionEvents events;
    private final CloseRequestMetrics metrics;
    private final AuditEventPublisher audit;
    private final BooleanSupplier flags;
    private final Clock clock;
    private final PlatformTransactionManager manager;
    private final TransactionTemplate transactions;
    private final String owner;

    @Autowired
    public CloseRequestJob(
            JdbcCloseItemRepository items,
            JdbcRealExecutionStore store,
            ObjectProvider<CloseQuantitySource> sources,
            RealBotOwnership bots,
            RealExecutionWallet wallets,
            RealLedger ledger,
            RealRiskGate gate,
            PositionExitGuard exits,
            RealExecutionEvents events,
            CloseRequestMetrics metrics,
            AuditEventPublisher audit,
            Environment environment,
            Clock clock,
            PlatformTransactionManager manager) {
        this(
                items,
                store,
                sources,
                null,
                bots,
                wallets,
                ledger,
                gate,
                exits,
                events,
                metrics,
                audit,
                () -> enabled(environment),
                clock,
                manager,
                "close-" + UUID.randomUUID());
    }

    private CloseRequestJob(
            JdbcCloseItemRepository items,
            JdbcRealExecutionStore store,
            ObjectProvider<CloseQuantitySource> sources,
            CloseQuantitySource source,
            RealBotOwnership bots,
            RealExecutionWallet wallets,
            RealLedger ledger,
            RealRiskGate gate,
            PositionExitGuard exits,
            RealExecutionEvents events,
            CloseRequestMetrics metrics,
            AuditEventPublisher audit,
            BooleanSupplier flags,
            Clock clock,
            PlatformTransactionManager manager,
            String owner) {
        this.items = items;
        this.store = store;
        this.sources = sources;
        this.source = source;
        this.bots = bots;
        this.wallets = wallets;
        this.ledger = ledger;
        this.gate = gate;
        this.exits = exits;
        this.events = events;
        this.metrics = metrics;
        this.audit = audit;
        this.flags = flags;
        this.clock = clock;
        this.manager = manager;
        this.transactions = new TransactionTemplate(manager);
        this.owner = owner;
    }

    /**
     * BR1.2, RD-6, SD-3: the sales of a close request need both flags of the process: {@code memetrade.real.enabled} and
     * {@code memetrade.real.close-requests.enabled}, both off by default.
     */
    static boolean enabled(Environment environment) {
        return environment.getProperty("memetrade.real.enabled", Boolean.class, false)
                && environment.getProperty("memetrade.real.close-requests.enabled", Boolean.class, false);
    }

    /** For the tests: the same job with other edges and its own lease owner (another instance). */
    public CloseRequestJob withDoubles(
            CloseQuantitySource quantities, BooleanSupplier flagsOn, PositionExitGuard guard, String leaseOwner) {
        return new CloseRequestJob(
                items,
                store,
                sources,
                quantities,
                bots,
                wallets,
                ledger,
                gate,
                guard,
                events,
                metrics,
                audit,
                flagsOn,
                clock,
                manager,
                leaseOwner);
    }

    /** One pass; returns how many requests were looked at. */
    public int runOnce() {
        List<OpenRequest> open = items.openRequests(REQUEST_BATCH);
        for (OpenRequest request : open) {
            try {
                handle(request);
            } catch (RuntimeException failure) {
                log.warn(
                        "Real close request step stopped requestId={} error={}",
                        request.requestId(),
                        failure.getClass().getSimpleName());
            }
        }
        return open.size();
    }

    /** What happened to one item in this pass. */
    private enum Step {
        SALE_CREATED,
        WAITING,
        ENDED,
        SKIPPED
    }

    private void handle(OpenRequest request) {
        List<ItemRow> rows = items.items(request.tenantId(), request.requestId());
        boolean saleInProgress = rows.stream().anyMatch(ItemRow::orderInProgress);
        if (!saleInProgress) {
            for (ItemRow row : rows) {
                if (row.ended() || row.hasOrder()) {
                    continue;
                }
                if (item(request, row) == Step.SALE_CREATED) {
                    // BR1.8: one sale at a time; the next item waits for the next pass (not a wait of the item).
                    break;
                }
            }
        }
        finishIfDone(request);
    }

    private Step item(OpenRequest request, ItemRow row) {
        if (!items.claim(request.tenantId(), request.requestId(), row.mint(), owner)) {
            return Step.SKIPPED;
        }
        try {
            return leased(request, row);
        } finally {
            items.release(request.tenantId(), request.requestId(), row.mint(), owner);
        }
    }

    private Step leased(OpenRequest request, ItemRow row) {
        if (!flags.getAsBoolean()) {
            return waitOrEnd(request, row, "REAL_DISABLED");
        }
        if (!bots.stoppedRealBotOf(request.tenantId(), request.userId(), request.botId())) {
            log.warn(
                    "Real close item ended: the bot is not a stopped REAL bot of the person requestId={}",
                    request.requestId());
            items.end(request.tenantId(), request.requestId(), row.mint(), "POSITIONS_UNAVAILABLE", clock.instant());
            return Step.ENDED;
        }
        CloseQuantitySource.Quantity quantity = quantities()
                .map(read -> read.available(request.tenantId(), request.userId(), request.botId(), row.mint()))
                .orElseGet(() -> new CloseQuantitySource.Quantity.Unavailable("NO_SOURCE"));
        if (!(quantity instanceof CloseQuantitySource.Quantity.Available available)) {
            metrics.holdingsUnavailable("JOB");
            return waitOrEnd(request, row, "POSITIONS_UNAVAILABLE");
        }
        long units = Math.min(row.plannedBaseUnits(), available.baseUnits());
        if (units <= 0) {
            items.end(request.tenantId(), request.requestId(), row.mint(), CloseRequestStatus.NOTHING_TO_SELL, now());
            return Step.ENDED;
        }
        try {
            Step step = transactions.execute(status -> create(request, row, units));
            return step == null ? Step.SKIPPED : step;
        } catch (DuplicateKeyException lostRace) {
            // Another order of the bot or another sale of the mint was created between the checks and the insert.
            return waitOrEnd(
                    request,
                    row,
                    store.hasOrderInProgress(request.tenantId(), request.botId())
                            ? "BOT_ORDER_IN_PROGRESS"
                            : "OTHER_SALE_IN_PROGRESS");
        } catch (RealGateUnavailable noLock) {
            log.debug("Real close item left for the next pass requestId={}", request.requestId());
            return Step.SKIPPED;
        }
    }

    /** RD-2 step 3, in the transaction: the checks under the lock of the item, then the sale or the wait. */
    private Step create(OpenRequest request, ItemRow row, long units) {
        if (!items.lockLeased(request.tenantId(), request.requestId(), row.mint(), owner)) {
            return Step.SKIPPED;
        }
        if (store.hasOrderInProgress(request.tenantId(), request.botId())) {
            return waitOrEnd(request, row, "BOT_ORDER_IN_PROGRESS");
        }
        if (store.saleInProgress(request.tenantId(), request.userId(), row.mint())) {
            return waitOrEnd(request, row, "OTHER_SALE_IN_PROGRESS");
        }
        Optional<RealWalletInfo> wallet = wallets.wallet(request.tenantId(), request.userId());
        if (wallet.isEmpty()) {
            return waitOrEnd(request, row, "POSITIONS_UNAVAILABLE");
        }
        return gate.withPersonLock(
                request.tenantId(), request.userId(), () -> underPersonLock(request, row, units, wallet.get()));
    }

    /** BR3.3, BR1.7: the guard of the exits, the position of the wallet, the barrier and the sale. */
    private Step underPersonLock(OpenRequest request, ItemRow row, long units, RealWalletInfo wallet) {
        if (exits.releaseForSale(request.tenantId(), request.userId(), row.mint())
                == PositionExitGuard.ExitRelease.WAIT) {
            return waitOrEnd(request, row, "EXIT_GUARD_WAIT");
        }
        long inWallet = ledger.positions(request.tenantId(), wallet.botWalletId()).stream()
                .filter(position -> position.mint().equals(row.mint()))
                .mapToLong(RealPosition::tokenBaseUnits)
                .sum();
        long selling = Math.min(units, inWallet);
        if (selling <= 0) {
            items.end(request.tenantId(), request.requestId(), row.mint(), CloseRequestStatus.NOTHING_TO_SELL, now());
            return Step.ENDED;
        }
        String mode = wallet.mode().name();
        JdbcRealExecutionStore.NewOrder sale = new JdbcRealExecutionStore.NewOrder(
                UUID.randomUUID(),
                request.tenantId(),
                request.userId(),
                request.botId(),
                null,
                null,
                "CLOSE_REQUEST",
                request.requestId() + ":" + row.mint(),
                RealSide.SELL,
                row.mint(),
                null,
                selling,
                mode,
                DecisionConsumer.signingModeOf(mode),
                QuoteMath.slippageOf(wallet.maxSlippageBps()),
                REASON_TEXT,
                now(),
                wallet.botWalletId());
        GateDecision decision = gate.evaluate(OrderIntent.closeRequestSell(
                request.tenantId(), request.userId(), request.botId(), request.requestId(), row.mint(), selling));
        boolean approved = decision.approved();
        String state = approved ? RealOrderState.PROPOSED.name() : RealOrderState.FAILED.name();
        String code = approved ? null : refusalCode(decision);
        if (store.insertCloseOrder(sale, request.requestId(), state, code)) {
            events.transition(
                    store.find(sale.realOrderId()).orElseThrow(),
                    null,
                    approved ? RealOrderState.PROPOSED : RealOrderState.FAILED,
                    code,
                    Optional.empty());
        }
        return Step.SALE_CREATED;
    }

    /** BR3.1: a pause of the barrier is PAUSED; any other refusal is RISK_REJECTED. */
    private static String refusalCode(GateDecision decision) {
        boolean paused = decision instanceof GateDecision.Rejected rejected
                && rejected.code() == com.memetrade.riskcontrol.api.RealRejectionCode.REAL_PAUSED;
        return paused ? RealFailureCode.PAUSED.name() : RealFailureCode.RISK_REJECTED.name();
    }

    private Step waitOrEnd(OpenRequest request, ItemRow row, String reason) {
        Instant now = now();
        boolean ended = items.waitOrEnd(
                request.tenantId(), request.requestId(), row.mint(), reason, now, now.minus(WAIT_LIMIT));
        if (ended) {
            metrics.waitExpired(reason);
            log.warn("Real close item wait expired requestId={} reason={}", request.requestId(), reason);
            return Step.ENDED;
        }
        return Step.WAITING;
    }

    /** RD-2: the receipt once; only the pass that inserted it publishes the event, counts and logs. */
    private void finishIfDone(OpenRequest request) {
        List<ItemRow> rows = items.items(request.tenantId(), request.requestId());
        if (rows.isEmpty()) {
            return;
        }
        CloseRequestStatus status = CloseRequestStatus.of(
                request.requestId(), rows.stream().map(ItemRow::facts).toList());
        if (status.status() == CloseRequestStatus.RequestStatus.OPEN) {
            return;
        }
        Boolean inserted = transactions.execute(tx -> {
            if (!items.finish(request.tenantId(), request.requestId(), status.status(), now())) {
                return false;
            }
            audit.publish(finishedEvent(request, status));
            return true;
        });
        if (Boolean.TRUE.equals(inserted)) {
            metrics.finished(status);
            log.info(
                    "Real close request finished requestId={} result={} closed={} failed={} noRoute={}",
                    request.requestId(),
                    status.status(),
                    status.count(CloseRequestStatus.PositionStatus.CLOSED),
                    status.count(CloseRequestStatus.PositionStatus.FAILED),
                    status.count(CloseRequestStatus.PositionStatus.NO_ROUTE));
        }
    }

    private AuditEventCommand finishedEvent(OpenRequest request, CloseRequestStatus status) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("botId", request.botId().toString());
        details.put("result", status.status().name());
        details.put("closed", Long.toString(status.count(CloseRequestStatus.PositionStatus.CLOSED)));
        details.put("failed", Long.toString(status.count(CloseRequestStatus.PositionStatus.FAILED)));
        details.put("noRoute", Long.toString(status.count(CloseRequestStatus.PositionStatus.NO_ROUTE)));
        return new AuditEventCommand(
                UUID.randomUUID(),
                Optional.of(request.tenantId()),
                AuditEventCommand.SYSTEM_ACTOR,
                ActorType.SYSTEM,
                AuditActions.REAL_CLOSE_FINISHED,
                "real-close-request:" + request.requestId(),
                CorrelationId.current(),
                now(),
                details,
                null);
    }

    private Optional<CloseQuantitySource> quantities() {
        return source != null ? Optional.of(source) : Optional.ofNullable(sources.getIfAvailable());
    }

    private Instant now() {
        return clock.instant();
    }
}
