package com.memetrade.pnl.application;

import com.memetrade.botwallet.api.RealStateQuery;
import com.memetrade.ledger.api.NetworkOrderKey;
import com.memetrade.ledger.api.RealCostMethod;
import com.memetrade.ledger.api.RealEntryKind;
import com.memetrade.ledger.api.RealLedger;
import com.memetrade.ledger.api.RealLedgerVersion;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.api.BotEntry;
import com.memetrade.pnl.api.CostPath;
import com.memetrade.pnl.api.LamportsValue;
import com.memetrade.pnl.api.PnlMarket;
import com.memetrade.pnl.api.PnlWindow;
import com.memetrade.pnl.api.RealBotPnlLine;
import com.memetrade.pnl.api.RealBotPnlQuery;
import com.memetrade.pnl.api.RealModePnl;
import com.memetrade.pnl.api.RealModeTotal;
import com.memetrade.pnl.api.RealPnlLineCursorRejected;
import com.memetrade.pnl.api.RealPnlLineItem;
import com.memetrade.pnl.api.RealPnlLinePage;
import com.memetrade.pnl.api.RealPnlUnavailable;
import com.memetrade.pnl.infra.PnlByModeProperties;
import com.memetrade.pnl.infra.PnlRealProperties;
import com.memetrade.pnl.real.OrderAttribution;
import com.memetrade.pnl.real.RealPnlEngine;
import com.memetrade.pnl.real.RealPnlReconciliation;
import com.memetrade.pnl.real.RealPnlResult;
import com.memetrade.pnl.real.ReconciliationResult;
import com.memetrade.realexecution.api.RealExecutionPort;
import com.memetrade.realexecution.api.RealOrderState;
import com.memetrade.realexecution.api.RealOrderView;
import com.memetrade.realexecution.api.RealSide;
import com.memetrade.realexecution.api.SettledOrdersVersion;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.jdbc.ReadDeadline;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261121-paper-real-unico U2 (C10, the "V2" of {@link RealBotPnlQuery}; F1 to F5, F8, BR8.6, BR8.7, BR10.1 to BR10.3,
 * F-2, D-NFR1, NFR1.12, NFR1.13, NFR1.15, NFR1.16): the P&L REAL by bot of a person, ONE pass, in a read-only
 * transaction in REPEATABLE READ (the orders and the rows see the same snapshot, so the reconciliation is exact), with
 * {@code set local work_mem}; one connection of the main pool from start to end; no lock, no write.
 *
 * <ol>
 *   <li>the attribution (path {@code PNL}, at most 500 ms inside the deadline of the block, timed by
 *       {@code pnl_real_attribution_read_seconds{path="PNL"}}): the REAL bots of the person (C8) and its settled orders
 *       in a stream (C13) into a compact index by id, the cap {@code real-max-orders} counted in the stream (F-2); an
 *       order of a bot outside the directory is UNKNOWN_BOT (BR3.4);
 *   <li>the trading rows of the person's bot wallets in network order (C12), applied one by one by
 *       {@link RealPnlEngine}, under the deadline of the block;
 *   <li>the prices once, only for the mints with an open position (NFR1.13);
 *   <li>the reconciliation; a mismatch goes to the {@link ReconciliationAuditGate} and leaves the block UNAVAILABLE;
 *       its audit is written only after the read transaction ended (review R-01).
 * </ol>
 *
 * The deadline of the block is the {@code statement_timeout} the pool {@code pnl-mode-block} set on the transaction
 * (what is left of its 800 ms), or {@code block-timeout} when called on its own. Any failure of a read is
 * {@link RealPnlUnavailable}: {@code TIMEOUT} for a deadline ({@code 57014} or the deadline at a row), the class of the
 * failure otherwise; never a partial number.
 */
@Service
@ProcessRole(ProcessRole.Kind.API)
public class RealBotPnl implements RealBotPnlQuery, DisposableBean {

