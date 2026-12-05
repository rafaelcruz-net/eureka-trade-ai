package com.memetrade.bots.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.bots.domain.RealClosePolicy;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.BotDeletionMetrics;
import com.memetrade.bots.infra.BotHoldingsAdapter;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.bots.infra.BotRefusalAuditExecutor.RefusedOperation;
import com.memetrade.bots.infra.CloseRequestFlags;
import com.memetrade.bots.infra.JdbcBotDeletionRepository;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.JdbcPositionCloseRequestRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.realexecution.api.PositionClose;
import com.memetrade.realexecution.api.RealExecutionPort;
import com.memetrade.shared.config.ProcessRole;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U4 (functional-spec.md F1 and F3; rules.md BR1.1 to BR1.5, BR1.10, BR2.1, BR4.3;
 * reliability-design.md RD-4; security-design.md SD-1, SD-4): the close request of the REAL positions of a stopped bot.
 *
 * <ol>
 *   <li>the stored answer of the {@code Idempotency-Key}, before anything is read (only a 202 is ever stored);
 *   <li>the bot of the person (404 for anyone else, a deleted bot included), the two flags (REAL_DISABLED), the market
 *       and the state (BOT_STATE_FORBIDS_CLOSE); the version of the bot is kept;
 *   <li>an order of the bot in progress (ORDER_IN_PROGRESS) BEFORE the positions are read, so no buy that confirms
 *       between the read and the lock goes unseen (RD-4);
 *   <li>the positions of the bot, outside any transaction, within the budget of the api (503 POSITIONS_UNAVAILABLE),
 *       and the plan: a position being sold (ORDER_IN_PROGRESS), none open (NO_OPEN_POSITIONS), else one item per mint;
 *   <li>one transaction in READ COMMITTED: the lock of the bot WITHOUT waiting, the state again, an open request
 *       (CLOSE_REQUEST_ALREADY_OPEN), an order in progress again, the version (BOT_CONFLICT); then the request, its
 *       items, the new version of the bot and the event {@code REAL_CLOSE_REQUESTED}, all together.
 * </ol>
 *
 * A refusal 409 rolls everything back and is handed to the limited audit after it (BR4.3). The logs carry ids and
 * counts only: never a mint, a quantity, an address nor the name of the bot.
 */
@Service
@ProcessRole(ProcessRole.Kind.API)
public class PositionCloseService {

    private static final Logger log = LoggerFactory.getLogger(PositionCloseService.class);

    private final JdbcBotRepository bots;
    private final JdbcBotDeletionRepository deletions;
    private final JdbcPositionCloseRequestRepository requests;
    private final LockOrder locks;
    private final IdempotencyGuard idempotency;
    private final RealExecutionPort execution;
    private final PositionClose positionClose;
    private final BotHoldingsAdapter holdings;
    private final CloseRequestFlags flags;
    private final BotAudit audit;
    private final BotRefusalAuditExecutor refusals;
    private final BotDeletionMetrics metrics;
    private final Clock clock;
    private final ObjectMapper json;
    private final TransactionTemplate transactions;

