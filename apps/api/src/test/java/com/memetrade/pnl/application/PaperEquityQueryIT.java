package com.memetrade.pnl.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.pnl.domain.PaperEquity;
import com.memetrade.pnl.domain.PaperEquityUnknownReason;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.U5AdminRows;
import com.memetrade.testsupport.U5AdminRows.Guest;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261216-web-canvas-fidelity U2, Step 5 (written BEFORE the code, financial core; BR2.5, BR2.6; NFR8.5, NFR8.7,
 * NFR8.14): the PAPER equity of a person on the real PostgreSQL with the application login. The open accounts come from
 * the ledger (OPEN and CLOSING, the account of a deleted bot included; CLOSED out) and the markings from
 * {@code equity_peak} of the pnl module. Known results in exact decimals; never a partial sum nor a zero for an unknown;
 * the accounts of another person never enter. The clock is the injectable one of the tests.
 */
class PaperEquityQueryIT extends AbstractPostgresIT {

    @Autowired
    private PaperEquityQuery query;

    private U5AdminRows rows;
    private Instant now;

    @BeforeEach
    void rows() {
        rows = new U5AdminRows(jdbc);
        now = clock.instant();
    }

    @Test
    void oneOpenAccountIsItsLastEquityAsOfItsMarking() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        account(guest, "OPEN", "1000.123456", now.minusSeconds(60));