    /** BR6.5: only these rows enter the P&L; the inheritance of the slot is computed over every row before the filter. */
    static final Set<RealEntryKind> TRADING = EnumSet.of(
            RealEntryKind.SWAP_FILL_IN, RealEntryKind.SWAP_FILL_OUT, RealEntryKind.NETWORK_FEE, RealEntryKind.RENT);

    private final RealLedger ledger;
    private final RealExecutionPort orders;
    private final BotDirectory directory;
    private final RealStateQuery wallets;
    private final RealCostMethod method;
    private final RealLamportPrices prices;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate read;
    private final Clock clock;
    private final PnlRealMetrics metrics;
    private final PnlRealProperties properties;
    private final Duration blockTimeout;
    private final int maxOrders;
    private final ReconciliationAuditGate gate;
    private static final Logger log = LoggerFactory.getLogger(RealBotPnl.class);

    private final RealPassCache<PersonPass> passes;
    private final TransactionTemplate build;
    private final ThreadPoolExecutor builders;

    /**
     * After the load of 0a3e933 (founder decision): the passes are made by {@code BUILDERS} threads of their own, at most
     * {@code BUILD_QUEUE} waiting, each in its own read transaction under {@code BUILD_TIMEOUT}; never the deadline of
     * a read, so a pass late for its read is still kept for the next one.
     */
    static final int BUILDERS = 2;

    static final int BUILD_QUEUE = 32;
    static final Duration BUILD_TIMEOUT = Duration.ofSeconds(10);

