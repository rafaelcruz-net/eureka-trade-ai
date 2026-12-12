package com.memetrade.pnl.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.pnl.api.AccountRef;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.api.BotEntry;
import com.memetrade.pnl.api.PnlMarket;
import com.memetrade.pnl.domain.Mark.UnrealizedUnknownReason;
import com.memetrade.pnl.domain.PnlCalculator.Amount;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.pnl.domain.SeriesValue.UnknownReason;
import com.memetrade.pnl.infra.JdbcPnlSnapshotStore;
import com.memetrade.pnl.infra.PaperPnlHistoryPass;
import com.memetrade.shared.scheduling.PassOutcome;
import com.memetrade.testsupport.InMemoryLockProvider;
import com.memetrade.testsupport.MutableClock;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

/**
 * 261211-canvas-charts U1, Step 7: WRITTEN BEFORE THE CODE (BR1.2 to BR1.5, BR3.1, BR3.2; NFR5.4, NFR7.2, NFR7.5,
 * NFR7.6; US1.2, US4.1, US4.4). The hourly pass of the snapshots with doubles of the accounts, the total and the table,
 * and a fixed UTC clock:
 *
 * <ul>
 *   <li>the window: at hh:14:59 only KNOWN; at hh:15:00 and hh:17:30 the final attempt writes UNKNOWN(PRICE_UNKNOWN); at
 *       hh:20:00 nothing for the hour hh;
 *   <li>an account that already has the hour is not computed again;
 *   <li>the failure of one account never stops the others; the failure of the query of the accounts fails the pass
 *       without throwing;
 *   <li>the accounts are read in pages of 200 by cursor; each snapshot carries the tenant and the person of its account;
 *   <li>the purge deletes in batches of 10 000 and stops when the pass reaches 4 minutes (the lock lasts 4 min 30 s);
 *   <li>a lock held by another instance skips the pass.
 * </ul>
 */
@Tag("u1-pnl-chart")
class PaperPnlHistoryPassTest {

    private static final Instant HOUR = Instant.parse("2026-11-30T10:00:00Z");

    private final MutableClock clock = new MutableClock(HOUR);
    private final InMemoryLockProvider lockProvider = new InMemoryLockProvider();
    private FakeDirectory directory;
    private FakeTotals totals;
    private FakeStore store;
    private PaperPnlHistoryPass pass;

    @BeforeEach
    void setUp() {
        directory = new FakeDirectory();
        totals = new FakeTotals();
        store = new FakeStore(clock);
        pass = new PaperPnlHistoryPass(
                directory, totals, store, new NoTransactions(), new DefaultLockingTaskExecutor(lockProvider), clock);
    }

    @Test
    void beforeQuarterPastOnlyAKnownTotalIsWritten() {
        AccountRef known = directory.add();
        AccountRef unknown = directory.add();
        totals.known(known, "10.500000");
        totals.unknown(unknown);

        PassOutcome outcome = runAt("10:14:59");

        assertThat(store.valueOf(known, HOUR)).contains(new SeriesValue.Known(new BigDecimal("10.500000")));
        assertThat(store.valueOf(unknown, HOUR))
                .as("it comes back in the next attempt")
                .isEmpty();
        assertThat(outcome.knownWritten()).isEqualTo(1);
        assertThat(outcome.unknownWritten()).isZero();
        assertThat(outcome.failed()).isFalse();
        assertThat(store.recordedAt(known, HOUR)).contains(at("10:14:59"));
    }

    @Test
    void fromQuarterPastTheFinalAttemptWritesTheUnknownHourNeverAZero() {
        AccountRef unknown = directory.add();
        totals.unknown(unknown);

        PassOutcome at1500 = runAt("10:15:00");

        assertThat(store.valueOf(unknown, HOUR)).contains(new SeriesValue.Unknown(UnknownReason.PRICE_UNKNOWN));
        assertThat(at1500.unknownWritten()).isEqualTo(1);

        AccountRef late = directory.add();
        totals.unknown(late);
        PassOutcome at1730 = runAt("10:17:30");

        assertThat(store.valueOf(late, HOUR)).contains(new SeriesValue.Unknown(UnknownReason.PRICE_UNKNOWN));
        assertThat(at1730.unknownWritten())
                .as("only the account still without the hour")
                .isEqualTo(1);
    }

    @Test
    void fromTwentyPastNothingIsWrittenForTheHourButThePurgeStillRuns() {
        AccountRef account = directory.add();
        totals.known(account, "1.000000");
        store.oldRows(3);

        PassOutcome outcome = runAt("10:20:00");

        assertThat(store.valueOf(account, HOUR)).isEmpty();
        assertThat(totals.calls()).isZero();
        assertThat(outcome.knownWritten()).isZero();
        assertThat(outcome.purgedRows()).isEqualTo(3);
    }

