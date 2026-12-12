package com.memetrade.pnl.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.pnl.domain.SeriesValue.UnknownReason;
import com.memetrade.testsupport.AbstractU7IT;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * 261211-canvas-charts U1, Step 3: WRITTEN BEFORE THE TABLE (BR1.4, BR4.1; NFR7.4, NFR13.1; US4.1, US4.4). The table of
 * the hourly snapshots of the P&L PAPER, on the real PostgreSQL with the migrations of the application:
 *
 * <ul>
 *   <li>one snapshot per (tenant, person, hour): the second write does nothing ({@code ON CONFLICT DO NOTHING});
 *   <li>a snapshot never changes: the repeated write keeps the first value;
 *   <li>KNOWN carries an amount and no reason, UNKNOWN a reason and no amount (CHECK);
 *   <li>the table refuses another mode ({@code CHECK (mode = 'PAPER')}) and an hour that is not whole;
 *   <li>the columns are only internal identifiers, the hour, the status, the amount, the reason and the instant (no
 *       personal data).
 * </ul>
 */
@Tag("u1-pnl-chart")
class JdbcPnlSnapshotStoreIT extends AbstractU7IT {

    private static final Instant HOUR = Instant.parse("2026-10-28T09:00:00Z");

    @Autowired
    private JdbcPnlSnapshotStore store;

    @Test
    void aKnownAndAnUnknownSnapshotAreWrittenAndReadBackWithTheExactAmount() {
        Principal person = newPerson();

        boolean first = store.write(known(person, HOUR, "12.345678"));
        boolean second = store.write(unknown(person, HOUR.plus(Duration.ofHours(1))));

        List<PnlSnapshot> read = store.range(person.tenantId(), person.userId(), HOUR, HOUR.plus(Duration.ofHours(1)));
        assertThat(first).isTrue();
        assertThat(second).isTrue();
        assertThat(read).hasSize(2);
        assertThat(read.get(0).value()).isEqualTo(new SeriesValue.Known(new BigDecimal("12.345678")));
        assertThat(((SeriesValue.Known) read.get(0).value()).amount().toPlainString())
                .as("the exact decimal, never a float")
                .isEqualTo("12.345678");
        assertThat(read.get(1).value()).isEqualTo(new SeriesValue.Unknown(UnknownReason.PRICE_UNKNOWN));
        assertThat(read.get(0).recordedAt()).isEqualTo(HOUR.plus(Duration.ofMinutes(5)));
    }

    @Test
    void theSecondWriteOfTheSameHourDoesNothingAndKeepsTheFirstValue() {
        Principal person = newPerson();
        store.write(known(person, HOUR, "1.000000"));

        boolean again = store.write(known(person, HOUR, "999.000000"));
        boolean unknownAgain = store.write(unknown(person, HOUR));

        assertThat(again)
                .as("the conflict counts as already written, without error")
                .isFalse();
        assertThat(unknownAgain).isFalse();
        assertThat(rows(person)).isEqualTo(1);
        assertThat(store.range(person.tenantId(), person.userId(), HOUR, HOUR)
                        .getFirst()
                        .value())
                .isEqualTo(new SeriesValue.Known(new BigDecimal("1.000000")));
    }

