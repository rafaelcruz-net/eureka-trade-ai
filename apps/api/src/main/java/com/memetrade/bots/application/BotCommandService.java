package com.memetrade.bots.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.bots.api.PauseReason;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotConfigValidator;
import com.memetrade.bots.domain.BotConfigValidator.RawLimits;
import com.memetrade.bots.domain.BotLimits;
import com.memetrade.bots.domain.BotStateMachine;
import com.memetrade.bots.domain.BotStateMachine.Change;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.StrategyTemplate;
import com.memetrade.bots.domain.StrategyTemplates;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.domain.Violation;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.BotCreationMetrics;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.bots.infra.RealCreationRefusalAudit;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.ledger.api.PaperExecution.CloseResult;
import com.memetrade.ledger.api.PaperExecution.FundResult;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.pnl.api.PortfolioRiskView;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The commands of the person on a PAPER bot (C4; BR1.1 to BR1.7, BR2.2 to BR2.7, BR5.1). Each one is ONE short
 * transaction in READ COMMITTED with {@code lock_timeout} of 2 s (NFR10.7), the common idempotency mechanism of U1 (the
 * same key gives the same answer and no second event, NFR4.2) and the locks in the global order of BR2.11 through
 * {@link LockOrder}. A domain refusal ({@code BotRuleViolation}, {@link BotValidationException},
 * {@link BotNotFoundException}) rolls everything back; nothing is half written.
 *
 * <p>The principal is the owner bound in the authentication context (the request in the api); U7 reads it too for
 * {@code fund}, {@code closePositions} and {@code snapshot}. Everything is PAPER: nothing is signed nor sent.
 */
@Service
public class BotCommandService {