        assertThat(query.read(person(guest)))
                .isEqualTo(new PaperEquity.At(new BigDecimal("1000.123456"), Optional.of(now.minusSeconds(60))));
    }

    @Test
    void severalAccountsAreTheExactSumAsOfTheOldestMarking() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        account(guest, "OPEN", "0.100001", now.minusSeconds(30));
        account(guest, "OPEN", "0.200002", now.minusSeconds(120));
        account(guest, "CLOSING", "999.000000", now.minusSeconds(45));

        assertThat(query.read(person(guest)))
                .isEqualTo(new PaperEquity.At(new BigDecimal("999.300003"), Optional.of(now.minusSeconds(120))));
    }

    @Test
    void theOpenAccountOfADeletedBotStillCountsAndAClosedAccountNeverDoes() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        UUID deleted = rows.bot(guest, "PAPER", "DISCOVERY", "STOPPED", now.minus(Duration.ofDays(3)));
        mark(person(guest), account(person(guest), deleted, "OPEN"), "250.000000", now.minusSeconds(30));
        rows.markDeleted(guest, deleted, "PAPER", now.minus(Duration.ofHours(1)));
        account(guest, "CLOSED", null, now.minus(Duration.ofDays(1)));
        account(guest, "OPEN", "50.500000", now.minusSeconds(30));

        assertThat(query.read(person(guest)))
                .as("the closed account, unpriced and stale, neither counts nor makes the equity unknown")
                .isEqualTo(new PaperEquity.At(new BigDecimal("300.500000"), Optional.of(now.minusSeconds(30))));
    }

    @Test
    void anEmptyLastEquityMakesTheEquityUnknownNeverZero() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        account(guest, "OPEN", "100.000000", now.minusSeconds(30));
        account(guest, "OPEN", null, now.minusSeconds(30));

        assertThat(query.read(person(guest)))
                .isEqualTo(new PaperEquity.Unknown(PaperEquityUnknownReason.PRICE_UNKNOWN));
    }

    @Test
    void anOpenAccountWithoutAMarkingMakesTheEquityUnknown() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        account(guest, "OPEN", "100.000000", now.minusSeconds(30));
        unmarkedAccount(guest, "OPEN");

        assertThat(query.read(person(guest))).isEqualTo(new PaperEquity.Unknown(PaperEquityUnknownReason.NOT_MARKED));
    }

    @Test
    void aMarkingOfFourMinutesFiftyNineCountsAndOneOfFiveMinutesOneIsStale() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        Instant marked = now.minus(Duration.ofMinutes(4).plusSeconds(59));
        account(guest, "OPEN", "10.000000", marked);

        assertThat(query.read(person(guest)))
                .isEqualTo(new PaperEquity.At(new BigDecimal("10.000000"), Optional.of(marked)));

        clock.advance(Duration.ofSeconds(2));

        assertThat(query.read(person(guest))).isEqualTo(new PaperEquity.Unknown(PaperEquityUnknownReason.STALE));
    }

    @Test
    void aPersonWithoutAnOpenAccountHasZeroDollars() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        account(guest, "CLOSED", "70.000000", now.minus(Duration.ofDays(2)));

        PaperEquity equity = query.read(person(guest));

        assertThat(equity).isInstanceOf(PaperEquity.At.class);
        assertThat(((PaperEquity.At) equity).amount().toPlainString()).isEqualTo("0.000000");
        assertThat(((PaperEquity.At) equity).asOf()).isEmpty();
    }

    @Test
    void theAccountsOfAnotherPersonNeverEnter() {
        Guest guest = rows.guest(now.minus(Duration.ofDays(3)));
        Guest other = rows.guest(now.minus(Duration.ofDays(3)));
        Principal neighbour = neighbourOf(guest);
        account(guest, "OPEN", "1.000000", now.minusSeconds(30));
        account(other, "OPEN", "777.000000", now.minusSeconds(30));
        account(other, "OPEN", null, now.minus(Duration.ofDays(1)));
        account(neighbour, "OPEN", "555.000000", now.minusSeconds(30));
        unmarkedAccount(neighbour, "OPEN");

        assertThat(query.read(person(guest)))
                .isEqualTo(new PaperEquity.At(new BigDecimal("1.000000"), Optional.of(now.minusSeconds(30))));
    }

    private static Principal person(Guest guest) {
        return new Principal(guest.tenantId(), guest.userId(), Role.BETA_USER);
    }

    /** Another person in the same tenant as {@code guest}. */
    private Principal neighbourOf(Guest guest) {
        UUID userId = UUID.randomUUID();
        jdbc.sql("""
                        insert into app_user (user_id, tenant_id, role, status, created_at)
                        values (:id, :tenant, 'BETA_USER', 'ACTIVE', :at)""")
                .param("id", userId)
                .param("tenant", guest.tenantId())
                .param("at", Timestamp.from(now.minus(Duration.ofDays(3))))
                .update();
        com.memetrade.testsupport.TestRegistrations.insert(jdbc, guest.tenantId(), userId);
        return new Principal(guest.tenantId(), userId, Role.BETA_USER);
    }

    private UUID account(Guest guest, String status, String lastEquity, Instant markedAt) {
        return account(person(guest), status, lastEquity, markedAt);
    }

    /** A PAPER account in {@code status} with its marking: {@code lastEquity} null is a marking without a price. */
    private UUID account(Principal owner, String status, String lastEquity, Instant markedAt) {
        return mark(owner, unmarkedAccount(owner, status), lastEquity, markedAt);
    }

    private UUID mark(Principal owner, UUID botId, String lastEquity, Instant markedAt) {
        jdbc.sql("""
                        insert into equity_peak (bot_id, tenant_id, owner_user_id, mode, peak_equity, peak_at,
                          last_equity, last_equity_at)
                        values (:bot, :tenant, :user, 'PAPER', 1000, :at, :equity, :at)""")
                .param("bot", botId)
                .param("tenant", owner.tenantId())
                .param("user", owner.userId())
                .param("equity", lastEquity == null ? null : new BigDecimal(lastEquity))
                .param("at", Timestamp.from(markedAt))
                .update();
        return botId;
    }

    private UUID unmarkedAccount(Guest guest, String status) {
        return unmarkedAccount(person(guest), status);
    }

    private UUID unmarkedAccount(Principal owner, String status) {
        return account(owner, UUID.randomUUID(), status);
    }

    private UUID account(Principal owner, UUID botId, String status) {
        jdbc.sql("""
                        insert into paper_account (bot_id, tenant_id, owner_user_id, mode, status, created_at)
                        values (:bot, :tenant, :user, 'PAPER', :status, :at)""")
                .param("bot", botId)
                .param("tenant", owner.tenantId())
                .param("user", owner.userId())
                .param("status", status)
                .param("at", Timestamp.from(now.minus(Duration.ofDays(2))))
                .update();
        return botId;
    }
}