    @Test
    void anAccountThatAlreadyHasTheHourIsNotComputedAgain() {
        AccountRef account = directory.add();
        totals.known(account, "1.000000");
        runAt("10:05:00");

        PassOutcome again = runAt("10:10:00");

        assertThat(totals.calls()).as("one computation in two passes").isEqualTo(1);
        assertThat(again.knownWritten()).isZero();
        assertThat(store.valueOf(account, HOUR)).contains(new SeriesValue.Known(new BigDecimal("1.000000")));
    }

    @Test
    void theFailureOfOneAccountNeverStopsTheOthers() {
        AccountRef failing = directory.add();
        AccountRef ok = directory.add();
        totals.failing(failing);
        totals.known(ok, "2.000000");

        PassOutcome outcome = runAt("10:15:00");

        assertThat(store.valueOf(failing, HOUR))
                .as("the hour of the failing account stays without snapshot")
                .isEmpty();
        assertThat(store.valueOf(ok, HOUR)).contains(new SeriesValue.Known(new BigDecimal("2.000000")));
        assertThat(outcome.accountFailures()).isEqualTo(1);
        assertThat(outcome.failed()).isFalse();
    }

    @Test
    void aFailingWriteIsAFailureOfThatAccountOnly() {
        AccountRef failing = directory.add();
        AccountRef ok = directory.add();
        totals.known(failing, "1.000000");
        totals.known(ok, "2.000000");
        store.failWritesOf(failing);

        PassOutcome outcome = runAt("10:05:00");

        assertThat(outcome.accountFailures()).isEqualTo(1);
        assertThat(outcome.knownWritten()).isEqualTo(1);
        assertThat(store.lockTimeouts()).as("each write limits its lock wait").isEqualTo(2);
    }

    @Test
    void theFailureOfTheQueryOfTheAccountsFailsThePassWithoutThrowing() {
        directory.failing = true;
        store.oldRows(2);

        PassOutcome outcome = runAt("10:05:00");

        assertThat(outcome.failed()).isTrue();
        assertThat(outcome.result()).isEqualTo("failed");
        assertThat(outcome.passName()).isEqualTo("pnl");
    }

    @Test
    void theAccountsAreReadInPagesOf200ByCursorAndEachSnapshotIsOfItsOwnAccount() {
        List<AccountRef> accounts = new ArrayList<>();
        for (int i = 0; i < 450; i++) {
            AccountRef account = directory.add();
            totals.known(account, i + ".000000");
            accounts.add(account);
        }

        PassOutcome outcome = runAt("10:05:00");

        assertThat(directory.pages).containsExactly(200, 200, 200);
        assertThat(directory.cursors.get(0)).isEmpty();
        assertThat(directory.cursors.get(1)).isPresent();
        assertThat(outcome.knownWritten()).isEqualTo(450);
        for (AccountRef account : accounts) {
            assertThat(store.valueOf(account, HOUR)).contains(new SeriesValue.Known(totals.amountOf(account)));
            assertThat(store.snapshotOf(account, HOUR).orElseThrow().tenantId()).isEqualTo(account.tenantId());
        }
    }

    @Test
    void thePurgeDeletesInBatchesTheRowsOlderThan31Days() {
        store.oldRows(25_000);

        PassOutcome outcome = runAt("10:05:00");

        assertThat(store.purgeCutoffs)
                .allMatch(cutoff -> cutoff.equals(at("10:05:00").minus(Duration.ofDays(31))));
        assertThat(store.purgeBatches).containsExactly(10_000, 10_000, 10_000);
        assertThat(outcome.purgedRows()).isEqualTo(25_000);
    }

    @Test
    void thePurgeStopsWhenThePassReachesFourMinutes() {
        store.oldRows(100_000);
        store.minutesPerPurgeBatch = 2;

        PassOutcome outcome = runAt("10:05:00");

        assertThat(store.purgeBatches)
                .as("2 min each: after the second batch the pass is at 4 min")
                .hasSize(2);
        assertThat(outcome.purgedRows()).isEqualTo(20_000);
        assertThat(outcome.durationMillis()).isEqualTo(Duration.ofMinutes(4).toMillis());
    }

    @Test
    void aLockHeldByAnotherInstanceSkipsThePass() {
        AccountRef account = directory.add();
        totals.known(account, "1.000000");
        lockProvider.hold(PaperPnlHistoryPass.LOCK_NAME);

        PassOutcome outcome = runAt("10:05:00");

        assertThat(outcome.skippedLocked()).isTrue();
        assertThat(outcome.result()).isEqualTo("skipped_locked");
        assertThat(store.valueOf(account, HOUR)).isEmpty();
        assertThat(PaperPnlHistoryPass.LOCK_AT_MOST_FOR).isEqualTo(Duration.ofSeconds(270));
    }

    private PassOutcome runAt(String time) {
        Instant now = at(time);
        clock.set(now);
        return pass.run(now);
    }

    private static Instant at(String time) {
        return Instant.parse("2026-11-30T" + time + "Z");
    }

    // ----- doubles

    /** The accounts with a PAPER bot, ordered by tenant and person like the real query. */
    static final class FakeDirectory implements BotDirectory {
        final List<AccountRef> accounts = new ArrayList<>();
        final List<Integer> pages = new ArrayList<>();
        final List<Optional<AccountRef>> cursors = new ArrayList<>();
        boolean failing;