    public RealBotPnl(
            RealLedger ledger,
            RealExecutionPort orders,
            BotDirectory directory,
            RealStateQuery wallets,
            RealCostMethod method,
            RealLamportPrices prices,
            JdbcTemplate jdbc,
            PlatformTransactionManager transactions,
            Clock clock,
            PnlRealMetrics metrics,
            PnlRealProperties properties,
            PnlByModeProperties byMode,
            ReconciliationAuditGate gate) {
        this.ledger = ledger;
        this.orders = orders;
        this.directory = directory;
        this.wallets = wallets;
        this.method = method;
        this.prices = prices;
        this.jdbc = jdbc;
        this.read = new TransactionTemplate(transactions);
        this.read.setReadOnly(true);
        this.read.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.read.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.clock = clock;
        this.metrics = metrics;
        this.properties = properties;
        this.blockTimeout = byMode.blockTimeout();
        this.maxOrders = byMode.realMaxOrders();
        this.gate = gate;
        this.passes = new RealPassCache<>(properties.passCache(), clock, metrics);
        this.build = new TransactionTemplate(transactions);
        this.build.setReadOnly(true);
        this.build.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.build.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        AtomicInteger named = new AtomicInteger();
        this.builders = new ThreadPoolExecutor(
                BUILDERS, BUILDERS, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(BUILD_QUEUE), task -> {
                    Thread thread = new Thread(task, "pnl-real-pass-" + named.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
        if (properties.attribution().pnlTimeout().compareTo(blockTimeout) >= 0) {
            throw new IllegalArgumentException(
                    "memetrade.pnl.real.attribution.pnl-timeout must be below memetrade.pnl.by-mode.block-timeout");
        }
    }

    @Override
    public RealModePnl modePnl(UUID tenantId, UUID userId, PnlWindow window) {
        return pass(tenantId, userId, window).pnl();
    }

    @Override
    public Optional<RealBotPnlLine> botPnl(UUID tenantId, UUID userId, UUID botId, PnlWindow window) {
        Optional<BotEntry> bot =
                directory.botOf(tenantId, userId, botId).filter(entry -> entry.market() == PnlMarket.REAL);
        if (bot.isEmpty()) {
            return Optional.empty();
        }
        // F5: the whole pass of the person, because the proration depends on every holder; only the line leaves.
        return pass(tenantId, userId, window).pnl().lines().stream()
                .filter(line -> line.botId().equals(botId))
                .findFirst();
    }

    /**
     * 261121-paper-real-unico U3 (C5, C10 {@code botLines}; BR4.2, BR4.3, BR4.6, NFR1.3, NFR1.11, NFR2.3): the SAME pass
     * of the person as {@link #modePnl} with the window ALL, with a collector of the lines of the bot; no calculation of
     * its own, and a mismatch of the reconciliation fails it like the block. The lines are sorted by the network order
     * key of their event (an attempt of the mode Assinada takes the key of the event before it), then by the order the
     * pass applied them and by the order of {@code origin}; the page is read from the newest and starts after the line
     * of the anchor, found by its identity.
     */
    @Override
    public Optional<RealPnlLinePage> botLines(
            UUID tenantId, UUID userId, UUID botId, Optional<String> cursor, int limit) {
        if (limit < 1 || limit > MAX_LINES) {
            throw new IllegalArgumentException("limit is 1 to " + MAX_LINES);
        }
        Optional<BotLinesCursor.Anchor> anchor = cursor.map(text -> BotLinesCursor.parse(text, botId));
        Optional<BotEntry> bot =
                directory.botOf(tenantId, userId, botId).filter(entry -> entry.market() == PnlMarket.REAL);
        if (bot.isEmpty()) {
            return Optional.empty();
        }
        Map<UUID, RealSide> sides = new HashMap<>();
        List<RealPnlEngine.CollectedLine> collected = new ArrayList<>();
        pass(
                tenantId,
                userId,
                PnlWindow.all(),
                line -> {
                    if (line.botId().equals(botId)) {
                        collected.add(line);
                    }
                },
                sides);
        collected.sort(NEWEST_FIRST);
        int start = 0;
        if (anchor.isPresent()) {
            start = -1;
            for (int i = 0; i < collected.size() && start < 0; i++) {
                RealPnlEngine.CollectedLine line = collected.get(i);
                if (anchor.get().matches(line.identity(), line.origin())) {
                    start = i + 1;
                }
            }
            if (start < 0) {
                throw new RealPnlLineCursorRejected("The line of the cursor is not among the lines of the bot.");
            }
        }
        int end = Math.min(collected.size(), start + limit);
        List<RealPnlLineItem> items = new ArrayList<>();
        for (RealPnlEngine.CollectedLine line : collected.subList(start, end)) {
            items.add(item(line, sides));
        }
        Optional<String> next = end < collected.size() && !items.isEmpty()
                ? Optional.of(BotLinesCursor.encode(
                        botId, items.getLast().identity(), items.getLast().origin()))
                : Optional.empty();
        return Optional.of(new RealPnlLinePage(items, next));
    }

    /** The largest page of C5. */
    static final int MAX_LINES = 100;

    /** Newest first: the key of the event, then the order of application, descending; ties by the origin. */
    static final Comparator<RealPnlEngine.CollectedLine> NEWEST_FIRST =
            Comparator.<RealPnlEngine.CollectedLine, NetworkOrderKey>comparing(
                            line -> line.key().orElse(null),
                            Comparator.nullsFirst(Comparator.<NetworkOrderKey>naturalOrder()))
                    .thenComparingLong(RealPnlEngine.CollectedLine::sequence)
                    .reversed()
                    .thenComparing(RealPnlEngine.CollectedLine::origin);

    private static RealPnlLineItem item(RealPnlEngine.CollectedLine line, Map<UUID, RealSide> sides) {
        RealPnlLineItem.Side side = line.side().orElseGet(() -> line.orderId()
                .map(sides::get)
                .map(known -> known == RealSide.SELL ? RealPnlLineItem.Side.SELL : RealPnlLineItem.Side.BUY)
                .orElse(RealPnlLineItem.Side.BUY));
        return new RealPnlLineItem(
                line.at(),
                side,
                line.mint(),
                line.origin(),
                line.tokenBaseUnits(),
                line.amountLamports(),
                line.feeLamports(),
                line.realizedLamports(),
                line.identity());
    }

    /** BR10.3: the total and the positions of {@code GET /api/v1/real/pnl}, since the beginning. */
    public RealPnlResult realPnl(UUID tenantId, UUID userId) {
        return pass(tenantId, userId, PnlWindow.all());
    }

    /** The outcome of the read transaction: the result and its deadline for the audit of a mismatch. */
    private record Pass(RealPnlResult result, ReadDeadline block) {}

    /** A pass made by a builder, with the version of the data of its own snapshot (null when unknown). */
    private record Built(DataVersion version, Optional<PersonPass> pass) {}

    /**
     * Loop-back 2 (decision F8): the pass of the person without a window, closed, with the lines of its bots (C5) and
     * the side of each order it read; read by any number of reads at the same time, never changed after it is made.
     */
    private record PersonPass(
            RealPnlEngine engine,
            List<RealPnlEngine.CollectedLine> lines,
            Map<UUID, RealSide> sides,
            Set<String> open) {

        long events() {
            return (long) engine.marks() + lines.size();
        }
    }

    /**
     * Loop-back 2 (decision F8): everything that changes what the pass reads: the REAL bots of the person (C8), its bot
     * wallets, the rows of their ledger with their slots (C12) and its settled orders (C13). Null when one is unknown.
     */
    private record DataVersion(
            List<BotEntry> bots, List<UUID> wallets, RealLedgerVersion ledger, SettledOrdersVersion orders) {}

    private RealPnlResult pass(UUID tenantId, UUID userId, PnlWindow window) {
        return pass(tenantId, userId, window, null, null);
    }

    private RealPnlResult pass(
            UUID tenantId,
            UUID userId,
            PnlWindow window,
            RealPnlEngine.LineCollector collector,
            Map<UUID, RealSide> sides) {
        Pass pass;
        try {
            pass = read.execute(status -> {
                Pass computed = compute(tenantId, userId, window, collector, sides);
                // An UNKNOWN_BOT found inside a @Transactional read of another module (the stream of the orders or of
                // the ledger) marks the shared transaction rollback-only. When this read owns the transaction it ends
                // it with an explicit rollback (it only read), so the mismatch reaches the audit gate instead of an
                // UnexpectedRollbackException; inside the transaction of a block, the gate throws and the block rolls
                // back.
                if (computed.result().reconciliation().status() == ReconciliationResult.Status.MISMATCH
                        && status.isNewTransaction()) {
                    status.setRollbackOnly();
                }
                return computed;
            });
        } catch (RealPnlUnavailable unavailable) {
            throw unavailable;
        } catch (RuntimeException failure) {
            throw new RealPnlUnavailable(
                    ReadDeadline.isTimeout(failure)
                            ? RealPnlUnavailable.TIMEOUT
                            : failure.getClass().getSimpleName(),
                    failure);
        }
        if (pass.result().reconciliation().status() == ReconciliationResult.Status.MISMATCH) {
            passes.forget(tenantId, userId);
            ReconciliationMismatch mismatch =
                    gate.onMismatch(tenantId, userId, pass.result().reconciliation());
            // Review R-01 (decision of the founder of 2026-11-23): the audit is written only once the read transaction
            // has ended. When this read owned it, it ended above: write now. Inside the transaction of a block (still
            // open), the pool of the blocks writes it after that transaction (AfterBlockRelease).
            if (!TransactionSynchronizationManager.isActualTransactionActive()) {
                mismatch.afterTransaction();
            }
            throw mismatch;
        }
        return pass.result();
    }

    private Pass compute(
            UUID tenantId,
            UUID userId,
            PnlWindow window,
            RealPnlEngine.LineCollector collector,
            Map<UUID, RealSide> sides) {
        ReadDeadline block = ReadDeadline.after(clock, blockBudget());
        ReadDeadline attribution = block.within(properties.attribution().pnlTimeout());
        jdbc.execute("set local work_mem = '" + properties.read().workMemSetting() + "'");

        // Steps 1 and 2 of F1, then the version of the data in the same snapshot (loop-back 2, decision F8).
        long started = System.nanoTime();
        List<BotEntry> realBots;
        List<UUID> walletIds;
        DataVersion version;
        try {
            attribution.applyStatementTimeout(jdbc::execute);
            realBots = List.copyOf(directory.botsOf(tenantId, userId, PnlMarket.REAL));
            walletIds = List.copyOf(wallets.botWalletIds(tenantId, userId));
            if (realBots.isEmpty() && walletIds.isEmpty()) {
                metrics.attributionRead(CostPath.PNL, PnlRealMetrics.Outcome.OK, elapsed(started));
                return new Pass(empty(window), block);
            }
            version = version(tenantId, userId, realBots, walletIds);
        } catch (RuntimeException failure) {
            metrics.attributionRead(
                    CostPath.PNL,
                    ReadDeadline.isTimeout(failure) ? PnlRealMetrics.Outcome.TIMEOUT : PnlRealMetrics.Outcome.ERROR,
                    elapsed(started));
            throw failure;
        }

        // After the load of c5b3a66 (founder decision): the attribution of the path PNL times what the read waits for.
        // A
        // read that does not make its own pass waited for the check of its version (and, when it joined a builder, for
        // the builder, which TIMEOUT and LATE count); the passes of the builders are timed apart (pnl.real.pass.build).
        Duration versionTook = elapsed(started);
        Optional<PersonPass> reused = passes.reuse(tenantId, userId, version, () -> refresh(tenantId, userId));
        PersonPass person;
        if (reused.isPresent()) {
            metrics.attributionRead(CostPath.PNL, PnlRealMetrics.Outcome.OK, versionTook);
            person = reused.get();
        } else {
            // One pass per person and version at a time, made by a builder (after the load of 0a3e933): the reads of
            // the
            // person wait for it at most what is left of their own deadline (then TIMEOUT, counted LATE, while the pass
            // goes on and is kept for the next read) and get its failure when it fails. An unknown version, no builder
            // free or a pass of another version: the read makes its own, as before, and keeps nothing.
            Optional<Optional<PersonPass>> built = Optional.empty();
            if (version != null) {
                RealPassCache.Flight<PersonPass> flight = passes.flight(tenantId, userId, version);
                if (!flight.leader() || build(tenantId, userId, version, flight)) {
                    built = flight.await(block.remaining());
                    metrics.attributionRead(CostPath.PNL, PnlRealMetrics.Outcome.OK, versionTook);
                }
            }
            Optional<PersonPass> pass = built.isPresent()
                    ? built.get()
                    : read(tenantId, userId, realBots, walletIds, attribution, block, started, this::attributionTimed);
            if (pass.isEmpty()) {
                return unknownBot(window, block);
            }
            person = pass.get();
        }

        // Steps 8 and 9: the prices of now, once, and the window asked; under the deadline of the block.
        block.check();
        Map<String, Optional<BigDecimal>> quotes =
                person.open().isEmpty() ? Map.of() : prices.lamportPrices(person.open());
        block.check();
        Instant now = clock.instant();
        RealPnlResult result = person.engine().finish(window, quotes, now);
        if (collector != null) {
            person.lines().forEach(collector::line);
        }
        if (sides != null) {
            sides.putAll(person.sides());
        }
        return new Pass(result, block);
    }

    /**
     * Hands the pass of the person to a builder; false (and the flight ended without a pass) when none is free. The
     * builder keeps it when it reconciles, then ends the flight: the pass for the version the reads asked, nothing for
     * another version (they make their own), or the failure of the pass.
     */
    private boolean build(UUID tenantId, UUID userId, DataVersion wanted, RealPassCache.Flight<PersonPass> flight) {
        try {
            builders.execute(() -> {
                try {
                    Built built = makeAndKeep(tenantId, userId);
                    if (wanted.equals(built.version())) {
                        flight.land(built.pass());
                    } else {
                        flight.crash();
                    }
                } catch (RuntimeException failure) {
                    flight.fail(failure);
                }
            });
            return true;
        } catch (RejectedExecutionException full) {
            flight.crash();
            return false;
        }
    }

    /**
     * After the load of c5b3a66 (founder decision): a pass past its validity with the same version answered a read; a
     * builder makes it again off the reads. A failure leaves the pass kept as it is (still of the version of the data)
     * and is logged; the next validity tries again.
     */
    private void refresh(UUID tenantId, UUID userId) {
        try {
            builders.execute(() -> {
                try {
                    makeAndKeep(tenantId, userId);
                } catch (RuntimeException failure) {
                    log.warn(
                            "The refresh of a REAL P&L pass failed ({}); the pass kept stays until the next one",
                            failure.getClass().getSimpleName());
                }
            });
        } catch (RejectedExecutionException full) {
            log.warn("No builder free for the refresh of a REAL P&L pass; the pass kept stays until the next one");
        }
    }

    /**
     * The pass of a builder in its own read transaction, timed in {@code pnl.real.pass.build} and kept when it
     * reconciles since the beginning.
     */
    private Built makeAndKeep(UUID tenantId, UUID userId) {
        long started = System.nanoTime();
        Built built;
        try {
            built = build.execute(status -> {
                Built made = made(tenantId, userId);
                // A bot outside the person's found inside a @Transactional read of another module marked the
                // transaction rollback-only: it only read, so it ends with an explicit rollback (as in pass).
                if (made.pass().isEmpty()) {
                    status.setRollbackOnly();
                }
                return made;
            });
        } catch (RuntimeException failure) {
            metrics.passBuild(
                    ReadDeadline.isTimeout(failure) ? PnlRealMetrics.Outcome.TIMEOUT : PnlRealMetrics.Outcome.ERROR,
                    elapsed(started));
            throw failure;
        }
        metrics.passBuild(
                built.pass().isPresent() ? PnlRealMetrics.Outcome.OK : PnlRealMetrics.Outcome.UNKNOWN_BOT,
                elapsed(started));
        built.pass()
                .filter(this::reconciled)
                .ifPresent(pass -> passes.keep(tenantId, userId, built.version(), pass, pass.events()));
        return built;
    }

    private void attributionTimed(PnlRealMetrics.Outcome outcome, Duration took) {
        metrics.attributionRead(CostPath.PNL, outcome, took);
    }

    /** The pass of a builder: steps 1 to 7 of F1 in its own snapshot, under {@code BUILD_TIMEOUT}. */
    private Built made(UUID tenantId, UUID userId) {
        jdbc.execute("set local work_mem = '" + properties.read().workMemSetting() + "'");
        ReadDeadline deadline = ReadDeadline.after(clock, BUILD_TIMEOUT);
        deadline.applyStatementTimeout(jdbc::execute);
        long started = System.nanoTime();
        List<BotEntry> realBots = List.copyOf(directory.botsOf(tenantId, userId, PnlMarket.REAL));
        List<UUID> walletIds = List.copyOf(wallets.botWalletIds(tenantId, userId));
        DataVersion version =
                realBots.isEmpty() && walletIds.isEmpty() ? null : version(tenantId, userId, realBots, walletIds);
        if (version == null) {
            return new Built(null, Optional.empty());
        }
        return new Built(
                version,
                read(tenantId, userId, realBots, walletIds, deadline, deadline, started, (outcome, took) -> {}));
    }

    /** Only a pass whose reconciliation since the beginning is MATCH is kept (a mismatch is never reused). */
    private boolean reconciled(PersonPass pass) {
        return pass.engine()
                        .finish(PnlWindow.all(), Map.of(), clock.instant())
                        .reconciliation()
                        .status()
                == ReconciliationResult.Status.MATCH;
    }

    @Override
    public void destroy() {
        builders.shutdownNow();
    }

    /**
     * Loop-back 2 (decision F8): the version of everything the pass reads, in the snapshot of the read; null when the
     * ledger or the orders cannot tell (nothing is then reused nor kept).
     */
    private DataVersion version(UUID tenantId, UUID userId, List<BotEntry> realBots, List<UUID> walletIds) {
        Optional<RealLedgerVersion> rows = ledger.dataVersion(tenantId, walletIds);
        Optional<SettledOrdersVersion> settled = orders.settledVersion(tenantId, userId);
        if (rows == null || rows.isEmpty() || settled == null || settled.isEmpty()) {
            return null;
        }
        return new DataVersion(realBots, walletIds, rows.get(), settled.get());
    }

    /**
     * Steps 3 to 7 of F1: the settled orders in a stream into the compact index (the attribution, under its own budget)
     * and the rows of the wallets in network order into the pass without a window, which collects the lines of every bot
     * and the side of every order. Empty for an order or a row of a bot outside the REAL bots of the person (BR3.4).
     */
    private Optional<PersonPass> read(
            UUID tenantId,
            UUID userId,
            List<BotEntry> realBots,
            List<UUID> walletIds,
            ReadDeadline attribution,
            ReadDeadline block,
            long started,
            BiConsumer<PnlRealMetrics.Outcome, Duration> timed) {
        Map<UUID, BotEntry> bots = new LinkedHashMap<>();
        realBots.forEach(bot -> bots.put(bot.botId(), bot));
        Map<UUID, OrderAttribution> index = new HashMap<>();
        List<OrderAttribution> attempts = new ArrayList<>();
        Map<UUID, RealSide> sides = new HashMap<>();
        try {
            int[] count = {0};
            orders.streamSettledOrders(tenantId, userId, attribution, view -> {
                if (++count[0] > maxOrders) {
                    throw new RealPnlUnavailable(RealPnlUnavailable.TOO_MANY_ORDERS);
                }
                OrderAttribution order = attributionOf(view);
                sides.put(view.realOrderId(), view.side());
                order.botId().ifPresent(botId -> bots.computeIfAbsent(botId, id -> spotBot(tenantId, userId, id)));
                index.put(order.realOrderId(), order);
                if (order.virtualAttempt()) {
                    attempts.add(order);
                }
            });
        } catch (UnknownBotOfAnOrder unknown) {
            timed.accept(PnlRealMetrics.Outcome.UNKNOWN_BOT, elapsed(started));
            return Optional.empty();
        } catch (RuntimeException failure) {
            timed.accept(
                    ReadDeadline.isTimeout(failure) ? PnlRealMetrics.Outcome.TIMEOUT : PnlRealMetrics.Outcome.ERROR,
                    elapsed(started));
            throw failure;
        }
        timed.accept(PnlRealMetrics.Outcome.OK, elapsed(started));

        // Steps 4 to 7: the rows in network order, under the deadline of the block.
        List<BotEntry> holders = new ArrayList<>(bots.values());
        holders.sort(Comparator.comparing(BotEntry::createdAt)
                .thenComparing(bot -> bot.botId().toString().toLowerCase(Locale.ROOT)));
        List<RealPnlEngine.CollectedLine> lines = new ArrayList<>();
        RealPnlEngine engine = RealPnlEngine.timeline(
                method, holders, attribution(tenantId, userId, index, bots, sides), attempts, lines::add);
        try {
            if (!walletIds.isEmpty()) {
                block.applyStatementTimeout(jdbc::execute);
                ledger.streamInNetworkOrder(tenantId, walletIds, TRADING, block, engine::accept);
            }
            Set<String> open = engine.openMints();
            return Optional.of(new PersonPass(engine, List.copyOf(lines), Map.copyOf(sides), Set.copyOf(open)));
        } catch (RealPnlEngine.UnknownBot | UnknownBotOfAnOrder unknown) {
            return Optional.empty();
        }
    }

    /** The orders of the index, or read on the spot (confirmed meanwhile); the bots of the person, or read on the spot. */
    private RealPnlEngine.Attribution attribution(
            UUID tenantId,
            UUID userId,
            Map<UUID, OrderAttribution> index,
            Map<UUID, BotEntry> bots,
            Map<UUID, RealSide> sides) {
        return new RealPnlEngine.Attribution() {
            @Override
            public Optional<OrderAttribution> order(UUID realOrderId) {
                OrderAttribution known = index.get(realOrderId);
                if (known != null) {
                    return Optional.of(known);
                }
                Optional<OrderAttribution> read = orders.settledOrder(tenantId, userId, realOrderId)
                        .map(view -> {
                            if (sides != null) {
                                sides.put(view.realOrderId(), view.side());
                            }
                            return attributionOf(view);
                        });
                read.ifPresent(found -> index.put(realOrderId, found));
                return read;
            }

            @Override
            public Optional<BotEntry> bot(UUID botId) {
                BotEntry known = bots.get(botId);
                if (known != null) {
                    return Optional.of(known);
                }
                Optional<BotEntry> read =
                        directory.botOf(tenantId, userId, botId).filter(bot -> bot.market() == PnlMarket.REAL);
                read.ifPresent(found -> bots.put(botId, found));
                return read;
            }
        };
    }

    /** BR3.4: a bot of an order outside the bots of step 1, read on the spot; not a REAL bot of the person stops. */
    private BotEntry spotBot(UUID tenantId, UUID userId, UUID botId) {
        return directory
                .botOf(tenantId, userId, botId)
                .filter(bot -> bot.market() == PnlMarket.REAL)
                .orElseThrow(UnknownBotOfAnOrder::new);
    }

    static OrderAttribution attributionOf(RealOrderView order) {
        return new OrderAttribution(
                order.realOrderId(),
                order.botId(),
                "USER_LIQUIDATION".equals(order.origin()),
                order.state() == RealOrderState.FAILED,
                order.mint(),
                order.feeLamports().orElse(0L),
                order.feePayer().map("MAIN_WALLET"::equals).orElse(false),
                order.updatedAt(),
                order.botWalletId());
    }

    /**
     * The deadline of the block: the {@code statement_timeout} the pool of the blocks set (what is left of it), or the
     * block-timeout when the read runs on its own (no statement timeout).
     */
    private Duration blockBudget() {
        String raw = jdbc.queryForObject("show statement_timeout", String.class);
        Duration set = parse(raw);
        return set.isZero() || set.compareTo(blockTimeout) > 0 ? blockTimeout : set;
    }

    /** {@code show statement_timeout}: {@code 0}, {@code 750ms}, {@code 1s}, {@code 2min}... ; anything else is unset. */
    static Duration parse(String raw) {
        if (raw == null) {
            return Duration.ZERO;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        try {
            if (value.endsWith("ms")) {
                return Duration.ofMillis(
                        Long.parseLong(value.substring(0, value.length() - 2).trim()));
            }
            if (value.endsWith("min")) {
                return Duration.ofMinutes(
                        Long.parseLong(value.substring(0, value.length() - 3).trim()));
            }
            if (value.endsWith("s")) {
                return Duration.ofSeconds(
                        Long.parseLong(value.substring(0, value.length() - 1).trim()));
            }
            return Duration.ofMillis(Long.parseLong(value));
        } catch (NumberFormatException unexpected) {
            // An unexpected format of the server: no limit of its own, the block-timeout applies.
            return Duration.ZERO;
        }
    }

    private Pass unknownBot(PnlWindow window, ReadDeadline block) {
        RealModePnl nothing = new RealModePnl(List.of(), Optional.empty(), zero(), false);
        return new Pass(new RealPnlResult(nothing, RealPnlReconciliation.unknownBot(window), List.of()), block);
    }

    /** F1 step 2: no REAL bot and no bot wallet: the empty block, reconciled by construction. */
    private RealPnlResult empty(PnlWindow window) {
        return new RealPnlResult(
                new RealModePnl(List.of(), Optional.empty(), zero(), true),
                new ReconciliationResult(
                        window, ReconciliationResult.Status.MATCH, 0, 0, Optional.of(0L), List.of(), Map.of()),
                List.of());
    }

    private RealModeTotal zero() {
        return new RealModeTotal(0, new LamportsValue.Known(0), 0, new LamportsValue.Known(0), clock.instant());
    }

    private static Duration elapsed(long started) {
        return Duration.ofNanos(System.nanoTime() - started);
    }

    /** BR3.4: an order of the stream names a bot that is not a REAL bot of the person. */
    private static final class UnknownBotOfAnOrder extends RuntimeException {
        private static final long serialVersionUID = 1L;

        UnknownBotOfAnOrder() {
            super("An order of the person names a bot that is not one of her REAL bots");
        }
    }
}