    public PositionCloseService(
            JdbcBotRepository bots,
            JdbcBotDeletionRepository deletions,
            JdbcPositionCloseRequestRepository requests,
            LockOrder locks,
            IdempotencyGuard idempotency,
            RealExecutionPort execution,
            PositionClose positionClose,
            BotHoldingsAdapter holdings,
            CloseRequestFlags flags,
            BotAudit audit,
            BotRefusalAuditExecutor refusals,
            BotDeletionMetrics metrics,
            Clock clock,
            ObjectMapper json,
            PlatformTransactionManager transactionManager) {
        this.bots = bots;
        this.deletions = deletions;
        this.requests = requests;
        this.locks = locks;
        this.idempotency = idempotency;
        this.execution = execution;
        this.positionClose = positionClose;
        this.holdings = holdings;
        this.flags = flags;
        this.audit = audit;
        this.refusals = refusals;
        this.metrics = metrics;
        this.clock = clock;
        this.json = json;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /**
     * {@code POST /api/v1/bots/{botId}/position-close-requests}: 202 with the request.
     *
     * @throws BotNotFoundException the bot is not the person's, or it is deleted
     * @throws CloseRequestRefused BR1.1 to BR1.5
     * @throws PositionsUnavailable BR2.1: the positions could not be read
     * @throws BotRuleViolation {@code CONFLICT}: the bot is busy or changed meanwhile
     */
    public IdempotentResponse request(Principal person, UUID botId, IdempotencyKey key) {
        IdempotencyRequest request = new IdempotencyRequest(
                IdempotentOperation.BOT_POSITION_CLOSE,
                IdempotencyScope.authenticated(person, IdempotentOperation.BOT_POSITION_CLOSE),
                key,
                sha256("close:" + botId));
        java.util.Optional<IdempotentResponse> stored = idempotency.stored(request);
        if (stored.isPresent()) {
            return stored.get();
        }
        TenantScope scope = TenantScope.of(person);
        Bot bot = bots.find(botId, scope)
                .filter(found -> !deletions.isMarked(botId, person.tenantId()))
                .orElseThrow(BotNotFoundException::new);
        AtomicReference<Integer> items = new AtomicReference<>(0);
        IdempotentResponse response;
        try {
            List<PositionClose.Item> planned = plan(person, bot);
            items.set(planned.size());
            response = transactions.execute(transaction -> {
                locks.applyCommandTimeouts();
                Bot locked = locks.lockBotNoWait(botId, scope)
                        .filter(found -> !deletions.isMarked(botId, person.tenantId()))
                        .orElseThrow(BotNotFoundException::new);
                requireStoppedReal(locked);
                java.util.Optional<UUID> open = positionClose.openRequest(person.tenantId(), botId);
                if (open.isPresent()) {
                    throw new CloseRequestRefused(
                            CloseRequestRefused.Reason.CLOSE_REQUEST_ALREADY_OPEN,
                            locked.status().state().name(),
                            open);
                }
                if (execution.hasOrderInProgress(person.tenantId(), botId)) {
                    throw refused(CloseRequestRefused.Reason.ORDER_IN_PROGRESS, locked);
                }
                if (locked.version() != bot.version()) {
                    throw new BotRuleViolation(
                            BotRuleViolation.Code.CONFLICT, "The bot changed while its positions were read");
                }
                return idempotency.execute(
                        request,
                        () -> IdempotentOutcome.of(
                                IdempotentResponse.fresh(202, write(record(person, scope, locked, planned)))));
            });
        } catch (CloseRequestRefused refused) {
            refusals.refused(
                    person,
                    botId,
                    RefusedOperation.CLOSE_REQUEST,
                    refused.reason().name(),
                    bot.market().name(),
                    refused.state());
            quietly(() -> metrics.refused(refused.reason().name(), "CLOSE_REQUEST"));
            log.info("event=REAL_CLOSE_REQUEST_REFUSED botId={} reason={}", botId, refused.reason());
            throw refused;
        }
        if (!response.replayed()) {
            log.info("Real close request accepted botId={} items={}", botId, items.get());
        }
        return response;
    }

    /**
     * BR1.1, BR1.2, BR1.5, RD-4: the checks before the transaction, then the positions, read outside any transaction
     * and in the order of RD-4 (the order in progress first).
     */
    private List<PositionClose.Item> plan(Principal person, Bot bot) {
        if (!flags.enabled()) {
            throw refused(CloseRequestRefused.Reason.REAL_DISABLED, bot);
        }
        requireStoppedReal(bot);
        if (execution.hasOrderInProgress(person.tenantId(), bot.botId())) {
            throw refused(CloseRequestRefused.Reason.ORDER_IN_PROGRESS, bot);
        }
        BotHoldingsAdapter.Positions positions = holdings.positions(person.tenantId(), person.userId(), bot.botId());
        if (!(positions instanceof BotHoldingsAdapter.Positions.Available available)) {
            String reason = ((BotHoldingsAdapter.Positions.Unavailable) positions).reason();
            quietly(() -> flags.holdingsUnavailable("CLOSE_REQUEST"));
            log.warn("event=REAL_CLOSE_POSITIONS_UNAVAILABLE botId={} reason={}", bot.botId(), reason);
            throw new PositionsUnavailable(reason);
        }
        return switch (RealClosePolicy.plan(available.holdings())) {
            case RealClosePolicy.Plan.OrderInProgress inProgress ->
                throw refused(CloseRequestRefused.Reason.ORDER_IN_PROGRESS, bot);
            case RealClosePolicy.Plan.NoOpenPositions none ->
                throw refused(CloseRequestRefused.Reason.NO_OPEN_POSITIONS, bot);
            case RealClosePolicy.Plan.Items plannedItems ->
                plannedItems.items().stream()
                        .map(item -> new PositionClose.Item(item.mint(), item.plannedBaseUnits()))
                        .toList();
        };
    }

    /** BR1.3: the request, its items, the new version of the bot and its event, in the transaction of the lock. */
    private CloseRequestView record(Principal person, TenantScope scope, Bot locked, List<PositionClose.Item> items) {
        UUID requestId = UUID.randomUUID();
        Instant now = clock.instant();
        if (!requests.insert(scope, locked.botId(), requestId, now)) {
            throw new BotNotFoundException();
        }
        positionClose.requestClose(person.tenantId(), person.userId(), locked.botId(), requestId, items);
        deletions.touch(locked);
        Map<String, String> details = new LinkedHashMap<>();
        details.put("requestId", requestId.toString());
        details.put("items", Integer.toString(items.size()));
        audit.byPerson(locked.ref(), AuditActions.REAL_CLOSE_REQUESTED, details);
        return CloseRequestView.of(
                positionClose
                        .status(person.tenantId(), locked.botId(), requestId)
                        .orElseThrow(() -> new IllegalStateException("A recorded close request has no item")),
                locked.version() + 1);
    }

    /**
     * {@code GET /api/v1/bots/{botId}/position-close-requests/{requestId}} (F3, NFR3.2): the request of this bot of
     * this person, computed from its items and orders.
     *
     * @throws BotNotFoundException the bot or the request is not the person's, or the request is of another bot
     */
    public CloseRequestView status(Principal person, UUID botId, UUID requestId) {
        TenantScope scope = TenantScope.of(person);
        bots.find(botId, scope).orElseThrow(BotNotFoundException::new);
        if (!requests.exists(scope, botId, requestId)) {
            throw new BotNotFoundException();
        }
        return CloseRequestView.of(
                positionClose.status(person.tenantId(), botId, requestId).orElseThrow(BotNotFoundException::new), null);
    }

    /** One open position of the preview: the mint and the quantity of the bot available now, in base units. */
    public record PreviewPosition(String mint, long availableBaseUnits) {}

    /**
     * {@code GET /api/v1/bots/{botId}/position-close-requests/preview} (review iteration 1, finding 2; F6 item 1,
     * BR5.2): the open REAL positions of a stopped bot of the person with the quantity of the bot available now, read
     * as the request reads them (the same read, outside any transaction, within the budget of the api), in the order of
     * the mint. A read: nothing is written nor audited.
     *
     * @throws BotNotFoundException the bot is not the person's, or it is deleted
     * @throws CloseRequestRefused {@code REAL_DISABLED} or {@code BOT_STATE_FORBIDS_CLOSE} (PAPER, not STOPPED)
     * @throws PositionsUnavailable BR2.1: the positions could not be read
     */
    public List<PreviewPosition> preview(Principal person, UUID botId) {
        TenantScope scope = TenantScope.of(person);
        Bot bot = bots.find(botId, scope)
                .filter(found -> !deletions.isMarked(botId, person.tenantId()))
                .orElseThrow(BotNotFoundException::new);
        if (!flags.enabled()) {
            throw refused(CloseRequestRefused.Reason.REAL_DISABLED, bot);
        }
        requireStoppedReal(bot);
        BotHoldingsAdapter.Positions positions = holdings.positions(person.tenantId(), person.userId(), botId);
        if (!(positions instanceof BotHoldingsAdapter.Positions.Available available)) {
            String reason = ((BotHoldingsAdapter.Positions.Unavailable) positions).reason();
            // The preview is the first read of the close request: it counts on the series of that route.
            quietly(() -> flags.holdingsUnavailable("CLOSE_REQUEST"));
            log.warn("event=REAL_CLOSE_PREVIEW_UNAVAILABLE botId={} reason={}", botId, reason);
            throw new PositionsUnavailable(reason);
        }
        return available.holdings().stream()
                .filter(com.memetrade.bots.domain.RealHolding::open)
                .sorted(java.util.Comparator.comparing(com.memetrade.bots.domain.RealHolding::mint))
                .map(holding -> new PreviewPosition(holding.mint(), holding.availableBaseUnits()))
                .toList();
    }

    private static void requireStoppedReal(Bot bot) {
        if (!bot.real() || bot.status().state() != BotState.STOPPED) {
            throw refused(CloseRequestRefused.Reason.BOT_STATE_FORBIDS_CLOSE, bot);
        }
    }

    private static CloseRequestRefused refused(CloseRequestRefused.Reason reason, Bot bot) {
        return new CloseRequestRefused(reason, bot.status().state().name());
    }

    /** A failure of a metric never changes the answer. */
    private static void quietly(Runnable count) {
        try {
            count.run();
        } catch (RuntimeException failure) {
            log.warn(
                    "event=REAL_CLOSE_METRIC_FAILED exceptionClass={}",
                    failure.getClass().getSimpleName());
        }
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A close request answer could not be serialised", failure);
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
