package com.memetrade.bots.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotDeletionPolicy;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.bots.domain.DeletionFacts;
import com.memetrade.bots.domain.DeletionOutcome;
import com.memetrade.bots.domain.DeletionRefusal;
import com.memetrade.bots.domain.RealClosePolicy;
import com.memetrade.bots.domain.RealDeletionFacts;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.BotDeletionMetrics;
import com.memetrade.bots.infra.BotHoldingsAdapter;
import com.memetrade.bots.infra.BotProperties;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.bots.infra.BotRefusalAuditExecutor.RefusedOperation;
import com.memetrade.bots.infra.JdbcBotDeletionRepository;
import com.memetrade.bots.infra.JdbcBotDeletionRepository.StoredMark;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperEnums.PositionStatus;
import com.memetrade.shared.config.ProcessRole;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2 (rules.md BR1.1 to BR3.5; reliability-design.md RD-1; flows F1 and F2): the deletion
 * of a bot and its undo. Each one is ONE transaction in READ COMMITTED, in the order of RD-1:
 *
 * <ol>
 *   <li>the stored answer of the {@code Idempotency-Key}, before anything is read (only a success is ever stored);
 *   <li>the bot of the person, without a lock ({@link BotNotFoundException} for anyone else: the web layer asks the
 *       owner query, SD-2); an existing mark answers {@code MARKED} with its deadline, without writing (BR2.3);
 *   <li>the lock of the bot WITHOUT waiting ({@link LockOrder#lockBotNoWait}: a bot busy with a cycle or a command is
 *       {@code 409 BOT_CONFLICT} at once), then the {@code If-Match} against the version read under the lock;
 *   <li>the reservation of the key in the same transaction, the rules ({@link BotDeletionPolicy}), the write (the mark,
 *       or the real deletion of the draft that never operated) and its audit event in the outbox.
 * </ol>
 *
 * After the commit the metric is counted; a failure of the metric or of the log never undoes the deletion (NFR10.6). A
 * refusal rolls the whole transaction back (the reservation of the key included) and is then handed to the limited
 * audit, out of the request thread (BR1.6, SD-3). No path here writes the ledger, the REAL execution nor identity
 * (BR2.5, BR2.6).
 */
@Service
@ProcessRole(ProcessRole.Kind.API)
public class BotDeletionService {

    private static final Logger log = LoggerFactory.getLogger(BotDeletionService.class);

    private final JdbcBotRepository bots;
    private final JdbcBotDeletionRepository deletions;
    private final LockOrder locks;
    private final BotAudit audit;
    private final IdempotencyGuard idempotency;
    private final LedgerReadModel ledger;
    private final BotRefusalAuditExecutor refusals;
    private final BotDeletionMetrics metrics;
    private final BotProperties properties;
    private final java.time.Clock clock;
    private final ObjectMapper json;
    private final TransactionTemplate transactions;

    public BotDeletionService(
            JdbcBotRepository bots,
            JdbcBotDeletionRepository deletions,
            LockOrder locks,
            BotAudit audit,
            IdempotencyGuard idempotency,
            LedgerReadModel ledger,
            BotRefusalAuditExecutor refusals,
            BotDeletionMetrics metrics,
            BotProperties properties,
            java.time.Clock clock,
            ObjectMapper json,
            PlatformTransactionManager transactionManager) {
        this.bots = bots;
        this.deletions = deletions;
        this.locks = locks;
        this.audit = audit;
        this.idempotency = idempotency;
        this.ledger = ledger;
        this.refusals = refusals;
        this.metrics = metrics;
        this.properties = properties;
        this.clock = clock;
        this.json = json;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /** What a committed deletion did, for the metric and the log after the commit. */
    private record Effect(String outcome, String market) {}

    private com.memetrade.realexecution.api.PositionClose positionClose;
    private com.memetrade.realexecution.api.RealExecutionPort execution;
    private com.memetrade.bots.infra.BotHoldingsAdapter realHoldings;
    private com.memetrade.bots.infra.CloseRequestFlags closeFlags;

    /**
     * 261201-bot-delete-discovery U4 (BR4.1, RD-4): what the deletion of a REAL bot reads besides the bot: its open
     * close request and its order in progress (the REAL execution, through its api) and its positions (the read of the
     * P&L REAL through the adapter of the bots).
     */
    @org.springframework.beans.factory.annotation.Autowired
    void useRealDeletion(
            com.memetrade.realexecution.api.PositionClose positionClose,
            com.memetrade.realexecution.api.RealExecutionPort execution,
            com.memetrade.bots.infra.BotHoldingsAdapter realHoldings,
            com.memetrade.bots.infra.CloseRequestFlags closeFlags) {
        this.positionClose = positionClose;
        this.execution = execution;
        this.realHoldings = realHoldings;
        this.closeFlags = closeFlags;
    }

    /** The REAL facts read before the transaction (RD-4): the version of the bot and its open positions. */
    private record RealPrecheck(long version, int openPositions) {}

    // ----- F1: delete -----

    /**
     * {@code DELETE /api/v1/bots/{botId}}: {@code MARKED} with the deadline of the undo, or {@code HARD_DELETED}.
     *
     * @param expectedVersion the {@code If-Match} of the screen; empty, the version read under the lock
     * @throws BotNotFoundException the bot is not the person's (or no longer exists)
     * @throws BotDeletionRefused BR1.2, BR1.4: the state, an open position or REAL
     * @throws BotRuleViolation {@code CONFLICT}: the bot is busy or its version is not the one expected
     */
    public IdempotentResponse delete(Principal person, UUID botId, Optional<Long> expectedVersion, IdempotencyKey key) {
        IdempotencyRequest request = request(person, IdempotentOperation.BOT_DELETE, key, "delete:" + botId);
        Optional<IdempotentResponse> stored = idempotency.stored(request);
        if (stored.isPresent()) {
            return stored.get();
        }
        TenantScope scope = TenantScope.of(person);
        AtomicReference<Bot> seen = new AtomicReference<>();
        AtomicReference<Effect> effect = new AtomicReference<>();
        IdempotentResponse response;
        try {
            Optional<RealPrecheck> real = realPrecheck(person, botId, seen);
            response = transactions.execute(transaction -> {
                locks.applyCommandTimeouts();
                Bot bot = bots.find(botId, scope).orElseThrow(BotNotFoundException::new);
                seen.set(bot);
                Optional<StoredMark> existing = deletions.mark(botId, person.tenantId());
                if (existing.isPresent()) {
                    return IdempotentResponse.fresh(
                            200, write(DeletionResultView.marked(existing.get().undoDeadline())));
                }
                Bot locked = locks.lockBotNoWait(botId, scope).orElseThrow(BotNotFoundException::new);
                seen.set(locked);
                if (expectedVersion.isPresent() && expectedVersion.get() != locked.version()) {
                    throw conflict();
                }
                return idempotency.execute(
                        request,
                        () -> IdempotentOutcome.of(
                                IdempotentResponse.fresh(200, write(apply(person, locked, real, effect)))));
            });
        } catch (BotDeletionRefused refused) {
            DeletionRefusal refusal = refused.refusal();
            Bot bot = seen.get();
            refusals.refused(
                    person,
                    botId,
                    RefusedOperation.DELETE,
                    refusal.reason().name(),
                    bot.market().name(),
                    refusal.state().name());
            quietly(() -> metrics.refused(refusal.reason().name(), "DELETE"));
            log.info("event=BOT_DELETE_REFUSED botId={} reason={}", botId, refusal.reason());
            throw refused;
        } catch (BotRuleViolation violation) {
            conflicted(violation, botId, "DELETE");
            throw violation;
        }
        Effect done = effect.get();
        if (done != null) {
            quietly(() -> metrics.deleted(done.outcome(), done.market()));
            log.info("event=BOT_DELETED botId={} market={} outcome={}", botId, done.market(), done.outcome());
        }
        return response;
    }

    /**
     * 261201-bot-delete-discovery U4 (BR4.1; RD-4): before the transaction, for a REAL bot STOPPED or VALIDATED and not
     * yet marked: the version of the bot; an open close request (CLOSE_PENDING) and an order in progress
     * (ORDER_IN_PROGRESS) BEFORE the positions are read, so a buy that confirms between the read and the lock is never
     * missed; then the positions, outside any transaction (503 when they cannot be read). Empty for any other bot.
     */
    private Optional<RealPrecheck> realPrecheck(Principal person, UUID botId, AtomicReference<Bot> seen) {
        Optional<Bot> found = bots.find(botId, TenantScope.of(person));
        if (found.isEmpty() || !needsRealFacts(found.get())) {
            return Optional.empty();
        }
        Bot bot = found.get();
        seen.set(bot);
        if (deletions.mark(botId, person.tenantId()).isPresent()) {
            return Optional.empty();
        }
        requireRealDependencies();
        BotState state = bot.status().state();
        if (positionClose.hasOpen(person.tenantId(), botId)) {
            throw refusedReal(DeletionRefusal.Reason.CLOSE_PENDING, state, 0);
        }
        if (execution.hasOrderInProgress(person.tenantId(), botId)) {
            throw refusedReal(DeletionRefusal.Reason.ORDER_IN_PROGRESS, state, 0);
        }
        BotHoldingsAdapter.Positions positions = realHoldings.positions(person.tenantId(), person.userId(), botId);
        if (!(positions instanceof BotHoldingsAdapter.Positions.Available available)) {
            String reason = ((BotHoldingsAdapter.Positions.Unavailable) positions).reason();
            quietly(() -> closeFlags.holdingsUnavailable("DELETE"));
            log.warn("event=BOT_DELETION_POSITIONS_UNAVAILABLE botId={} market=REAL reason={}", botId, reason);
            throw new PositionsUnavailable(reason);
        }
        return Optional.of(new RealPrecheck(bot.version(), RealClosePolicy.openPositions(available.holdings())));
    }

    /** A REAL bot whose deletion depends on its positions, its close request and its orders (BR4.1). */
    private static boolean needsRealFacts(Bot bot) {
        BotState state = bot.status().state();
        return bot.market() == BotMarket.REAL && (state == BotState.STOPPED || state == BotState.VALIDATED);
    }

    private void requireRealDependencies() {
        if (positionClose == null || execution == null || realHoldings == null || closeFlags == null) {
            throw new IllegalStateException("The deletion of a REAL bot needs the REAL execution and the positions");
        }
    }

    private static BotDeletionRefused refusedReal(DeletionRefusal.Reason reason, BotState state, int openPositions) {
        return new BotDeletionRefused(
                new DeletionRefusal(DeletionRefusal.Code.BOT_DELETE_NOT_ALLOWED, reason, state, openPositions));
    }

    /** BR1.2 to BR1.4, BR2.1, BR2.3, BR2.7 and, since the U4, BR4.1: the rules under the lock, then the write. */
    private DeletionResultView apply(
            Principal person, Bot locked, Optional<RealPrecheck> real, AtomicReference<Effect> effect) {
        UUID botId = locked.botId();
        Optional<StoredMark> mark = deletions.mark(botId, person.tenantId());
        DeletionFacts facts = new DeletionFacts(
                locked.market(),
                locked.status().state(),
                locked.currentLimitsVersion().isPresent(),
                deletions.hasOrders(botId),
                mark.map(StoredMark::existing));
        RealDeletionFacts realFacts = RealDeletionFacts.none();
        if (mark.isEmpty() && needsRealFacts(locked)) {
            // RD-4: under the lock, the two questions again and the version read before the positions.
            if (real.isEmpty() || real.get().version() != locked.version()) {
                throw conflict();
            }
            realFacts = new RealDeletionFacts(
                    real.get().openPositions(),
                    positionClose.hasOpen(person.tenantId(), botId),
                    execution.hasOrderInProgress(person.tenantId(), botId));
        }
        Instant now = clock.instant();
        DeletionOutcome outcome = BotDeletionPolicy.decide(
                facts,
                () -> openPaperPositions(botId),
                realFacts,
                now,
                properties.deletion().undoWindow());
        return switch (outcome) {
            case DeletionOutcome.Refused refused -> throw new BotDeletionRefused(refused.refusal());
            case DeletionOutcome.HardDeleted hardDeleted -> {
                deletions.deleteBot(locked);
                audit.byPerson(locked.ref(), AuditActions.BOT_HARD_DELETED, details(locked));
                effect.set(new Effect("HARD_DELETED", locked.market().name()));
                yield DeletionResultView.hardDeleted();
            }
            case DeletionOutcome.Marked marked
            when marked.alreadyMarked() -> DeletionResultView.marked(marked.undoDeadline());
            case DeletionOutcome.Marked marked -> {
                deletions.insertMark(locked, marked.deletedAt(), marked.undoDeadline(), person.userId());
                deletions.touch(locked);
                Map<String, String> details = details(locked);
                details.put("deletedAt", marked.deletedAt().toString());
                details.put("undoDeadline", marked.undoDeadline().toString());
                audit.byPerson(locked.ref(), AuditActions.BOT_DELETED, details);
                effect.set(new Effect("MARKED", locked.market().name()));
                yield DeletionResultView.marked(marked.undoDeadline());
            }
        };
    }

    /**
     * BR1.2, RD-5: the PAPER positions OPEN or CLOSE_PENDING of the bot, through the public read model of the ledger. A
     * failure of the read is a technical failure (503 "tentar de novo"), never "no position".
     */
    private int openPaperPositions(UUID botId) {
        try {
            return (int) ledger.positions(botId).stream()
                    .filter(position -> position.status() != PositionStatus.CLOSED)
                    .filter(position -> position.quantity().signum() > 0)
                    .count();
        } catch (RuntimeException failure) {
            log.warn(
                    "event=BOT_DELETION_POSITIONS_UNAVAILABLE botId={} exceptionClass={}",
                    botId,
                    failure.getClass().getSimpleName());
            throw new BotTechnicalFailure("The PAPER positions of the bot could not be read");
        }
    }

    // ----- F2: undo -----

    /**
     * {@code POST /api/v1/bots/{botId}/deletion/undo}: the bot, restored exactly as it was (BR3.2), or as it is when it
     * was not marked (BR3.4, no effect).
     *
     * @throws BotNotFoundException the bot is not the person's
     * @throws UndoWindowExpired BR3.1: after the deadline of the mark
     * @throws BotRuleViolation {@code CONFLICT}: the bot is busy
     */
    public IdempotentResponse undo(Principal person, UUID botId, IdempotencyKey key) {
        IdempotencyRequest request = request(person, IdempotentOperation.BOT_DELETION_UNDO, key, "undo:" + botId);
        Optional<IdempotentResponse> stored = idempotency.stored(request);
        if (stored.isPresent()) {
            return stored.get();
        }
        TenantScope scope = TenantScope.of(person);
        AtomicReference<Bot> seen = new AtomicReference<>();
        AtomicReference<Boolean> undone = new AtomicReference<>(false);
        IdempotentResponse response;
        try {
            response = transactions.execute(transaction -> {
                locks.applyCommandTimeouts();
                Bot bot = bots.find(botId, scope).orElseThrow(BotNotFoundException::new);
                seen.set(bot);
                if (deletions.mark(botId, person.tenantId()).isEmpty()) {
                    return IdempotentResponse.fresh(200, write(summary(bot)));
                }
                Bot locked = locks.lockBotNoWait(botId, scope).orElseThrow(BotNotFoundException::new);
                seen.set(locked);
                return idempotency.execute(
                        request,
                        () -> IdempotentOutcome.of(
                                IdempotentResponse.fresh(200, write(restore(person, locked, undone)))));
            });
        } catch (UndoWindowExpired expired) {
            Bot bot = seen.get();
            refusals.refused(
                    person,
                    botId,
                    RefusedOperation.UNDO,
                    "UNDO_WINDOW_EXPIRED",
                    bot.market().name(),
                    bot.status().state().name());
            quietly(() -> metrics.undo("EXPIRED"));
            log.info("event=BOT_DELETE_REFUSED botId={} reason={}", botId, "UNDO_WINDOW_EXPIRED");
            throw expired;
        } catch (BotRuleViolation violation) {
            conflicted(violation, botId, "UNDO");
            throw violation;
        }
        if (Boolean.TRUE.equals(undone.get())) {
            quietly(() -> metrics.undo("UNDONE"));
            log.info("event=BOT_DELETION_UNDONE botId={}", botId);
        }
        return response;
    }

    /** BR3.1 to BR3.3: under the lock, the mark again; inside the window it is removed and the version grows. */
    private BotSummaryView restore(Principal person, Bot locked, AtomicReference<Boolean> undone) {
        Optional<StoredMark> mark = deletions.mark(locked.botId(), person.tenantId());
        if (mark.isEmpty()) {
            return summary(locked);
        }
        if (!BotDeletionPolicy.undoAllowed(mark.get().undoDeadline(), clock.instant())) {
            throw new UndoWindowExpired(mark.get().undoDeadline());
        }
        deletions.deleteMark(locked.botId(), person.tenantId());
        deletions.touch(locked);
        Map<String, String> details = details(locked);
        details.put("deletedAt", mark.get().deletedAt().toString());
        audit.byPerson(locked.ref(), AuditActions.BOT_DELETION_UNDONE, details);
        undone.set(true);
        return summary(locked.toBuilder().version(locked.version() + 1).build());
    }

    // ----- helpers -----

    private void conflicted(BotRuleViolation violation, UUID botId, String operation) {
        if (violation.code() == BotRuleViolation.Code.CONFLICT) {
            quietly(() -> metrics.refused("CONFLICT", operation));
            log.warn("event=BOT_DELETE_REFUSED botId={} reason=CONFLICT operation={}", botId, operation);
        }
    }

    private static BotRuleViolation conflict() {
        return new BotRuleViolation(BotRuleViolation.Code.CONFLICT, "The bot changed while it was being deleted");
    }

    /** NFR3.9: ids, market and state only; never the name of the bot nor the key. */
    private static Map<String, String> details(Bot bot) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("market", bot.market().name());
        details.put("stateBeforeDeletion", bot.status().state().name());
        return details;
    }

    private BotSummaryView summary(Bot bot) {
        return BotSummaryView.of(bot, clock.instant());
    }

    /** NFR10.6: a failure of a metric after the commit is logged and never changes the answer. */
    private static void quietly(Runnable count) {
        try {
            count.run();
        } catch (RuntimeException failure) {
            log.warn(
                    "event=BOT_DELETION_METRIC_FAILED exceptionClass={}",
                    failure.getClass().getSimpleName());
        }
    }

    private static IdempotencyRequest request(
            Principal person, IdempotentOperation operation, IdempotencyKey key, String content) {
        return new IdempotencyRequest(
                operation, IdempotencyScope.authenticated(person, operation), key, sha256(content));
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A deletion answer could not be serialised", failure);
        }
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException("SHA-256 is required by the Java platform", missing);
        }
    }
}
