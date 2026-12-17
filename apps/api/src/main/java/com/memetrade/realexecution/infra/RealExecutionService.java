package com.memetrade.realexecution.infra;

import com.memetrade.realexecution.api.CancelScope;
import com.memetrade.realexecution.api.LastOrderRead;
import com.memetrade.realexecution.api.RealDecision;
import com.memetrade.realexecution.api.RealExecutionPort;
import com.memetrade.realexecution.api.RealFailureCode;
import com.memetrade.realexecution.api.RealOrderState;
import com.memetrade.realexecution.api.RealOrderView;
import com.memetrade.realexecution.domain.RealOrderStateMachine;
import com.memetrade.realexecution.infra.JdbcRealExecutionStore.OrderRow;
import com.memetrade.shared.jdbc.GuardedRead;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** M6 (contract-summary.md, owner U4): the decision queue, the cancellation of the unsent orders and the reads. */
@Service
public class RealExecutionService implements RealExecutionPort {

    /** The statement timeout of the batch read of the list of bots (performance-design.md, Q1 of the NFR Design). */
    static final long LAST_ORDER_TIMEOUT_MILLIS = 300;

    private final JdbcRealExecutionStore store;
    private final RealOrderLedger ledger;
    private final RealExecutionEvents events;
    private final OrderTransitions transitions;
    private final Clock clock;
    private final GuardedRead guarded;

    public RealExecutionService(
            JdbcRealExecutionStore store,
            RealOrderLedger ledger,
            RealExecutionEvents events,
            OrderTransitions transitions,
            Clock clock,
            JdbcClient jdbc,
            PlatformTransactionManager transactions) {
        this.store = store;
        this.ledger = ledger;
        this.events = events;
        this.transitions = transitions;
        this.clock = clock;
        this.guarded = new GuardedRead(jdbc, transactions, LAST_ORDER_TIMEOUT_MILLIS);
    }

