package com.memetrade.pnl.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memetrade.botwallet.api.RealStateQuery;
import com.memetrade.ledger.api.NetworkOrderedEntry;
import com.memetrade.ledger.api.RealEntryKind;
import com.memetrade.ledger.api.RealLedger;
import com.memetrade.ledger.api.RealLedgerVersion;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.api.BotEntry;
import com.memetrade.pnl.api.BotPnlStatus;
import com.memetrade.pnl.api.PnlMarket;
import com.memetrade.pnl.api.PnlWindow;
import com.memetrade.pnl.api.RealModePnl;
import com.memetrade.pnl.api.RealPnlLinePage;
import com.memetrade.pnl.api.RealPnlUnavailable;
import com.memetrade.pnl.infra.PnlByModeProperties;
import com.memetrade.pnl.infra.PnlRealProperties;
import com.memetrade.pnl.real.Holder;
import com.memetrade.pnl.real.OrderAttribution;
import com.memetrade.pnl.real.PnlScenario;
import com.memetrade.pnl.real.RealCostBasis;
import com.memetrade.realexecution.api.RealExecutionPort;
import com.memetrade.realexecution.api.RealOrderView;
import com.memetrade.realexecution.api.SettledOrdersVersion;
import com.memetrade.shared.jdbc.ReadDeadline;
import com.memetrade.shared.jdbc.ReadDeadlineExceeded;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 261121-paper-real-unico U2, Etapa 29 (loop-back 2, decision F8; WRITTEN BEFORE THE CODE; NFR1.1, NFR1.6, NFR2.1): the
 * reads of {@link RealBotPnl} reuse the pass of the person while the version of its data is the same, over doubles of the
 * ports. The version is read at every read; the prices too (the unrealized is always the one of now). Anything that
 * changes what the pass reads (a row of the ledger, a slot, an order, a REAL bot, a wallet) makes a new pass; a failure
 * or a mismatch is never kept; another person never gets the pass of anyone; and the answer reused is the answer of a
 * pass made without memory.
 */
class RealPassReuseTest {

    private static final UUID TENANT = UUID.fromString("00000000-0000-0000-0000-0000000000e1");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000e2");
    private static final UUID OTHER_USER = UUID.fromString("00000000-0000-0000-0000-0000000000e3");
    private static final Holder A =
            Holder.bot(UUID.fromString("00000000-0000-0000-0000-00000000000a"), Instant.parse("2026-11-01T10:00:00Z"));
    private static final Holder B =
            Holder.bot(UUID.fromString("00000000-0000-0000-0000-00000000000b"), Instant.parse("2026-11-02T10:00:00Z"));
    private static final PnlWindow WEEK =
            new PnlWindow.Range(Instant.parse("2026-11-10T00:00:00Z"), Instant.parse("2026-11-17T00:00:00Z"));
    private static final RealLedgerVersion LEDGER =
            new RealLedgerVersion(12, 10, Optional.of(Instant.parse("2026-11-10T09:00:00Z")));
    private static final SettledOrdersVersion ORDERS =
            new SettledOrdersVersion(3, Optional.of(Instant.parse("2026-11-10T09:00:00Z")));

