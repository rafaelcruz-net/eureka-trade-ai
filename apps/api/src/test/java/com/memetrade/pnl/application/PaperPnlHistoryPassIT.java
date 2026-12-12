package com.memetrade.pnl.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.pnl.api.PnlWindow;
import com.memetrade.pnl.domain.PnlCalculator.Amount;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.pnl.domain.SeriesValue.UnknownReason;
import com.memetrade.pnl.infra.JdbcPnlSnapshotStore;
import com.memetrade.pnl.infra.PaperPnlHistoryPass;
import com.memetrade.shared.scheduling.PassOutcome;
import com.memetrade.testsupport.AbstractU7IT;
import com.memetrade.testsupport.ControllableMarketData;
import com.memetrade.testsupport.PaperDriver;
import com.memetrade.testsupport.TestAccounts;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261211-canvas-charts U1, Step 7: WRITTEN BEFORE THE CODE (BR1.1, BR1.4 to BR1.7, BR3.1, BR4.2; NFR3.2, NFR5.1,
 * NFR7.3, NFR7.4; US1.2, US4.1, US4.4). The hourly pass on the real PostgreSQL with the migrations of the application,
 * the real PAPER ledger written by the PAPER execution and the controllable market data:
 *
 * <ul>
 *   <li>three bots (active with price, deleted without position, active without price): UNKNOWN in the final attempt;
 *       with the price back before hh:15 the snapshot equals the total of the PAPER block at the same instant;
 *   <li>a stopped bot with an open position without price makes the hour UNKNOWN;
 *   <li>with every bot deleted the series goes on with the final total;
 *   <li>an account without a PAPER bot (only REAL) and an anonymized account get no snapshot;
 *   <li>two passes in the same hour write one snapshot;
 *   <li>each account gets its own total, never the one of another tenant;
 *   <li>the purge deletes 31 days and 1 hour, keeps 30 days and 23 hours.
 * </ul>
 */
@Tag("u1-pnl-chart")
class PaperPnlHistoryPassIT extends AbstractU7IT {

    private static final Instant DAY = Instant.parse("2026-10-28T00:00:00Z");
    private static final Instant HOUR = DAY.plus(Duration.ofHours(10));

    @Autowired
    private PaperExecution execution;

    @Autowired
    private PaperPnlHistoryPass pass;

    @Autowired
    private JdbcPnlSnapshotStore store;

    @Autowired
    private PaperModeBlockReader blocks;

    private PaperDriver driver;

    @BeforeEach
    void setUp() {
        driver = new PaperDriver(execution, transactions);
        clock.set(HOUR.minus(Duration.ofMinutes(50)));
        releaseThePassLock();
    }

    @Test
    void threeBotsWithOneWithoutPriceAreUnknownAndWithThePriceBackTheSnapshotIsTheTotalOfThePaperBlock() {
        Principal person = newPerson();
        TokenId priced = newToken();
        TokenId closed = newToken();
        TokenId unpriced = newToken();
        priceAll(priced, closed, unpriced);
        UUID active = bot(person, "ACTIVE");
        UUID deleted = bot(person, "ACTIVE");
        UUID withoutPrice = bot(person, "ACTIVE");
        driver.buy(person, active, priced, "100");
        driver.buy(person, deleted, closed, "50");
        driver.sell(person, deleted, closed, "50");
        stopAndDelete(deleted);
        driver.buy(person, withoutPrice, unpriced, "10");

        at("10:14:59");
        priceAll(priced);
        market.price(closed, ControllableMarketData.unknown());
        market.price(unpriced, ControllableMarketData.unknown());
        runPass();
        assertThat(snapshot(person, HOUR))
                .as("unknown before the final attempt: nothing yet")
                .isEmpty();

        at("10:15:00");
        priceAll(priced);
        runPass();
        assertThat(snapshot(person, HOUR).map(PnlSnapshot::value))
                .contains(new SeriesValue.Unknown(UnknownReason.PRICE_UNKNOWN));

        Instant next = HOUR.plus(Duration.ofHours(1));
        at("11:10:00");
        priceAll(priced, unpriced);
        PassOutcome outcome = runPass();

        Amount total = blocks.block(person, PnlWindow.all()).total();
        assertThat(total).as("the deleted bot without position needs no price").isInstanceOf(Amount.Known.class);
        assertThat(snapshot(person, next).map(PnlSnapshot::value))
                .contains(new SeriesValue.Known(((Amount.Known) total).value()));
        assertThat(snapshot(person, next).orElseThrow().recordedAt()).isEqualTo(clock.instant());
        assertThat(outcome.knownWritten()).isPositive();
    }

