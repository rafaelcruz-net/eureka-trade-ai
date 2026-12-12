package com.memetrade.pnl.infra;

import com.memetrade.pnl.domain.PnlSeriesAssembler;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.shared.config.ProcessRole;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * EXISTS ONLY WITH THE "test" PROFILE. 261211-canvas-charts U1 (BR6.1; NFR7.11, NFR12.6; Q2 of the Functional Design):
 * on start-up, after the smoke account seed of the identity, it writes the snapshots of the P&L PAPER of the 24 closed
 * hours before the start for the smoke account, KNOWN and increasing with the 12th hour UNKNOWN(PRICE_UNKNOWN), so the
 * slice spec of the chart ({@code e2e/zz-pnl-chart}) sees the line, the gap and its legend without waiting an hour. It
 * writes through the same path as the hourly pass ({@code ON CONFLICT DO NOTHING}), so another start writes only the
 * hours still missing and never replaces one. Like the other test seeds of other modules, it finds the smoke account by
 * its public wallet; it never receives a key and never runs outside the test profile.
 */
@Component
@Profile("test")
@ProcessRole(ProcessRole.Kind.API)
public class PnlSnapshotTestSeeder {

    private static final Logger log = LoggerFactory.getLogger(PnlSnapshotTestSeeder.class);

    static final int HOURS = 24;
    /** The 12th of the 24 hours (index 11, the oldest first) is the gap. */
    static final int UNKNOWN_HOUR = 11;

    private static final BigDecimal STEP = new BigDecimal("1.250000");

    private final JdbcClient jdbc;
    private final JdbcPnlSnapshotStore store;
    private final TransactionTemplate transactions;
    private final Clock clock;
    private final String walletAddress;

    public PnlSnapshotTestSeeder(
            JdbcClient jdbc,
            JdbcPnlSnapshotStore store,
            TransactionTemplate transactions,
            Clock clock,
            @Value("${memetrade.smoke.beta-wallet-address:}") String walletAddress) {
        this.jdbc = jdbc;
        this.store = store;
        this.transactions = transactions;
        this.clock = clock;
        this.walletAddress = walletAddress;
    }

    /** After the smoke account seed (which runs first in the same event and on the same thread). */
    @EventListener(ApplicationReadyEvent.class)
    @Order(Ordered.HIGHEST_PRECEDENCE + 10)
    public void onReady() {
        int written = seed();
        log.warn("TEST PROFILE ACTIVE: {} snapshots of the P&L PAPER seeded for the smoke account", written);
    }

    /** Writes the missing snapshots of the 24 closed hours; returns how many were written now. */
    public int seed() {
        if (walletAddress.isBlank()) {
            return 0;
        }
        Optional<Account> account = smokeAccount();
        if (account.isEmpty()) {
            log.warn("TEST PROFILE ACTIVE: no smoke account found; no snapshot of the P&L PAPER seeded");
            return 0;
        }
        Instant now = clock.instant();
        Instant last = PnlSeriesAssembler.lastClosedHour(now);
        Instant first = last.minus(Duration.ofHours(HOURS - 1L));
        Integer written = transactions.execute(status -> {
            int count = 0;
            for (int i = 0; i < HOURS; i++) {
                Instant hour = first.plus(Duration.ofHours(i));
                SeriesValue value = i == UNKNOWN_HOUR
                        ? new SeriesValue.Unknown(SeriesValue.UnknownReason.PRICE_UNKNOWN)
                        : new SeriesValue.Known(STEP.multiply(BigDecimal.valueOf(i + 1L)));
                if (store.write(new PnlSnapshot(
                        account.get().tenantId(), account.get().userId(), hour, value, hour.plusSeconds(300)))) {
                    count++;
                }
            }
            return count;
        });
        return written == null ? 0 : written;
    }

    private record Account(UUID tenantId, UUID userId) {}

    private Optional<Account> smokeAccount() {
        return jdbc.sql("select u.tenant_id, u.user_id from wallet w join app_user u on u.user_id = w.user_id"
                        + " where w.address = :address")
                .param("address", walletAddress)
                .query((rs, row) ->
                        new Account(rs.getObject("tenant_id", UUID.class), rs.getObject("user_id", UUID.class)))
                .optional();
    }
}
