package com.memetrade.pnl.application;

import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.domain.PeriodTotals;
import com.memetrade.pnl.domain.PeriodTotals.Window;
import com.memetrade.pnl.domain.PnlPeriodComparison;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.pnl.infra.JdbcPnlSnapshotStore;
import com.memetrade.shared.jdbc.GuardedRead;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261216-web-canvas-fidelity U3 (F1; C2; BR3.1, BR3.2, BR3.5; NFR8.18, NFR8.21, NFR8.25; performance-design.md
 * "Comparação com o período anterior"): the comparison of the P&L PAPER of the person of the token with the previous
 * period, from the hourly snapshots of its own table. Two statements whatever the size of the windows (the first
 * snapshot of the account and the snapshots of the four ends, by the primary key), both under a statement timeout of
 * 300 ms in one guarded read; a failure or the timeout leaves both totals {@code UNKNOWN UNAVAILABLE}, logged at WARN
 * (the correlationId rides in the MDC of the request) and counted in {@code pnl_period_comparison_unknown{reason}}.
 * PAPER only: nothing of another mode is read.
 */
@Service
public class PaperPeriodComparison {

    private static final Logger log = LoggerFactory.getLogger(PaperPeriodComparison.class);

    /** The counter of the comparisons whose read failed, by reason ({@code TIMEOUT} or {@code READ_FAILED}). */
    public static final String UNKNOWN_COUNTER = "pnl_period_comparison_unknown";

    /** The statement timeout of the two statements (performance-design.md, Q1 of the NFR Design of the U2). */
    static final long TIMEOUT_MILLIS = 300;

    private final JdbcPnlSnapshotStore snapshots;
    private final GuardedRead guarded;
    private final MeterRegistry meters;
    private final Clock clock;

    public PaperPeriodComparison(
            JdbcPnlSnapshotStore snapshots,
            JdbcClient jdbc,
            PlatformTransactionManager transactions,
            MeterRegistry meters,
            Clock clock) {
        this.snapshots = snapshots;
        this.guarded = new GuardedRead(jdbc, transactions, TIMEOUT_MILLIS);
        this.meters = meters;
        this.clock = clock;
    }

    /** The totals of {@code current} and {@code previous} of the person, by the snapshots up to the last whole hour. */
    public PnlPeriodComparison compare(Principal person, Window current, Window previous) {
        Instant now = clock.instant();
        try {
            Read read = guarded.run(() -> new Read(
                    snapshots.firstSnapshotAt(person.tenantId(), person.userId()),
                    snapshots.pointsAt(person.tenantId(), person.userId(), PeriodTotals.hours(current, previous))));
            Map<Instant, SeriesValue> values = new HashMap<>();
            read.points().forEach((hour, snapshot) -> values.put(hour, snapshot.value()));
            return PeriodTotals.compare(current, previous, values, read.first(), now);
        } catch (GuardedRead.Failed failure) {
            String reason = GuardedRead.TIMEOUT.equals(failure.code()) ? GuardedRead.TIMEOUT : "READ_FAILED";
            log.warn("event=pnl_period_comparison_read_failed code={}", failure.code());
            meters.counter(UNKNOWN_COUNTER, "reason", reason).increment();
            return PeriodTotals.unavailable();
        }
    }

    private record Read(Optional<Instant> first, Map<Instant, PnlSnapshot> points) {}
}