    /** BR2.4: the token of the resume snapshot when the bot has neither an explicit token nor a position. */
    public static final TokenId NEUTRAL_TOKEN = new TokenId("solana", "11111111111111111111111111111111");

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BotCommandService.class);

    private final JdbcBotRepository bots;
    private final LockOrder locks;
    private final BotAudit audit;
    private final IdempotencyGuard idempotency;
    private final PaperExecution paper;
    private final LedgerReadModel ledger;
    private final PortfolioRiskView risk;
    private final BotConfigValidator validator;
    private final Clock clock;
    private final ObjectMapper json;
    private final TransactionTemplate transactions;
    private RealEligibilityReader eligibility;
    private RealCreationRefusalAudit refusalAudit;
    private BotCreationMetrics creationMetrics;

    /**
     * 261121-paper-real-unico U1 (BR2.3, BR2.4, NFR3.5, NFR3.10): the REAL eligibility read inside the creation
     * command, the audit of a refusal after the rollback, and its metric.
     */
    @org.springframework.beans.factory.annotation.Autowired
    void useRealCreation(
            RealEligibilityReader eligibility, RealCreationRefusalAudit refusalAudit, BotCreationMetrics metrics) {
        this.eligibility = eligibility;
        this.refusalAudit = refusalAudit;
        this.creationMetrics = metrics;
    }

    private com.memetrade.bots.infra.JdbcBotCreationFacts creationFacts;

    /**
     * 261201-bot-delete-discovery U1 (BR1.4, NFR11): the creation fact, written once when the bot first leaves the
     * draft, with the instant of its creation ({@code POST /bots}).
     */
    @org.springframework.beans.factory.annotation.Autowired
    void useCreationFacts(com.memetrade.bots.infra.JdbcBotCreationFacts creationFacts) {
        this.creationFacts = creationFacts;
    }

    private com.memetrade.bots.infra.JdbcRealDiscoveryAcceptanceRepository acceptances;
    private com.memetrade.bots.infra.RealDiscoveryAcceptanceMetrics acceptanceMetrics;
    private com.memetrade.bots.infra.BotRefusalAuditExecutor refusalAudits;

    /**
     * 261201-bot-delete-discovery U3 (BR1.3, BR1.8; SD-1, SD-2; NFR5.3): the acceptances of a REAL bot in discovery,
     * their meters and the limited audit of a refusal. The limited audit exists only in the api (it answers the
     * requests); in the worker, where no command of a person runs, it is absent.
     */
    @org.springframework.beans.factory.annotation.Autowired
    void useRealDiscoveryAcceptance(
            com.memetrade.bots.infra.JdbcRealDiscoveryAcceptanceRepository acceptances,
            com.memetrade.bots.infra.RealDiscoveryAcceptanceMetrics metrics,
            org.springframework.beans.factory.ObjectProvider<com.memetrade.bots.infra.BotRefusalAuditExecutor> audits) {
        this.acceptances = acceptances;
        this.acceptanceMetrics = metrics;
        this.refusalAudits = audits.getIfAvailable();
    }

    public BotCommandService(
            JdbcBotRepository bots,
            LockOrder locks,
            BotAudit audit,
            IdempotencyGuard idempotency,
            PaperExecution paper,
            LedgerReadModel ledger,
            PortfolioRiskView risk,
            BotConfigValidator validator,
            Clock clock,
            ObjectMapper json,
            PlatformTransactionManager transactionManager) {
        this.bots = bots;
        this.locks = locks;
        this.audit = audit;
        this.idempotency = idempotency;
        this.paper = paper;
        this.ledger = ledger;
        this.risk = risk;
        this.validator = validator;
        this.clock = clock;
        this.json = json;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /** The rows a command locked before its idempotency claim: the bot and the kill switch read with it. */
    private record Locked(Bot bot, boolean systemPaused) {}

    /** BR1.1: a DRAFT from a template with its default parameters; the owner row is created on the first bot. */
    public IdempotentResponse create(Principal person, String templateId, String name, IdempotencyKey key) {
        return create(person, templateId, name, null, key);
    }

    /**
     * 261113-trading-real-bot U4 (BR1.1): the market is chosen at creation and never changes; PAPER when absent.
     *
     * <p>261121-paper-real-unico U1 (BR1.4, BR2.3 to BR2.5): with {@code market = REAL} the eligibility is read again
     * INSIDE the idempotent command, after the claim of the key (so a completed key answers its stored response
     * without evaluating again) and in a savepoint ({@link RealEligibilityReader#forCreation}). A reason answers
     * {@code 409 REAL_NOT_ELIGIBLE}: the command rolls back (no bot, nothing stored), then the refusal is audited in
     * its own transaction and counted. An unavailable source answers 503 and stores nothing either. PAPER never reads
     * the eligibility.
     */
    public IdempotentResponse create(
            Principal person, String templateId, String name, String market, IdempotencyKey key) {
        com.memetrade.bots.domain.BotMarket chosen;
        try {
            chosen = market == null
                    ? com.memetrade.bots.domain.BotMarket.PAPER
                    : com.memetrade.bots.domain.BotMarket.valueOf(market);
        } catch (IllegalArgumentException unknown) {
            throw invalid("market", "Informe PAPER ou REAL.");
        }
        boolean real = chosen == com.memetrade.bots.domain.BotMarket.REAL;
        String content = "create:" + templateId + ":" + name + (real ? ":REAL" : "");
        try {
            return command(
                    person,
                    IdempotentOperation.BOT_CREATE,
                    key,
                    content,
                    201,
                    () -> null,
                    nothing -> newDraft(person, templateId, name, chosen));
        } catch (RealNotEligibleException refused) {
            auditRefusal(person, refused.reason());
            throw refused;
        }
    }

    /** BR2.4, NFR3.5: after the rollback, the audit in its own transaction, then the metric and the log line. */
    private void auditRefusal(Principal person, com.memetrade.bots.domain.RealIneligibilityReason reason) {
        try {
            refusalAudit.refused(person, reason);
        } catch (RuntimeException failure) {
            log.warn(
                    "REAL refusal audit failed: reason={}, cause={}",
                    reason,
                    failure.getClass().getSimpleName());
            throw new BotTechnicalFailure("The REAL refusal could not be audited");
        }
        creationMetrics.refused(reason);
        log.info("REAL bot creation refused: reason={}", reason);
    }

    private Bot newDraft(Principal person, String templateId, String name, com.memetrade.bots.domain.BotMarket chosen) {
        {
            // BR1.1: the template and the name (422), then the REAL eligibility (409 or 503) before anything is
            // written.
            StrategyTemplate template = StrategyTemplates.find(templateId)
                    .orElseThrow(() -> invalid("templateId", "Estratégia modelo desconhecida."));
            String trimmed = name == null ? "" : name.trim();
            if (trimmed.isEmpty() || trimmed.length() > 60) {
                throw invalid("name", "Informe um nome de 1 a 60 caracteres.");
            }
            if (chosen == com.memetrade.bots.domain.BotMarket.REAL) {
                com.memetrade.bots.domain.RealEligibility read = eligibility.forCreation(person);
                if (!read.available()) {
                    throw new RealNotEligibleException(read);
                }
            }
            Instant now = clock.instant();
            TenantScope scope = TenantScope.of(person);
            bots.ensureOwner(scope, now);
            Bot bot = new Bot(
                    UUID.randomUUID(),
                    scope,
                    trimmed,
                    template.templateId(),
                    template.version(),
                    template.defaults(),
                    TokenSelection.empty(),
                    Optional.empty(),
                    BotStatus.of(com.memetrade.bots.api.BotState.DRAFT),
                    0,
                    1,
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    now,
                    now,
                    0,
                    chosen);
            bots.insert(bot);
            audit.byPerson(
                    bot.ref(),
                    AuditActions.BOT_CREATED,
                    Map.of("templateId", template.templateId().name()));
            return bot;
        }
    }

    /**
     * BR1.1, BR1.7: one step of the wizard; editing a VALIDATED bot returns it to DRAFT. 261201-bot-delete-discovery U3
     * (BR1.1, BR1.10): step 3 of a REAL draft in discovery needs {@code realDiscoveryAccepted}; the content compared by
     * the key carries the field as the policy reads it for the locked bot, so an ignored field never changes it.
     */
    public IdempotentResponse saveDraft(Principal person, UUID botId, DraftInput input, IdempotencyKey key) {
        try {
            return command(
                    person,
                    IdempotentOperation.BOT_DRAFT_SAVE,
                    key,
                    bot -> "draft:" + botId + ":"
                            + write(input.normalized(
                                    com.memetrade.bots.domain.RealDiscoveryAcceptancePolicy.forDraftStep(
                                                    marketOf(bot),
                                                    bot.selection().kind(),
                                                    input.step(),
                                                    input.realDiscoveryAccepted())
                                            .normalizedField())),
                    200,
                    () -> lock(person, botId),
                    bot -> {
                        return switch (input.step()) {
                            case 1 -> saveStepOne(bot, input);
                            case 2 -> saveStepTwo(bot, input);
                            case 3 -> validate(bot, person, input.realDiscoveryAccepted());
                            case 4 -> markStartStep(bot);
                            default -> throw invalid("step", "A etapa vai de 1 a 4.");
                        };
                    });
        } catch (RealDiscoveryAcceptanceRequired refused) {
            acceptanceRefused(person, botId, refused);
            throw refused;
        }
    }

    /** BR2.2: VALIDATED to ACTIVE, funding the PAPER account on the first activation, in the global lock order. */
    public IdempotentResponse start(Principal person, UUID botId, IdempotencyKey key) {
        try {
            return startCommand(person, botId, key);
        } catch (RealDiscoveryAcceptanceRequired refused) {
            acceptanceRefused(person, botId, refused);
            throw refused;
        }
    }

    private IdempotentResponse startCommand(Principal person, UUID botId, IdempotencyKey key) {
        TenantScope scope = TenantScope.of(person);
        return command(
                person,
                IdempotentOperation.BOT_START,
                key,
                "start:" + botId,
                200,
                () -> lockCounting(person, botId),
                locked -> {
                    Bot bot = locked.bot();
                    requireNoOpenClose(bot);
                    requireRecordedAcceptance(bot, scope);
                    Change change = BotStateMachine.start(bot.status(), locked.systemPaused(), bots.countActive(scope));
                    Instant now = clock.instant();
                    Bot.Builder next = bot.toBuilder()
                            .status(change.after())
                            .activatedAt(now)
                            .updatedAt(now);
                    // 261113-trading-real-bot U4 (U4-NFR2.1): a REAL bot never funds nor writes the PAPER ledger.
                    if (bot.fundedAt().isEmpty() && !bot.real()) {
                        BigDecimal amount = bot.virtualBalance()
                                .orElseThrow(() -> new IllegalStateException("A VALIDATED bot has a virtual balance"));
                        if (!(paper.fund(botId, amount, "fund:" + botId) instanceof FundResult.Funded)) {
                            throw new BotTechnicalFailure("The PAPER account could not be funded");
                        }
                        next.fundedAt(now);
                    }
                    Bot started = next.build();
                    bots.save(started);
                    audit.byPerson(started.ref(), AuditActions.BOT_STARTED, Map.of());
                    return started;
                });
    }

    /** BR2.3: the person's pause; a bot already paused by the person does not change (no second event). */
    public IdempotentResponse pause(Principal person, UUID botId, IdempotencyKey key) {
        return command(
                person, IdempotentOperation.BOT_PAUSE, key, "pause:" + botId, 200, () -> lock(person, botId), bot -> {
                    Change change = BotStateMachine.pause(bot.status());
                    if (!change.changed()) {
                        return bot;
                    }
                    Instant now = clock.instant();
                    Bot paused = bot.toBuilder()
                            .status(change.after())
                            .pausedAt(now)
                            .updatedAt(now)
                            .build();
                    bots.save(paused);
                    audit.byPerson(paused.ref(), AuditActions.BOT_PAUSED, Map.of("reason", PauseReason.PERSON.name()));
                    return paused;
                });
    }

    /** BR2.4: PAUSED to ACTIVE when no reason remains, in the global lock order. */
    public IdempotentResponse resume(Principal person, UUID botId, IdempotencyKey key) {
        try {
            return resumeCommand(person, botId, key);
        } catch (RealDiscoveryAcceptanceRequired refused) {
            acceptanceRefused(person, botId, refused);
            throw refused;
        }
    }

    private IdempotentResponse resumeCommand(Principal person, UUID botId, IdempotencyKey key) {
        TenantScope scope = TenantScope.of(person);
        return command(
                person,
                IdempotentOperation.BOT_RESUME,
                key,
                "resume:" + botId,
                200,
                () -> lockCounting(person, botId),
                locked -> {
                    Bot bot = locked.bot();
                    requireNoOpenClose(bot);
                    requireRecordedAcceptance(bot, scope);
                    boolean systemPaused = locked.systemPaused();
                    Change change = BotStateMachine.resume(bot.status(), resumeCheck(bot, systemPaused, scope));
                    Bot resumed = bot.withStatus(change.after(), clock.instant());
                    bots.save(resumed);
                    audit.byPerson(resumed.ref(), AuditActions.BOT_RESUMED, Map.of());
                    return resumed;
                });
    }

    /**
     * BR2.4: the check of a resume. 261121-paper-real-unico U1 (BR1.9): only a PAPER bot reads its current limits and
     * its PAPER day loss; a REAL bot has no limits of its own, so its check has no daily loss limit of the bot (the REAL
     * barrier and the pauses of the bot wallet keep the daily loss of the REAL).
     */
    private BotStateMachine.ResumeCheck resumeCheck(Bot bot, boolean systemPaused, TenantScope scope) {
        if (bot.real()) {
            return BotStateMachine.ResumeCheck.withoutBotLimits(systemPaused, bots.countActive(scope));
        }
        BotLimits limits = currentLimits(bot);
        Optional<BigDecimal> dayLoss =
                bot.status().has(PauseReason.DAILY_LOSS) ? Optional.of(dayLoss(bot)) : Optional.empty();
        return new BotStateMachine.ResumeCheck(systemPaused, bots.countActive(scope), limits.maxDailyLoss(), dayLoss);
    }

    /** BR2.7: closes the positions through U7 and ends STOPPED, or CLOSING_PENDING without a reliable price. */
    public IdempotentResponse stop(Principal person, UUID botId, IdempotencyKey key) {
        return command(
                person, IdempotentOperation.BOT_STOP, key, "stop:" + botId, 200, () -> lock(person, botId), bot -> {
                    BotStateMachine.stop(bot.status(), false);
                    int pendingPositions = 0;
                    // 261113-trading-real-bot U4 (U4-NFR2.1, BR8.1): a REAL bot has no PAPER account and never writes
                    // the PAPER ledger; its positions stay in the bot wallet and are sold by "vender tudo e sacar".
                    // 261121-paper-real-unico U1 (BR1.9): only a PAPER bot needs its limits version to close.
                    if (!bot.real()) {
                        int version = bot.currentLimitsVersion()
                                .orElseThrow(() -> new IllegalStateException("A started bot has a limits version"));
                        CloseResult result = paper.closePositions(botId, version, "close:" + botId);
                        if (!(result instanceof CloseResult.Closed closed)) {
                            throw new BotTechnicalFailure("The positions could not be closed");
                        }
                        pendingPositions = closed.pending().size();
                    }
                    Change change = BotStateMachine.stop(bot.status(), pendingPositions > 0);
                    Instant now = clock.instant();
                    Bot.Builder next = bot.toBuilder().status(change.after()).updatedAt(now);
                    boolean stopped = change.after().state() == com.memetrade.bots.api.BotState.STOPPED;
                    if (stopped) {
                        next.stoppedAt(now);
                    }
                    Bot ended = next.build();
                    bots.save(ended);
                    audit.byPerson(
                            ended.ref(),
                            stopped ? AuditActions.BOT_STOPPED : AuditActions.BOT_CLOSING_PENDING,
                            Map.of("pendingPositions", String.valueOf(pendingPositions)));
                    return ended;
                });
    }

    /** BR5.1: a new version of the limits, valid for the next decisions only (the cycle in progress keeps the old). */
    public IdempotentResponse changeLimits(Principal person, UUID botId, RawLimits limits, IdempotencyKey key) {
        String content = "limits:" + botId + ":" + write(limits);
        return command(person, IdempotentOperation.BOT_LIMITS, key, content, 201, () -> lock(person, botId), bot -> {
            // 261121-paper-real-unico U1 (BR1.9): a REAL bot uses the REAL limits of the account; no version is
            // written.
            if (bot.real()) {
                throw invalid("limits", "Um bot REAL usa os limites REAL da conta.");
            }
            BotStateMachine.requireLimitsEditable(bot.status());
            List<Violation> violations = validator.limits(limits);
            if (!violations.isEmpty()) {
                throw new BotValidationException(violations);
            }
            int version = bot.currentLimitsVersion().orElse(0) + 1;
            Instant now = clock.instant();
            bots.insertLimits(botId, version, BotConfigValidator.toLimits(limits), person.userId(), now);
            Bot changed =
                    bot.toBuilder().currentLimitsVersion(version).updatedAt(now).build();
            bots.save(changed);
            audit.byPerson(changed.ref(), AuditActions.BOT_LIMITS_CHANGED, Map.of("version", String.valueOf(version)));
            return changed;
        });
    }

    /**
     * 261201-bot-delete-discovery U1 (BR4.1 to BR4.3, NFR5.10, SD-4): {@code PUT /bots/{botId}/selection}. Only in
     * VALIDATED, PAUSED or STOPPED, never changing the state nor the limits; a DRAFT goes through the wizard. The write is
     * conditional on the version (the one sent, else the one locked); {@code BOT_SELECTION_CHANGED} only when the
     * selection really changed. The values received never go to a log: only botId and kind.
     */
    public IdempotentResponse changeSelection(
            Principal person,
            UUID botId,
            BotConfigValidator.RawSelection selection,
            Optional<Long> expectedVersion,
            IdempotencyKey key) {
        try {
            return command(
                    person,
                    IdempotentOperation.BOT_SELECTION_CHANGE,
                    key,
                    bot -> "selection:" + botId + ":"
                            + write(selection.withAccepted(
                                    selectionAcceptance(bot, selection).normalizedField()))
                            + ":" + expectedVersion.orElse(-1L),
                    200,
                    () -> lock(person, botId),
                    bot -> writeSelection(person, bot, selection, expectedVersion));
        } catch (RealDiscoveryAcceptanceRequired refused) {
            acceptanceRefused(person, botId, refused);
            throw refused;
        }
    }

    /**
     * The write of {@link #changeSelection} under the lock: the state, the selection, the version, then (U3, BR1.2,
     * BR1.4) the acceptance of a REAL bot left in discovery, also when the selection does not change: then only the
     * acceptance is recorded and the version of the bot stays.
     */
    private Bot writeSelection(
            Principal person, Bot bot, BotConfigValidator.RawSelection selection, Optional<Long> expectedVersion) {
        requireNoOpenClose(bot);
        requireSelectionEditable(bot);
        List<Violation> violations = validator.selection(selection, marketOf(bot));
        if (!violations.isEmpty()) {
            throw new BotValidationException(violations);
        }
        long expected = expectedVersion.orElse(bot.version());
        if (expected != bot.version()) {
            throw conflict();
        }
        TokenSelection after = BotConfigValidator.toSelection(selection);
        com.memetrade.bots.domain.AcceptanceDecision decision =
                com.memetrade.bots.domain.RealDiscoveryAcceptancePolicy.forSelection(
                        marketOf(bot), after.kind(), selection.realDiscoveryAccepted());
        if (decision.refused()) {
            throw new RealDiscoveryAcceptanceRequired(RealDiscoveryAcceptanceRequired.Route.SELECTION);
        }
        boolean accepted = decision == com.memetrade.bots.domain.AcceptanceDecision.ACCEPTED;
        if (sameSelection(after, bot.selection())) {
            if (accepted) {
                recordAcceptance(bot, person, com.memetrade.bots.domain.AcceptanceOrigin.EDIT_SELECTION);
            }
            return bot;
        }
        Instant now = clock.instant();
        Bot changed = bot.toBuilder().selection(after).updatedAt(now).build();
        if (bots.saveSelection(changed, expected, now) != 1) {
            throw conflict();
        }
        audit.byPerson(changed.ref(), AuditActions.BOT_SELECTION_CHANGED, selectionChange(bot, changed));
        log.info("Bot selection changed: botId={}, kind={}", bot.botId(), after.kind());
        if (accepted) {
            recordAcceptance(changed, person, com.memetrade.bots.domain.AcceptanceOrigin.EDIT_SELECTION);
        }
        return changed.toBuilder().version(bot.version() + 1).build();
    }

    /** BR1.10: the decision of the policy for the content of the key; an invalid selection normalises to false. */
    private com.memetrade.bots.domain.AcceptanceDecision selectionAcceptance(
            Bot bot, BotConfigValidator.RawSelection selection) {
        if (!validator.selection(selection, marketOf(bot)).isEmpty()) {
            return com.memetrade.bots.domain.AcceptanceDecision.NOT_REQUIRED;
        }
        return com.memetrade.bots.domain.RealDiscoveryAcceptancePolicy.forSelection(
                marketOf(bot), BotConfigValidator.toSelection(selection).kind(), selection.realDiscoveryAccepted());
    }

    /**
     * U3 (BR1.3, BR1.8; SD-1, RD-3): one acceptance row and its {@code REAL_DISCOVERY_ACCEPTED} event, in the
     * transaction of the command (a rollback leaves neither); the meter and the log line only after the commit.
     */
    private void recordAcceptance(Bot bot, Principal person, com.memetrade.bots.domain.AcceptanceOrigin origin) {
        if (!acceptances.record(bot.scope(), bot.botId(), person.userId(), origin, clock.instant())) {
            throw new BotNotFoundException();
        }
        audit.byPerson(bot.ref(), AuditActions.REAL_DISCOVERY_ACCEPTED, Map.of("origin", origin.name()));
        UUID botId = bot.botId();
        afterCommit(() -> {
            acceptanceMetrics.accepted(origin);
            log.info("Real discovery acceptance recorded: botId={}, origin={}", botId, origin);
        });
    }

    /** U3 (BR1.9): a REAL bot in discovery is activated only with one acceptance recorded. */
    private void requireRecordedAcceptance(Bot bot, TenantScope scope) {
        com.memetrade.bots.domain.BotMarket market = marketOf(bot);
        boolean asks = market == com.memetrade.bots.domain.BotMarket.REAL
                && bot.selection().isDiscovery();
        boolean recorded = asks && acceptances.exists(scope, bot.botId());
        if (com.memetrade.bots.domain.RealDiscoveryAcceptancePolicy.forActivation(
                        market, bot.selection().kind(), recorded)
                .refused()) {
            throw new RealDiscoveryAcceptanceRequired(RealDiscoveryAcceptanceRequired.Route.START);
        }
    }

    /**
     * U3 (BR1.8, SD-2, Q1): after the rollback, the refusal is handed to the limited audit (never waited for, never
     * changing the 422), counted, and logged with the bot and the route only.
     */
    private void acceptanceRefused(Principal person, UUID botId, RealDiscoveryAcceptanceRequired refused) {
        String route = refused.route().name();
        if (refusalAudits != null) {
            refusalAudits.acceptanceMissing(person, botId, route);
        }
        try {
            acceptanceMetrics.refused(route);
        } catch (RuntimeException failure) {
            log.warn(
                    "Real discovery refusal metric failed: exceptionClass={}",
                    failure.getClass().getSimpleName());
        }
        log.info("Real discovery acceptance missing: botId={}, route={}", botId, route);
    }

    /** Runs {@code action} after the commit of the current transaction; a failure is logged, never thrown. */
    private static void afterCommit(Runnable action) {
        if (!org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            // Outside a managed transaction (a test of the command on doubles) there is no commit to wait for.
            action.run();
            return;
        }
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            action.run();
                        } catch (RuntimeException failure) {
                            log.warn(
                                    "Real discovery acceptance meter failed: exceptionClass={}",
                                    failure.getClass().getSimpleName());
                        }
                    }
                });
    }

    /**
     * SD-4: the same kind, the same mints in the same order and the same rules with equal values (50000 and
     * 50000.000000 are the same value: compared by {@code compareTo}, never by the scale).
     */
    static boolean sameSelection(TokenSelection a, TokenSelection b) {
        if (a.kind() != b.kind()
                || !a.tokens().equals(b.tokens())
                || a.rules().size() != b.rules().size()) {
            return false;
        }
        for (int i = 0; i < a.rules().size(); i++) {
            var left = a.rules().get(i);
            var right = b.rules().get(i);
            if (left.field() != right.field()
                    || left.operator() != right.operator()
                    || left.value().compareTo(right.value()) != 0) {
                return false;
            }
        }
        return true;
    }

    private static void requireSelectionEditable(Bot bot) {
        switch (bot.status().state()) {
            case VALIDATED, PAUSED, STOPPED -> {
                // BR4.3: editable without changing the state.
            }
            case DRAFT ->
                throw new SelectionEditRefused(
                        SelectionEditRefused.Reason.STATE, "Use o assistente para editar a seleção do rascunho.");
            default ->
                throw new SelectionEditRefused(SelectionEditRefused.Reason.STATE, "Pause o bot para editar a seleção.");
        }
    }

    private static SelectionEditRefused conflict() {
        return new SelectionEditRefused(
                SelectionEditRefused.Reason.CONFLICT, "O bot mudou enquanto a seleção era gravada.");
    }

    /** SD-4: kinds, rules as field:operator (never the values), mints added and removed, and the version. */
    private static Map<String, String> selectionChange(Bot before, Bot after) {
        java.util.Set<String> mintsBefore = new java.util.TreeSet<>();
        before.selection().tokens().forEach(t -> mintsBefore.add(t.mint()));
        java.util.Set<String> mintsAfter = new java.util.TreeSet<>();
        after.selection().tokens().forEach(t -> mintsAfter.add(t.mint()));
        java.util.Set<String> added = new java.util.TreeSet<>(mintsAfter);
        added.removeAll(mintsBefore);
        java.util.Set<String> removed = new java.util.TreeSet<>(mintsBefore);
        removed.removeAll(mintsAfter);
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("kindBefore", before.selection().kind().name());
        payload.put("kindAfter", after.selection().kind().name());
        payload.put("rulesBefore", rules(before.selection()));
        payload.put("rulesAfter", rules(after.selection()));
        // A whole mint is a 32-byte Base58 word, which the audit refuses as a possible wallet address (u2-retention
        // BR2.3): the event carries each mint abbreviated, the same short form the screens show.
        payload.put("mintsAdded", abbreviated(added));
        payload.put("mintsRemoved", abbreviated(removed));
        payload.put("botVersion", String.valueOf(before.version() + 1));
        return payload;
    }

    /** SD-4: each mint as its first and last four characters ({@code AbCd...WxYz}), joined by commas. */
    static String abbreviated(java.util.Set<String> mints) {
        return String.join(
                ",",
                mints.stream()
                        .map(mint -> mint.length() <= 8
                                ? mint
                                : mint.substring(0, 4) + "..." + mint.substring(mint.length() - 4))
                        .toList());
    }

    private static String rules(TokenSelection selection) {
        return String.join(
                ",",
                selection.rules().stream()
                        .map(rule -> rule.field().name() + ":" + rule.operator().name())
                        .toList());
    }

    // ----- wizard steps -----

    private Bot saveStepOne(Bot bot, DraftInput input) {
        Bot editable = editable(bot);
        StrategyTemplate template = StrategyTemplates.of(bot.templateId());
        Map<String, String> raw = input.parameters() == null ? Map.of() : input.parameters();
        List<Violation> violations = new ArrayList<>(validator.parameters(template, raw));
        BotConfigValidator.RawSelection selection = input.tokenSelection() == null
                ? new BotConfigValidator.RawSelection(List.of(), List.of())
                : input.tokenSelection();
        violations.addAll(validator.selection(selection, marketOf(bot)));
        if (!violations.isEmpty()) {
            throw new BotValidationException(violations);
        }
        Map<String, BigDecimal> parameters = new LinkedHashMap<>();
        template.parameters()
                .forEach(spec -> parameters.put(
                        spec.key(), new BigDecimal(raw.get(spec.key()).trim())));
        return saved(editable.toBuilder()
                .parameters(parameters)
                .selection(BotConfigValidator.toSelection(selection))
                .draftStep(Math.max(editable.draftStep(), 1))
                .updatedAt(clock.instant())
                .build());
    }

    private Bot saveStepTwo(Bot bot, DraftInput input) {
        Bot editable = editable(bot);
        if (bot.real()) {
            return saveRealStepTwo(editable, input);
        }
        List<Violation> violations = new ArrayList<>(validator.balance(input.virtualBalance()));
        if (input.limits() == null) {
            violations.add(new Violation("limits", Violation.Code.VALIDATION_FAILED, "Informe os limites."));
        } else {
            validator
                    .limits(input.limits())
                    .forEach(v -> violations.add(new Violation("limits." + v.field(), v.code(), v.message())));
        }
        if (!violations.isEmpty()) {
            throw new BotValidationException(violations);
        }
        return saved(editable.toBuilder()
                .virtualBalance(new BigDecimal(input.virtualBalance().trim()).setScale(6))
                .draftLimits(Optional.of(BotConfigValidator.toLimits(input.limits())))
                .draftStep(Math.max(editable.draftStep(), 2))
                .updatedAt(clock.instant())
                .build());
    }

    /**
     * 261121-paper-real-unico U1 (BR1.8): the limits step of a REAL bot shows the REAL limits of the account read only;
     * "Continuar" saves the step WITHOUT a virtual balance nor limits of its own, and refuses either one (422).
     */
    private Bot saveRealStepTwo(Bot editable, DraftInput input) {
        List<Violation> violations = new ArrayList<>();
        if (input.virtualBalance() != null) {
            violations.add(new Violation(
                    "virtualBalance", Violation.Code.VALIDATION_FAILED, "Um bot REAL não tem saldo virtual."));
        }
        if (input.limits() != null) {
            violations.add(new Violation(
                    "limits", Violation.Code.VALIDATION_FAILED, "Um bot REAL usa os limites REAL da conta."));
        }
        if (!violations.isEmpty()) {
            throw new BotValidationException(violations);
        }
        return saved(editable.toBuilder()
                .draftStep(Math.max(editable.draftStep(), 2))
                .updatedAt(clock.instant())
                .build());
    }

    /**
     * BR1.7: with steps 1 and 2 valid, records the limits version and the bot is VALIDATED. 261121-paper-real-unico U1
     * (BR1.9): a REAL draft is validated on its parameters and selection only, without a virtual balance nor limits,
     * and no limits version of the bot is written.
     */
    private Bot validate(Bot bot, Principal person, Boolean realDiscoveryAccepted) {
        if (bot.status().state() == com.memetrade.bots.api.BotState.VALIDATED) {
            return bot;
        }
        StrategyTemplate template = StrategyTemplates.of(bot.templateId());
        List<Violation> pending = new ArrayList<>();
        Map<String, String> parameters = new LinkedHashMap<>();
        bot.parameters().forEach((k, v) -> parameters.put(k, v.toPlainString()));
        pending.addAll(validator.parameters(template, parameters));
        // 261201-bot-delete-discovery U1 (BR1.2): an empty selection is the discovery. U3 (BR1.1, BR1.7): the refusal
        // of
        // the U1 for a REAL bot is gone; after the current violations, a REAL draft in discovery needs the acceptance.
        if (bot.real()) {
            if (!pending.isEmpty()) {
                throw new BotValidationException(pending);
            }
            com.memetrade.bots.domain.AcceptanceDecision decision =
                    com.memetrade.bots.domain.RealDiscoveryAcceptancePolicy.forDraftStep(
                            marketOf(bot),
                            bot.selection().kind(),
                            com.memetrade.bots.domain.RealDiscoveryAcceptancePolicy.VALIDATION_STEP,
                            realDiscoveryAccepted);
            if (decision.refused()) {
                throw new RealDiscoveryAcceptanceRequired(RealDiscoveryAcceptanceRequired.Route.DRAFT_VALIDATE);
            }
            Change change = BotStateMachine.validate(bot.status());
            recordCreationFact(bot);
            Bot validated = saved(bot.toBuilder()
                    .status(change.after())
                    .draftStep(Math.max(bot.draftStep(), 3))
                    .updatedAt(clock.instant())
                    .build());
            if (decision == com.memetrade.bots.domain.AcceptanceDecision.ACCEPTED) {
                recordAcceptance(validated, person, com.memetrade.bots.domain.AcceptanceOrigin.WIZARD_VALIDATE);
            }
            return validated;
        }
        if (bot.virtualBalance().isEmpty()) {
            pending.add(new Violation("virtualBalance", Violation.Code.VALIDATION_FAILED, "Informe o saldo virtual."));
        }
        if (bot.draftLimits().isEmpty()) {
            pending.add(new Violation("limits", Violation.Code.VALIDATION_FAILED, "Informe os limites."));
        }
        if (!pending.isEmpty()) {
            throw new BotValidationException(pending);
        }
        Change change = BotStateMachine.validate(bot.status());
        int version = bot.currentLimitsVersion().orElse(0) + 1;
        Instant now = clock.instant();
        bots.insertLimits(bot.botId(), version, bot.draftLimits().orElseThrow(), person.userId(), now);
        recordCreationFact(bot);
        return saved(bot.toBuilder()
                .status(change.after())
                .currentLimitsVersion(version)
                .draftStep(Math.max(bot.draftStep(), 3))
                .updatedAt(now)
                .build());
    }

    /**
     * BR1.4: the selection kind of the bot when it first leaves the draft, with the instant of its creation; a second
     * validation (after an edit returned it to DRAFT) changes nothing.
     */
    private void recordCreationFact(Bot bot) {
        creationFacts.recordOnce(bot.botId(), bot.scope(), bot.selection().kind(), bot.createdAt());
    }

    private Bot markStartStep(Bot bot) {
        if (bot.status().state() != com.memetrade.bots.api.BotState.VALIDATED) {
            throw new com.memetrade.bots.domain.BotRuleViolation(
                    com.memetrade.bots.domain.BotRuleViolation.Code.INVALID_TRANSITION, "Validate the bot first");
        }
        return saved(bot.toBuilder().draftStep(4).updatedAt(clock.instant()).build());
    }

    /** A VALIDATED bot being edited returns to DRAFT (BR1.7); any other state cannot be edited. */
    private Bot editable(Bot bot) {
        Change change = BotStateMachine.edit(bot.status());
        return bot.withStatus(change.after(), clock.instant());
    }

    private Bot saved(Bot bot) {
        bots.save(bot);
        return bot;
    }

    private static com.memetrade.bots.domain.BotMarket marketOf(Bot bot) {
        return bot.real() ? com.memetrade.bots.domain.BotMarket.REAL : com.memetrade.bots.domain.BotMarket.PAPER;
    }

    // ----- helpers -----

    /**
     * 261201-bot-delete-discovery U2 (BR4.3, BR2.2; SD-1, RD-2): under the lock of the bot, a bot marked as deleted is
     * {@code 409 BOT_CONFLICT} and nothing is written, also for the command that lost the race with the deletion.
     */
    private Bot lock(Principal person, UUID botId) {
        Bot bot = locks.lockBot(botId, TenantScope.of(person)).orElseThrow(BotNotFoundException::new);
        if (deletionMarks != null && deletionMarks.isMarked(botId, person.tenantId())) {
            throw new com.memetrade.bots.domain.BotRuleViolation(
                    com.memetrade.bots.domain.BotRuleViolation.Code.CONFLICT, "The bot was deleted");
        }
        return bot;
    }

    private com.memetrade.realexecution.api.PositionClose positionClose;

    /** 261201-bot-delete-discovery U4 (BR4.4): the open close request of a REAL bot, read under its lock. */
    @org.springframework.beans.factory.annotation.Autowired
    void usePositionClose(com.memetrade.realexecution.api.PositionClose positionClose) {
        this.positionClose = positionClose;
    }

    /**
     * 261201-bot-delete-discovery U4 (BR4.4; RD-4): a REAL bot whose positions are being closed is not activated,
     * resumed nor edited: {@code 409 BOT_CONFLICT} with the reason {@code CLOSE_PENDING}, nothing written. Every item
     * ends (BR1.7), so the block lasts at most the sales and their waits.
     */
    private void requireNoOpenClose(Bot bot) {
        if (bot.real()
                && positionClose != null
                && positionClose.hasOpen(bot.scope().tenantId(), bot.botId())) {
            throw new com.memetrade.bots.domain.BotRuleViolation(
                    com.memetrade.bots.domain.BotRuleViolation.Code.CONFLICT,
                    "The positions of the bot are being closed",
                    "CLOSE_PENDING");
        }
    }

    private com.memetrade.bots.infra.JdbcBotDeletionRepository deletionMarks;

    /** 261201-bot-delete-discovery U2 (BR4.3): the deletion mark read under the lock of every command. */
    @org.springframework.beans.factory.annotation.Autowired
    void useDeletionMarks(com.memetrade.bots.infra.JdbcBotDeletionRepository deletionMarks) {
        this.deletionMarks = deletionMarks;
    }

    private BotLimits currentLimits(Bot bot) {
        int version = bot.currentLimitsVersion()
                .orElseThrow(() -> new IllegalStateException("A started bot has a limits version"));
        return bots.limits(bot.botId(), version)
                .orElseThrow(() -> new IllegalStateException("Missing limits version " + version));
    }

    /**
     * BR2.4: the realized loss of the UTC day with fees, from C13 with the owner's principal and any token of the bot
     * (the day loss does not depend on it): the first explicit token, else the first token with a position, else the
     * neutral token, which never has a position.
     */
    private BigDecimal dayLoss(Bot bot) {
        TokenId token = bot.selection().tokens().stream()
                .findFirst()
                .or(() -> ledger.positions(bot.botId()).stream()
                        .filter(position -> position.quantity().signum() > 0)
                        .map(position -> new TokenId(position.chain(), position.tokenMint()))
                        .findFirst())
                .orElse(NEUTRAL_TOKEN);
        LocalDate day = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        return risk.snapshot(bot.botId(), token.chain(), token.mint(), day).realizedDayLossWithFees();
    }

    /** BR2.11: the kill switch (shared), the owner row and the bot, in this order, for start and resume. */
    private Locked lockCounting(Principal person, UUID botId) {
        boolean systemPaused = locks.lockSystemPauseShared();
        locks.lockOwner(TenantScope.of(person));
        return new Locked(lock(person, botId), systemPaused);
    }

    /**
     * One command: the lock timeout, then the row locks ({@code prepare}, BEFORE the idempotency claim, so a lock that
     * is not obtained in time fails cleanly with {@code 503} and a repeated key waits for the bot like the first one),
     * then the claim of the common mechanism and the change.
     */
    private <T> IdempotentResponse command(
            Principal person,
            IdempotentOperation operation,
            IdempotencyKey key,
            String content,
            int status,
            Supplier<T> prepare,
            java.util.function.Function<T, Bot> action) {
        return command(person, operation, key, locked -> content, status, prepare, action);
    }

    /**
     * 261201-bot-delete-discovery U3 (BR1.10): the content compared by the key computed from the rows locked, so the
     * field of the acceptance enters it as the policy reads it for that bot (an ignored field is normalised).
     */
    private <T> IdempotentResponse command(
            Principal person,
            IdempotentOperation operation,
            IdempotencyKey key,
            java.util.function.Function<T, String> content,
            int status,
            Supplier<T> prepare,
            java.util.function.Function<T, Bot> action) {
        return transactions.execute(transaction -> {
            locks.applyCommandTimeouts();
            T locked = prepare.get();
            IdempotencyRequest request = new IdempotencyRequest(
                    operation, IdempotencyScope.authenticated(person, operation), key, sha256(content.apply(locked)));
            return idempotency.execute(request, () -> {
                Bot bot = action.apply(locked);
                String body = write(BotSummaryView.of(bot, clock.instant()));
                return IdempotentOutcome.of(IdempotentResponse.fresh(status, body));
            });
        });
    }

    private static BotValidationException invalid(String field, String message) {
        return new BotValidationException(List.of(new Violation(field, Violation.Code.VALIDATION_FAILED, message)));
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A bot answer could not be serialised", failure);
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