    @Test
    void aStoppedBotWithAnOpenPositionWithoutPriceMakesTheHourUnknown() {
        Principal person = newPerson();
        TokenId token = newToken();
        priceAll(token);
        UUID stopped = bot(person, "ACTIVE");
        driver.buy(person, stopped, token, "100");
        stop(stopped);

        at("10:15:00");
        market.price(token, ControllableMarketData.unknown());
        runPass();

        assertThat(snapshot(person, HOUR).map(PnlSnapshot::value))
                .contains(new SeriesValue.Unknown(UnknownReason.PRICE_UNKNOWN));
    }

    @Test
    void withEveryBotDeletedTheSeriesGoesOnWithTheFinalTotal() {
        Principal person = newPerson();
        TokenId token = newToken();
        priceAll(token);
        UUID first = bot(person, "ACTIVE");
        driver.buy(person, first, token, "100");
        market.set(token, "1.500000", "100000.000000", 6);
        driver.sell(person, first, token, "100");
        stopAndDelete(first);

        at("10:05:00");
        market.price(token, ControllableMarketData.unknown());
        runPass();

        Amount total = blocks.block(person, PnlWindow.all()).total();
        assertThat(snapshot(person, HOUR).map(PnlSnapshot::value))
                .contains(new SeriesValue.Known(((Amount.Known) total).value()));
        assertThat(((Amount.Known) total).value()).isPositive();
    }

    @Test
    void anAccountWithoutAPaperBotAndAnAnonymizedAccountGetNoSnapshot() {
        Principal onlyReal = newPerson();
        realBot(onlyReal);
        Principal anonymized = newPerson();
        TokenId token = newToken();
        priceAll(token);
        UUID bot = bot(anonymized, "ACTIVE");
        driver.buy(anonymized, bot, token, "10");
        TestAccounts.setUserStatus(jdbc, anonymized.userId(), "ANONYMIZED");

        at("10:05:00");
        priceAll(token);
        runPass();

        assertThat(snapshot(onlyReal, HOUR)).as("nothing of the REAL is read").isEmpty();
        assertThat(snapshot(anonymized, HOUR)).isEmpty();
    }

    @Test
    void twoPassesInTheSameHourWriteOneSnapshot() {
        Principal person = newPerson();
        TokenId token = newToken();
        priceAll(token);
        driver.buy(person, bot(person, "ACTIVE"), token, "10");

        at("10:05:00");
        priceAll(token);
        runPass();
        SeriesValue first = snapshot(person, HOUR).orElseThrow().value();
        releaseThePassLock();
        at("10:10:00");
        market.set(token, "9.000000", "100000.000000", 6);
        runPass();

        assertThat(snapshots(person)).isEqualTo(1);
        assertThat(snapshot(person, HOUR).orElseThrow().value())
                .as("never replaced")
                .isEqualTo(first);
    }

    @Test
    void eachAccountGetsItsOwnTotalNeverTheOneOfAnotherTenant() {
        Principal one = newPerson();
        Principal two = newPerson();
        TokenId token = newToken();
        priceAll(token);
        driver.buy(one, bot(one, "ACTIVE"), token, "100");
        driver.buy(two, bot(two, "ACTIVE"), token, "10");

        at("10:05:00");
        market.set(token, "1.200000", "100000.000000", 6);
        runPass();

        Amount totalOne = blocks.block(one, PnlWindow.all()).total();
        Amount totalTwo = blocks.block(two, PnlWindow.all()).total();
        assertThat(totalOne).isNotEqualTo(totalTwo);
        assertThat(snapshot(one, HOUR).map(PnlSnapshot::value))
                .contains(new SeriesValue.Known(((Amount.Known) totalOne).value()));
        assertThat(snapshot(two, HOUR).map(PnlSnapshot::value))
                .contains(new SeriesValue.Known(((Amount.Known) totalTwo).value()));
        assertThat(snapshot(one, HOUR).orElseThrow().tenantId()).isEqualTo(one.tenantId());
    }

