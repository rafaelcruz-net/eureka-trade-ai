package com.memetrade.pnl.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.pnl.domain.PnlSeriesAssembler;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.TestWallet;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * 261211-canvas-charts U1, Step 16 (BR6.1; NFR7.11, NFR12.6; US1.5): with the "test" profile, the seed of the snapshots
 * of the P&L PAPER writes, for the smoke account, the 24 closed hours before the start, KNOWN and increasing with the
 * 12th hour UNKNOWN(PRICE_UNKNOWN); another run writes nothing more and replaces nothing. Its absence in the default
 * profile is checked by {@code DefaultProfileHasNoSeedIT}.
 */
@Tag("u1-pnl-chart")
@ActiveProfiles("test")
class PnlSnapshotTestSeederIT extends AbstractPostgresIT {

    private static final TestWallet SMOKE = TestWallet.generate();

    @DynamicPropertySource
    static void smokeWallet(DynamicPropertyRegistry registry) {
        registry.add("memetrade.smoke.beta-wallet-address", SMOKE::address);
    }

    @Autowired
    private PnlSnapshotTestSeeder seeder;

    @Autowired
    private JdbcPnlSnapshotStore store;

    @Test
    void theSeedWritesThe24ClosedHoursOfTheSmokeAccountWithTheGapOnTheTwelfth() {
        seeder.seed();

        List<PnlSnapshot> snapshots = snapshotsOfTheSmokeAccount();
        assertThat(snapshots).hasSizeGreaterThanOrEqualTo(24);
        List<PnlSnapshot> last24 = snapshots.subList(snapshots.size() - 24, snapshots.size());
        assertThat(last24.getLast().hourStart()).isEqualTo(PnlSeriesAssembler.lastClosedHour(clock.instant()));
        assertThat(last24.get(11).value()).isEqualTo(new SeriesValue.Unknown(SeriesValue.UnknownReason.PRICE_UNKNOWN));
        assertThat(last24.get(0).value()).isEqualTo(new SeriesValue.Known(new BigDecimal("1.250000")));
        assertThat(last24.get(23).value()).isEqualTo(new SeriesValue.Known(new BigDecimal("30.000000")));
        BigDecimal previous = null;
        for (PnlSnapshot snapshot : last24) {
            if (snapshot.value() instanceof SeriesValue.Known known) {
                if (previous != null) {
                    assertThat(known.amount()).as("increasing").isGreaterThan(previous);
                }
                previous = known.amount();
            }
        }
    }

    @Test
    void anotherRunWritesNothingMoreAndReplacesNothing() {
        seeder.seed();
        List<PnlSnapshot> before = snapshotsOfTheSmokeAccount();

        int again = seeder.seed();

        assertThat(again).isZero();
        assertThat(snapshotsOfTheSmokeAccount()).isEqualTo(before);
    }

    @Test
    void theSeedFindsNoOtherAccountThanTheSmokeOne() {
        seeder.seed();

        assertThat(jdbc.sql("""
                        select count(distinct user_id) from pnl_snapshot s
                        where s.user_id in (select w.user_id from wallet w where w.address = :a)""").param("a", SMOKE.address()).query(Long.class).single())
                .isEqualTo(1);
        assertThat(PnlSnapshotTestSeeder.class
                        .getAnnotation(org.springframework.context.annotation.Profile.class)
                        .value())
                .containsExactly("test");
    }

    private List<PnlSnapshot> snapshotsOfTheSmokeAccount() {
        record Account(UUID tenantId, UUID userId) {}
        Account account = jdbc.sql("select u.tenant_id, u.user_id from wallet w join app_user u on u.user_id ="
                        + " w.user_id where w.address = :a")
                .param("a", SMOKE.address())
                .query((rs, row) ->
                        new Account(rs.getObject("tenant_id", UUID.class), rs.getObject("user_id", UUID.class)))
                .single();
        Instant now = clock.instant();
        return store.range(account.tenantId(), account.userId(), now.minus(Duration.ofDays(3)), now);
    }
}