    private final RealLedger ledger = mock(RealLedger.class);
    private final RealExecutionPort execution = mock(RealExecutionPort.class);
    private final BotDirectory directory = mock(BotDirectory.class);
    private final RealStateQuery wallets = mock(RealStateQuery.class);
    private final RealLamportPrices prices = mock(RealLamportPrices.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ReconciliationAuditGate gate = mock(ReconciliationAuditGate.class);
    private final List<RealOrderView> extraOrders = new ArrayList<>();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private PnlScenario scenario = twoBots();
    private List<BotEntry> bots;
    private List<UUID> walletIds;
    private Optional<RealLedgerVersion> ledgerVersion = Optional.of(LEDGER);
    private Optional<SettledOrdersVersion> ordersVersion = Optional.of(ORDERS);
    private Clock clock = Clock.fixed(PnlScenario.NOW, ZoneOffset.UTC);
    private Duration ttl;

    private static PnlScenario twoBots() {
        PnlScenario scenario = new PnlScenario().bot(A).bot(B);
        scenario.buy(A, 100, 100_000_000L, 1_000L);
        scenario.buy(B, 100, 300_000_000L, 0);
        scenario.ownSale(A, 50, 100_000_000L, 0);
        return scenario;
    }

    /** The doubles fed by {@link #scenario} and the versions of the fields; {@code maxPeople} 0 keeps nothing. */
    private RealBotPnl query(int maxPeople) {
        bots = new ArrayList<>(scenario.bots());
        walletIds = new ArrayList<>(List.of(scenario.wallet));
        when(jdbc.queryForObject("show statement_timeout", String.class)).thenReturn("0");
        when(directory.botsOf(eq(TENANT), any(), eq(PnlMarket.REAL))).thenAnswer(call -> List.copyOf(bots));
        when(directory.botOf(eq(TENANT), any(), any())).thenAnswer(call -> bots.stream()
                .filter(bot -> bot.botId().equals(call.getArgument(2)))
                .findFirst());
        when(wallets.botWalletIds(eq(TENANT), any())).thenAnswer(call -> List.copyOf(walletIds));
        when(ledger.dataVersion(eq(TENANT), anyCollection())).thenAnswer(call -> ledgerVersion);
        when(execution.settledVersion(eq(TENANT), any())).thenAnswer(call -> ordersVersion);
        doAnswer(call -> {
                    Consumer<RealOrderView> consumer = call.getArgument(3);
                    scenario.orders().values().stream()
                            .map(RealBotPnlTest::view)
                            .forEach(consumer);
                    extraOrders.forEach(consumer);
                    return null;
                })
                .when(execution)
                .streamSettledOrders(eq(TENANT), any(), any(ReadDeadline.class), any());
        when(execution.settledOrder(eq(TENANT), any(), any())).thenReturn(Optional.empty());
        doAnswer(call -> {
                    Consumer<NetworkOrderedEntry> consumer = call.getArgument(4);
                    Set<RealEntryKind> kinds = call.getArgument(2);
                    scenario.entriesInNetworkOrder().stream()
                            .filter(entry -> kinds.contains(entry.kind()))
                            .forEach(consumer);
                    return null;
                })
                .when(ledger)
                .streamInNetworkOrder(eq(TENANT), anyCollection(), anySet(), any(ReadDeadline.class), any());
        when(prices.lamportPrices(anySet())).thenReturn(PnlScenario.price(PnlScenario.XYZ, 2_000_000L));
        when(gate.onMismatch(any(), any(), any())).thenReturn(new ReconciliationMismatch(() -> "true"));
        return new RealBotPnl(
                ledger,
                execution,
                directory,
                wallets,
                new RealCostBasis(),
                prices,
                jdbc,
                RealBotPnlTest.transactions(),
                clock,
                new PnlRealMetrics(registry),
                new PnlRealProperties(null, null, new PnlRealProperties.PassCache(maxPeople, null, ttl)),
                PnlByModeProperties.defaults(),
                gate);
    }

    private void passes(int expected) {
        verify(execution, times(expected)).streamSettledOrders(eq(TENANT), any(), any(ReadDeadline.class), any());
        verify(ledger, times(expected))
                .streamInNetworkOrder(eq(TENANT), anyCollection(), anySet(), any(ReadDeadline.class), any());
    }

    @Test
    void withTheSameVersionTheOtherReadsReuseThePassAndAnswerAsAPassWithoutMemory() {
        RealBotPnl reusing = query(32);

        RealModePnl all = reusing.modePnl(TENANT, USER, PnlWindow.all());
        RealModePnl week = reusing.modePnl(TENANT, USER, WEEK);
        Optional<RealPnlLinePage> lines = reusing.botLines(TENANT, USER, A.bot(), Optional.empty(), 100);
        var total = reusing.realPnl(TENANT, USER);

        passes(1);
        verify(prices, times(4)).lamportPrices(anySet());

        RealBotPnl fresh = query(0);
        assertThat(all).isEqualTo(fresh.modePnl(TENANT, USER, PnlWindow.all()));
        assertThat(week).isEqualTo(fresh.modePnl(TENANT, USER, WEEK));
        assertThat(lines).isEqualTo(fresh.botLines(TENANT, USER, A.bot(), Optional.empty(), 100));
        assertThat(total).isEqualTo(fresh.realPnl(TENANT, USER));
    }

    @Test
    void theUnrealizedIsAlwaysTheOneOfTheCurrentPrices() {
        RealBotPnl reusing = query(32);
        reusing.modePnl(TENANT, USER, PnlWindow.all());
        when(prices.lamportPrices(anySet())).thenReturn(PnlScenario.price(PnlScenario.XYZ, 5_000_000L));

        RealModePnl later = reusing.modePnl(TENANT, USER, PnlWindow.all());

        passes(1);
        RealBotPnl fresh = query(0);
        when(prices.lamportPrices(anySet())).thenReturn(PnlScenario.price(PnlScenario.XYZ, 5_000_000L));
        assertThat(later).isEqualTo(fresh.modePnl(TENANT, USER, PnlWindow.all()));
        assertThat(later).isNotEqualTo(query(0).modePnl(TENANT, USER, PnlWindow.all()));
    }

    @Test
    void eachChangeOfTheDataMakesANewPass() {
        List<UnaryOperator<RealPassReuseTest>> changes = List.of(
                test -> test.with(new RealLedgerVersion(13, 10, LEDGER.lastSlotAt())),
                test -> test.with(new RealLedgerVersion(12, 11, LEDGER.lastSlotAt())),
                test -> test.with(new RealLedgerVersion(12, 10, Optional.of(Instant.parse("2026-11-11T00:00:00Z")))),
                test -> test.with(new SettledOrdersVersion(4, ORDERS.lastUpdatedAt())),
                test -> test.with(new SettledOrdersVersion(3, Optional.of(Instant.parse("2026-11-11T00:00:00Z")))),
                test -> test.withBot(new BotEntry(
                        UUID.randomUUID(),
                        "novo",
                        PnlMarket.REAL,
                        "MOMENTUM_VOLUME",
                        BotPnlStatus.ACTIVE,
                        Instant.parse("2026-11-03T10:00:00Z"))),
                test -> test.withStatusOfB(BotPnlStatus.PAUSED),
                test -> test.withWallet(PnlScenario.SECOND_WALLET));
        for (int change = 0; change < changes.size(); change++) {
            RealPassReuseTest test = new RealPassReuseTest();
            RealBotPnl query = test.query(32);
            query.modePnl(TENANT, USER, PnlWindow.all());
            changes.get(change).apply(test);

            query.modePnl(TENANT, USER, PnlWindow.all());
            query.modePnl(TENANT, USER, PnlWindow.all());

            verify(test.execution, times(2).description("change " + change))
                    .streamSettledOrders(eq(TENANT), any(), any(ReadDeadline.class), any());
        }
    }

    private RealPassReuseTest with(RealLedgerVersion version) {
        ledgerVersion = Optional.of(version);
        return this;
    }

    private RealPassReuseTest with(SettledOrdersVersion version) {
        ordersVersion = Optional.of(version);
        return this;
    }

    private RealPassReuseTest withBot(BotEntry bot) {
        bots.add(bot);
        return this;
    }

    private RealPassReuseTest withStatusOfB(BotPnlStatus status) {
        BotEntry b = bots.get(1);
        bots.set(1, new BotEntry(b.botId(), b.name(), b.market(), b.templateId(), status, b.createdAt()));
        return this;
    }

    private RealPassReuseTest withWallet(UUID wallet) {
        walletIds.add(wallet);
        return this;
    }

    @Test
    void anUnknownVersionIsNeverReused() {
        RealBotPnl query = query(32);
        ledgerVersion = Optional.empty();
        query.modePnl(TENANT, USER, PnlWindow.all());
        query.modePnl(TENANT, USER, PnlWindow.all());
        passes(2);

        reset(execution, ledger);
        query = query(32);
        ordersVersion = Optional.empty();
        query.modePnl(TENANT, USER, PnlWindow.all());
        query.modePnl(TENANT, USER, PnlWindow.all());
        passes(2);
    }

    @Test
    void anotherPersonNeverGetsThePassOfAnyone() {
        RealBotPnl query = query(32);
        RealModePnl mine = query.modePnl(TENANT, USER, PnlWindow.all());
        scenario = new PnlScenario().bot(A);
        scenario.buy(A, 10, 7_000_000L, 0);

        RealModePnl theirs = query.modePnl(TENANT, OTHER_USER, PnlWindow.all());

        passes(2);
        assertThat(theirs).isNotEqualTo(mine);
        assertThat(theirs.total().realizedLamports()).isZero();
    }

    @Test
    void aMismatchIsNeverKept() {
        RealBotPnl query = query(32);
        UUID stranger = UUID.randomUUID();
        extraOrders.add(RealBotPnlTest.view(new OrderAttribution(
                UUID.randomUUID(), Optional.of(stranger), false, false, "XYZ", 0, false, PnlScenario.NOW)));

        for (int read = 0; read < 2; read++) {
            assertThatThrownBy(() -> query.modePnl(TENANT, USER, PnlWindow.all()))
                    .isInstanceOf(RealPnlUnavailable.class)
                    .extracting(failure -> ((RealPnlUnavailable) failure).causeLabel())
                    .isEqualTo(RealPnlUnavailable.RECONCILIATION_MISMATCH);
        }
        verify(execution, times(2)).streamSettledOrders(eq(TENANT), any(), any(ReadDeadline.class), any());
    }

    @Test
    void aFailureOrATimeoutIsNeverKept() {
        RealBotPnl query = query(32);
        doAnswer(call -> {
                    throw new ReadDeadlineExceeded(Duration.ofMillis(500));
                })
                .doAnswer(call -> {
                    throw new DataAccessResourceFailureException("down");
                })
                .doAnswer(call -> {
                    Consumer<NetworkOrderedEntry> consumer = call.getArgument(4);
                    Set<RealEntryKind> kinds = call.getArgument(2);
                    scenario.entriesInNetworkOrder().stream()
                            .filter(entry -> kinds.contains(entry.kind()))
                            .forEach(consumer);
                    return null;
                })
                .when(ledger)
                .streamInNetworkOrder(eq(TENANT), anyCollection(), anySet(), any(ReadDeadline.class), any());

        assertThatThrownBy(() -> query.modePnl(TENANT, USER, PnlWindow.all()))
                .isInstanceOf(RealPnlUnavailable.class)
                .extracting(failure -> ((RealPnlUnavailable) failure).causeLabel())
                .isEqualTo(RealPnlUnavailable.TIMEOUT);
        assertThatThrownBy(() -> query.modePnl(TENANT, USER, PnlWindow.all())).isInstanceOf(RealPnlUnavailable.class);
        RealModePnl third = query.modePnl(TENANT, USER, PnlWindow.all());
        query.modePnl(TENANT, USER, PnlWindow.all());

        passes(3);
        assertThat(third).isEqualTo(query(0).modePnl(TENANT, USER, PnlWindow.all()));
    }

    /**
     * After the load of 5f18a57 (WRITTEN BEFORE THE CODE): a read of the person that arrives while her pass is being
     * made waits for it and answers its own window from it; the two reads make ONE pass.
     */
    @Test
    void theConcurrentReadsOfAPersonMakeOnePass() throws Exception {
        RealBotPnl query = query(32);
        java.util.concurrent.CountDownLatch inStream = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        doAnswer(call -> {
                    inStream.countDown();
                    assertThat(release.await(5, java.util.concurrent.TimeUnit.SECONDS))
                            .isTrue();
                    Consumer<NetworkOrderedEntry> consumer = call.getArgument(4);
                    Set<RealEntryKind> kinds = call.getArgument(2);
                    scenario.entriesInNetworkOrder().stream()
                            .filter(entry -> kinds.contains(entry.kind()))
                            .forEach(consumer);
                    return null;
                })
                .when(ledger)
                .streamInNetworkOrder(eq(TENANT), anyCollection(), anySet(), any(ReadDeadline.class), any());
        java.util.concurrent.ExecutorService two = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first = two.submit(() -> query.modePnl(TENANT, USER, PnlWindow.all()));
            assertThat(inStream.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            var second = two.submit(() -> query.modePnl(TENANT, USER, WEEK));
            long until = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
            while (registry.get(PnlRealMetrics.PASS_REUSE)
                                    .tag("outcome", "JOINED")
                                    .counter()
                                    .count()
                            < 1
                    && System.nanoTime() < until) {
                Thread.onSpinWait();
            }
            release.countDown();

            RealModePnl all = first.get(5, java.util.concurrent.TimeUnit.SECONDS);
            RealModePnl week = second.get(5, java.util.concurrent.TimeUnit.SECONDS);

            passes(1);
            RealBotPnl fresh = query(0);
            assertThat(all).isEqualTo(fresh.modePnl(TENANT, USER, PnlWindow.all()));
            assertThat(week).isEqualTo(fresh.modePnl(TENANT, USER, WEEK));
        } finally {
            two.shutdownNow();
        }
    }

    /**
     * After the load of 0a3e933 (WRITTEN BEFORE THE CODE): the pass is made off the read, under its own deadline. A read
     * whose deadline passes while the pass is being made is TIMEOUT (counted LATE), never a number; the pass goes on, is
     * kept, and the next read reuses it instead of starting the whole pass again.
     */
    @Test
    void aPassLateForItsReadIsStillKeptForTheNextRead() throws Exception {
        RealBotPnl query = query(32);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        doAnswer(call -> {
                    assertThat(release.await(5, java.util.concurrent.TimeUnit.SECONDS))
                            .isTrue();
                    Consumer<NetworkOrderedEntry> consumer = call.getArgument(4);
                    Set<RealEntryKind> kinds = call.getArgument(2);
                    scenario.entriesInNetworkOrder().stream()
                            .filter(entry -> kinds.contains(entry.kind()))
                            .forEach(consumer);
                    return null;
                })
                .when(ledger)
                .streamInNetworkOrder(eq(TENANT), anyCollection(), anySet(), any(ReadDeadline.class), any());

        assertThatThrownBy(() -> query.modePnl(TENANT, USER, PnlWindow.all()))
                .isInstanceOf(RealPnlUnavailable.class)
                .extracting(failure -> ((RealPnlUnavailable) failure).causeLabel())
                .isEqualTo(RealPnlUnavailable.TIMEOUT);
        assertThat(reused("LATE")).isEqualTo(1);
        release.countDown();
        long until = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (registry.get(PnlRealMetrics.PASS_CACHE_EVENTS).gauge().value() == 0 && System.nanoTime() < until) {
            Thread.onSpinWait();
        }

        RealModePnl next = query.modePnl(TENANT, USER, PnlWindow.all());

        passes(1);
        assertThat(reused("HIT")).isEqualTo(1);
        assertThat(next).isEqualTo(query(0).modePnl(TENANT, USER, PnlWindow.all()));
    }

    /**
     * After the load of c5b3a66 (founder decision; WRITTEN BEFORE THE CODE): a pass past its validity with the same
     * version answers the read (counted REFRESH) while a builder makes it again off the read; the next reads reuse the
     * new one. The attribution of the path PNL times only what the read waits for (here, the check of the version, once
     * per read); the passes of the builders are timed apart, in {@code pnl.real.pass.build}.
     */
    @Test
    void aPassPastItsValidityAnswersWhileItIsMadeAgainOffTheRead() {
        com.memetrade.testsupport.MutableClock moving = new com.memetrade.testsupport.MutableClock(PnlScenario.NOW);
        clock = moving;
        ttl = Duration.ofSeconds(1);
        RealBotPnl query = query(32);
        RealModePnl first = query.modePnl(TENANT, USER, PnlWindow.all());
        moving.advance(Duration.ofSeconds(2));

        RealModePnl expired = query.modePnl(TENANT, USER, PnlWindow.all());

        assertThat(reused("REFRESH")).isEqualTo(1);
        long until = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (registry.get(PnlRealMetrics.PASS_BUILD).timers().stream()
                                .mapToLong(io.micrometer.core.instrument.Timer::count)
                                .sum()
                        < 2
                && System.nanoTime() < until) {
            Thread.onSpinWait();
        }
        passes(2);
        assertThat(query.modePnl(TENANT, USER, PnlWindow.all())).isEqualTo(expired);
        assertThat(reused("HIT")).isEqualTo(1);
        assertThat(expired.lines()).isEqualTo(first.lines());
        assertThat(registry.get("pnl.real.attribution.read")
                        .tag("path", "PNL")
                        .tag("outcome", "OK")
                        .timer()
                        .count())
                .as("one per read, never the passes of the builders")
                .isEqualTo(3);
    }

    private double reused(String outcome) {
        return registry.get(PnlRealMetrics.PASS_REUSE)
                .tag("outcome", outcome)
                .counter()
                .count();
    }

    @Test
    void maxPeopleZeroMakesAPassAtEveryRead() {
        RealBotPnl query = query(0);

        query.modePnl(TENANT, USER, PnlWindow.all());
        query.modePnl(TENANT, USER, PnlWindow.all());

        passes(2);
    }

    @Test
    void theBlockWithoutBotNorWalletIsStillEmpty() {
        scenario = new PnlScenario();
        RealBotPnl query = query(32);
        walletIds.clear();

        RealModePnl pnl = query.modePnl(TENANT, USER, PnlWindow.all());

        assertThat(pnl.empty()).isTrue();
        passes(0);
    }
}