    @Test
    void thePurgeDeletes31DaysAndOneHourAndKeeps30DaysAnd23Hours() {
        Principal person = newPerson();
        Instant now = HOUR.plus(Duration.ofMinutes(25));
        Instant old = now.truncatedTo(java.time.temporal.ChronoUnit.HOURS)
                .minus(Duration.ofDays(31).plusHours(1));
        Instant kept = now.truncatedTo(java.time.temporal.ChronoUnit.HOURS)
                .minus(Duration.ofDays(30).plusHours(23));
        store.write(
                new PnlSnapshot(person.tenantId(), person.userId(), old, new SeriesValue.Known(BigDecimal.ONE), old));
        store.write(
                new PnlSnapshot(person.tenantId(), person.userId(), kept, new SeriesValue.Known(BigDecimal.TEN), kept));

        at("10:25:00");
        PassOutcome outcome = runPass();

        assertThat(snapshot(person, old)).isEmpty();
        assertThat(snapshot(person, kept)).isPresent();
        assertThat(outcome.purgedRows()).isPositive();
        assertThat(outcome.failed()).isFalse();
    }

    // ----- helpers

    private void at(String time) {
        clock.set(Instant.parse("2026-10-28T" + time + "Z"));
    }

    private void priceAll(TokenId... tokens) {
        for (TokenId token : tokens) {
            market.set(token, "1.000000", "100000.000000", 6);
        }
    }

    /**
     * One pass at the instant of the clock. The lock lasts at least 30 s of the database clock, so each pass of a test
     * frees it first (the duplicates are then refused by the table, not by the lock).
     */
    private PassOutcome runPass() {
        releaseThePassLock();
        return pass.run(clock.instant());
    }

    private void releaseThePassLock() {
        // The lock provider remembers that the row exists (it then only updates it): free it, never delete it.
        jdbc.sql("update shedlock set lock_until = now() - interval '1 second' where name = :n")
                .param("n", PaperPnlHistoryPass.LOCK_NAME)
                .update();
    }

    private Optional<PnlSnapshot> snapshot(Principal person, Instant hour) {
        return store.range(person.tenantId(), person.userId(), hour, hour).stream()
                .findFirst();
    }

    private long snapshots(Principal person) {
        return jdbc.sql("select count(*) from pnl_snapshot where tenant_id = :t and user_id = :u")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }

    /** A funded PAPER account and its bot row of the bots module, in {@code state}. */
    private UUID bot(Principal person, String state) {
        UUID botId = driver.fundedBot(person, "1000.000000");
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'Bot sintetico', 'MOMENTUM_VOLUME', 'v1', :state, clock_timestamp(),
                          clock_timestamp(), 'PAPER')""")
                .param("b", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("state", state)
                .update();
        return botId;
    }

    private void realBot(Principal person) {
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'Bot real', 'MOMENTUM_VOLUME', 'v1', 'ACTIVE', clock_timestamp(),
                          clock_timestamp(), 'REAL')""")
                .param("b", UUID.randomUUID())
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
    }

    private void stop(UUID botId) {
        jdbc.sql("update bot set state = 'STOPPED', stopped_at = now() where bot_id = :b")
                .param("b", botId)
                .update();
    }

    private void stopAndDelete(UUID botId) {
        stop(botId);
        Instant deletedAt = clock.instant();
        jdbc.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                                                  market, actor_user_id)
                        select bot_id, tenant_id, :at, :deadline, 'STOPPED', 'PAPER', owner_user_id
                        from bot where bot_id = :b""")
                .param("b", botId)
                .param("at", Timestamp.from(deletedAt))
                .param("deadline", Timestamp.from(deletedAt.plusSeconds(15)))
                .update();
    }
}