        AccountRef add() {
            AccountRef account = new AccountRef(UUID.randomUUID(), UUID.randomUUID());
            accounts.add(account);
            accounts.sort(ORDER);
            return account;
        }

        static final Comparator<AccountRef> ORDER =
                Comparator.comparing(AccountRef::tenantId).thenComparing(AccountRef::userId);

        @Override
        public List<AccountRef> accountsWithPaperBots(int limit, Optional<AccountRef> after) {
            if (failing) {
                throw new DataAccessResourceFailureException("test: the accounts are down");
            }
            pages.add(limit);
            cursors.add(after);
            return accounts.stream()
                    .filter(a -> after.isEmpty() || ORDER.compare(a, after.get()) > 0)
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<BotEntry> botsOf(UUID tenantId, UUID userId, PnlMarket market) {
            throw new UnsupportedOperationException("not used by the pass");
        }

        @Override
        public Optional<BotEntry> botOf(UUID tenantId, UUID userId, UUID botId) {
            throw new UnsupportedOperationException("not used by the pass");
        }
    }

    /** The total of the PAPER block of each account: known, unknown or failing. */
    static final class FakeTotals implements PaperTotalAt {
        private final Map<AccountRef, Amount> amounts = new HashMap<>();
        private final Set<AccountRef> failing = new HashSet<>();
        private final AtomicInteger calls = new AtomicInteger();

        void known(AccountRef account, String amount) {
            amounts.put(account, new Amount.Known(new BigDecimal(amount)));
        }

        void unknown(AccountRef account) {
            amounts.put(account, new Amount.Unknown(UnrealizedUnknownReason.PRICE_UNKNOWN));
        }

        void failing(AccountRef account) {
            failing.add(account);
        }

        BigDecimal amountOf(AccountRef account) {
            return ((Amount.Known) amounts.get(account)).value();
        }

        int calls() {
            return calls.get();
        }

        @Override
        public Amount totalAt(AccountRef account, Instant at) {
            calls.incrementAndGet();
            if (failing.contains(account)) {
                throw new DataAccessResourceFailureException("test: the total failed");
            }
            return amounts.get(account);
        }
    }

    /** The table in memory, with the same rule: one snapshot per account and hour. */
    static final class FakeStore extends JdbcPnlSnapshotStore {
        private final MutableClock clock;
        private final Map<String, PnlSnapshot> rows = new HashMap<>();
        private final Set<AccountRef> failWrites = new HashSet<>();
        private int oldRows;
        private int lockTimeouts;
        int minutesPerPurgeBatch;
        final List<Integer> purgeBatches = new ArrayList<>();
        final List<Instant> purgeCutoffs = new ArrayList<>();

        FakeStore(MutableClock clock) {
            super(null);
            this.clock = clock;
        }

        void oldRows(int count) {
            oldRows = count;
        }

        void failWritesOf(AccountRef account) {
            failWrites.add(account);
        }

        int lockTimeouts() {
            return lockTimeouts;
        }

        Optional<PnlSnapshot> snapshotOf(AccountRef account, Instant hour) {
            return Optional.ofNullable(rows.get(key(account.tenantId(), account.userId(), hour)));
        }

        Optional<SeriesValue> valueOf(AccountRef account, Instant hour) {
            return snapshotOf(account, hour).map(PnlSnapshot::value);
        }

        Optional<Instant> recordedAt(AccountRef account, Instant hour) {
            return snapshotOf(account, hour).map(PnlSnapshot::recordedAt);
        }

        @Override
        public boolean write(PnlSnapshot snapshot) {
            if (failWrites.contains(new AccountRef(snapshot.tenantId(), snapshot.userId()))) {
                throw new DataAccessResourceFailureException("test: the write failed");
            }
            return rows.putIfAbsent(key(snapshot.tenantId(), snapshot.userId(), snapshot.hourStart()), snapshot)
                    == null;
        }

        @Override
        public boolean hasSnapshot(UUID tenantId, UUID userId, Instant hourStart) {
            return rows.containsKey(key(tenantId, userId, hourStart));
        }

        @Override
        public int purgeBefore(Instant cutoff, int batch) {
            purgeBatches.add(batch);
            purgeCutoffs.add(cutoff);
            clock.advance(Duration.ofMinutes(minutesPerPurgeBatch));
            int deleted = Math.min(batch, oldRows);
            oldRows -= deleted;
            return deleted;
        }

        @Override
        public void lockTimeoutOfOneSecond() {
            lockTimeouts++;
        }

        private static String key(UUID tenantId, UUID userId, Instant hour) {
            return tenantId + "|" + userId + "|" + hour;
        }
    }

    /** A transaction manager that only runs the work (the unit test has no database). */
    static final class NoTransactions implements PlatformTransactionManager {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // nothing to commit
        }

        @Override
        public void rollback(TransactionStatus status) {
            // nothing to roll back
        }
    }
}