    /**
     * 261216-web-canvas-fidelity U2 (C1; BR2.1 to BR2.3): one statement for the page in a savepoint of the caller's
     * transaction, under 300 ms; a failure or the timeout becomes {@link LastOrderRead.Unavailable}, never an exception.
     */
    @Override
    public LastOrderRead lastConfirmedRealOrderByBot(UUID tenantId, UUID userId, java.util.Set<UUID> botIds) {
        if (botIds.isEmpty()) {
            return new LastOrderRead.Available(java.util.Map.of());
        }
        try {
            return new LastOrderRead.Available(guarded.run(() -> store.lastConfirmedByBot(tenantId, userId, botIds)));
        } catch (GuardedRead.Failed failure) {
            return new LastOrderRead.Unavailable(failure.code());
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID recordDecision(RealDecision decision) {
        return store.insertDecision(new JdbcRealExecutionStore.DecisionRow(
                UUID.randomUUID(),
                decision.tenantId(),
                decision.userId(),
                decision.botId(),
                decision.decisionId(),
                decision.approvalId(),
                decision.side(),
                decision.mint(),
                decision.inputLamports(),
                decision.tokenBaseUnits(),
                decision.reason(),
                clock.instant()));
    }

    @Override
    public boolean hasOrderInProgress(UUID tenantId, UUID botId) {
        return store.hasOrderInProgress(tenantId, botId);
    }

    /** 261121-paper-real-unico U4 (C16 extended): read only, in the transaction of the caller; no lock. */
    @Override
    public List<com.memetrade.realexecution.api.OpenSell> openSells(UUID tenantId, UUID botId) {
        return store.openSells(tenantId, botId);
    }

    @Override
    public boolean liquidationActive(UUID tenantId, UUID userId) {
        return store.liquidationActive(tenantId, userId);
    }

    /** F10: PROPOSED and QUOTED become CANCELLED with the reservation released, in one transaction. */
    @Override
    @Transactional
    public int cancelUnsent(CancelScope scope, RealFailureCode reason) {
        return cancelUnsent(scope, reason, java.util.Set.of());
    }

    /** 261201-bot-delete-discovery U4 (BR3.2, SD-3): the same, sparing the origins in {@code excludeOrigins}. */
    @Override
    @Transactional
    public int cancelUnsent(
            CancelScope scope,
            RealFailureCode reason,
            java.util.Set<com.memetrade.realexecution.api.RealOrderOrigin> excludeOrigins) {
        List<OrderRow> cancelled =
                store.cancel(scope, RealOrderStateMachine.CANCEL_UNSENT, reason, excludeOrigins, clock.instant());
        for (OrderRow order : cancelled) {
            transitions
                    .botWalletOf(order)
                    .ifPresent(wallet -> ledger.releaseIfFinal(order, wallet, RealOrderState.CANCELLED));
            events.transition(order, null, RealOrderState.CANCELLED, reason.name(), Optional.empty());
        }
        return cancelled.size();
    }

    @Override
    public java.util.Set<String> knownTransactions(java.util.Collection<String> signatures) {
        return store.knownSignatures(signatures);
    }

    @Override
    public int unsentOrders() {
        return store.countUnsent();
    }

    @Override
    public int ordersInTransit(UUID tenantId, UUID userId) {
        return store.countInTransit(tenantId, userId);
    }

    @Override
    public List<RealOrderView> recentOrders(UUID tenantId, UUID userId, int limit) {
        int bounded = Math.max(1, Math.min(50, limit));
        return store
                .listForOwner(
                        tenantId,
                        userId,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        bounded)
                .stream()
                .map(RealExecutionService::view)
                .toList();
    }

    @Override
    public List<RealOrderView> settledOrders(UUID tenantId, UUID userId) {
        return store.settled(tenantId, userId).stream()
                .map(RealExecutionService::view)
                .toList();
    }

    @Override
    public List<RealOrderView> settledOrders(UUID tenantId, UUID userId, int max) {
        return store.settled(tenantId, userId, max).stream()
                .map(RealExecutionService::view)
                .toList();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public void streamSettledOrders(UUID tenantId, UUID userId, java.util.function.Consumer<RealOrderView> consumer) {
        store.streamSettled(tenantId, userId, null, row -> consumer.accept(view(row)));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public void streamSettledOrders(
            UUID tenantId,
            UUID userId,
            com.memetrade.shared.jdbc.ReadDeadline deadline,
            java.util.function.Consumer<RealOrderView> consumer) {
        store.streamSettled(
                tenantId, userId, java.util.Objects.requireNonNull(deadline), row -> consumer.accept(view(row)));
    }

    @Override
    public Optional<RealOrderView> settledOrder(UUID tenantId, UUID userId, UUID realOrderId) {
        return store.findForOwner(tenantId, userId, realOrderId)
                .filter(row -> row.txSignature() != null
                        && (row.state() == com.memetrade.realexecution.api.RealOrderState.CONFIRMED
                                || row.state() == com.memetrade.realexecution.api.RealOrderState.FAILED))
                .map(RealExecutionService::view);
    }

    @Override
    public List<RealOrderView> settledOrdersById(UUID tenantId, UUID userId, java.util.Collection<UUID> realOrderIds) {
        if (realOrderIds.isEmpty()) {
            return List.of();
        }
        return store.settledByIds(tenantId, userId, realOrderIds).stream()
                .map(RealExecutionService::view)
                .toList();
    }

    @Override
    public Optional<com.memetrade.realexecution.api.SettledOrdersVersion> settledVersion(UUID tenantId, UUID userId) {
        return Optional.of(store.settledVersion(tenantId, userId));
    }

    @Override
    public long changeMark(UUID tenantId, UUID userId) {
        return store.markFor(tenantId, userId);
    }

    @Override
    public List<RealOrderView> changedSince(UUID tenantId, UUID userId, java.time.Instant since, int limit) {
        return store.changedSince(tenantId, userId, since, Math.max(1, Math.min(100, limit))).stream()
                .map(RealExecutionService::view)
                .toList();
    }

    /** The view of an order for the routes R3. */
    public static RealOrderView viewOf(OrderRow row) {
        return view(row);
    }

    static RealOrderView view(OrderRow row) {
        return new RealOrderView(
                row.realOrderId(),
                Optional.ofNullable(row.botId()),
                Optional.ofNullable(row.liquidationId()),
                row.origin(),
                row.side(),
                row.mint(),
                Optional.ofNullable(row.inputLamports()),
                Optional.ofNullable(row.inputBaseUnits()),
                Optional.ofNullable(row.expectedOut()),
                Optional.ofNullable(row.minOut()),
                Optional.ofNullable(row.outBaseUnits()),
                row.operationMode(),
                row.state(),
                Optional.ofNullable(row.failureCode()).map(RealFailureCode::valueOf),
                Optional.ofNullable(row.txSignature()),
                Optional.ofNullable(row.feeLamports()),
                Optional.ofNullable(row.feePayer()),
                Optional.ofNullable(row.signingDeadline()),
                row.createdAt(),
                row.updatedAt(),
                Optional.ofNullable(row.rentLamports()),
                Optional.ofNullable(row.botWalletId()));
    }
}