    @Test
    void theStatusCheckRequiresTheAmountForKnownAndTheReasonForUnknown() {
        Principal person = newPerson();

        assertThatThrownBy(() -> insert(person, HOUR, "PAPER", "KNOWN", null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(person, HOUR, "PAPER", "KNOWN", "1.0", "PRICE_UNKNOWN"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(person, HOUR, "PAPER", "UNKNOWN", "0", "PRICE_UNKNOWN"))
                .as("an unknown hour is never a zero")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(person, HOUR, "PAPER", "UNKNOWN", null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(person, HOUR, "PAPER", "UNKNOWN", null, "NOT_RECORDED"))
                .as("NOT_RECORDED and BEFORE_HISTORY exist only in the read")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(rows(person)).isZero();
    }

    @Test
    void theTableRefusesAnyModeButPaper() {
        Principal person = newPerson();

        assertThatThrownBy(() -> insert(person, HOUR, "REAL", "KNOWN", "1.0", null))
                .isInstanceOf(DataIntegrityViolationException.class);
        insert(person, HOUR, "PAPER", "KNOWN", "1.0", null);
        assertThat(rows(person)).isEqualTo(1);
    }

    @Test
    void theHourStartIsAWholeHour() {
        Principal person = newPerson();

        assertThatThrownBy(() -> insert(person, HOUR.plus(Duration.ofMinutes(30)), "PAPER", "KNOWN", "1.0", null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insert(person, HOUR.plusSeconds(1), "PAPER", "KNOWN", "1.0", null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> known(person, HOUR.plusMillis(1), "1.0"))
                .as("the domain refuses it before the database")
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theColumnsCarryNoPersonalData() {
        List<String> columns = jdbc.sql("""
                        select column_name from information_schema.columns
                        where table_schema = 'public' and table_name = 'pnl_snapshot' order by column_name""").query(String.class).list();

        assertThat(columns)
                .containsExactlyInAnyOrder(
                        "tenant_id",
                        "user_id",
                        "hour_start",
                        "mode",
                        "status",
                        "amount",
                        "unknown_reason",
                        "recorded_at");
        assertThat(jdbc.sql("""
                        select data_type from information_schema.columns
                        where table_schema = 'public' and table_name = 'pnl_snapshot' and column_name = 'amount'""").query(String.class).single())
                .as("exact decimal")
                .isEqualTo("numeric");
    }

    @Test
    void theFirstSnapshotTheRangeOfTheKeyAndThePurgeInBatchesOfTheOldRowsOnly() {
        Principal person = newPerson();
        Principal other = newPerson();
        Instant now = Instant.parse("2026-11-30T10:00:00Z");
        Instant cutoff = now.minus(Duration.ofDays(31));
        for (int i = 1; i <= 3; i++) {
            store.write(known(person, cutoff.minus(Duration.ofHours(i)), "1.0"));
        }
        store.write(known(person, cutoff, "2.0"));
        store.write(known(other, cutoff.minus(Duration.ofHours(1)), "3.0"));

        assertThat(store.firstSnapshotAt(person.tenantId(), person.userId()))
                .contains(cutoff.minus(Duration.ofHours(3)));
        assertThat(store.firstSnapshotAt(newPerson().tenantId(), UUID.randomUUID()))
                .isEmpty();
        assertThat(store.range(person.tenantId(), person.userId(), cutoff, now))
                .extracting(PnlSnapshot::hourStart)
                .containsExactly(cutoff);
        assertThat(store.hasSnapshot(person.tenantId(), person.userId(), cutoff))
                .isTrue();
        assertThat(store.hasSnapshot(other.tenantId(), other.userId(), cutoff)).isFalse();

        int firstBatch = store.purgeBefore(cutoff, 2);
        int rest = store.purgeBefore(cutoff, 10_000);

        assertThat(firstBatch).as("one batch is at most its size").isLessThanOrEqualTo(2);
        assertThat(firstBatch + rest).isGreaterThanOrEqualTo(4);
        assertThat(rows(person)).as("the row at the cutoff stays").isEqualTo(1);
        assertThat(rows(other)).isZero();
    }

    private static PnlSnapshot known(Principal person, Instant hour, String amount) {
        return new PnlSnapshot(
                person.tenantId(),
                person.userId(),
                hour,
                new SeriesValue.Known(new BigDecimal(amount)),
                hour.plus(Duration.ofMinutes(5)));
    }

    private static PnlSnapshot unknown(Principal person, Instant hour) {
        return new PnlSnapshot(
                person.tenantId(),
                person.userId(),
                hour,
                new SeriesValue.Unknown(UnknownReason.PRICE_UNKNOWN),
                hour.plus(Duration.ofMinutes(15)));
    }

    private void insert(Principal person, Instant hour, String mode, String status, String amount, String reason) {
        jdbc.sql("""
                        insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason,
                          recorded_at)
                        values (:t, :u, :h, :mode, :status, cast(:amount as numeric), :reason, :h)""")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("h", Timestamp.from(hour))
                .param("mode", mode)
                .param("status", status)
                .param("amount", amount)
                .param("reason", reason)
                .update();
    }

    private long rows(Principal person) {
        return jdbc.sql("select count(*) from pnl_snapshot where tenant_id = :t and user_id = :u")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .query(Long.class)
                .single();
    }
}
