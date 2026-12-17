package com.memetrade.pnl.application;

import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.pnl.domain.PaperEquity;
import com.memetrade.pnl.domain.PaperEquityCalculator;
import com.memetrade.pnl.domain.PaperEquityMarks;
import com.memetrade.pnl.domain.PaperEquityUnknownReason;
import com.memetrade.pnl.infra.JdbcEquityPeakStore;
import com.memetrade.shared.jdbc.GuardedRead;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261216-web-canvas-fidelity U2 (US2.1; BR2.5, BR2.6; NFR8.5, NFR8.7, NFR8.12, NFR8.14; performance-design.md
 * "Patrimônio PAPER"): the PAPER equity of the person of the token. Two statements, whatever the number of accounts and
 * never a recalculation per bot: the open accounts through the public read model of the ledger (the pnl module never
 * reads {@code paper_account}) and their markings in {@code equity_peak}, its own table, by the primary key. Both run
 * under a statement timeout of 300 ms in one guarded read; a failure or the timeout is {@code UNKNOWN READ_FAILED},
 * logged at WARN (the correlationId rides in the MDC of the request) and counted in
 * {@code pnl_paper_equity_unknown{reason}} like every other unknown. PAPER only: nothing of another mode is read.
 */
@Service
public class PaperEquityQuery {

    private static final Logger log = LoggerFactory.getLogger(PaperEquityQuery.class);

    /** The counter of the unknown equities, by reason (the naming of the counters of today). */
    public static final String UNKNOWN_COUNTER = "pnl_paper_equity_unknown";

    /** The statement timeout of the two statements (performance-design.md, Q1 of the NFR Design). */
    static final long TIMEOUT_MILLIS = 300;

    private final LedgerReadModel ledger;
    private final JdbcEquityPeakStore marks;
    private final GuardedRead guarded;
    private final MeterRegistry meters;
    private final Clock clock;

    public PaperEquityQuery(
            LedgerReadModel ledger,
            JdbcEquityPeakStore marks,
            JdbcClient jdbc,
            PlatformTransactionManager transactions,
            MeterRegistry meters,
            Clock clock) {
        this.ledger = ledger;
        this.marks = marks;
        this.guarded = new GuardedRead(jdbc, transactions, TIMEOUT_MILLIS);
        this.meters = meters;
        this.clock = clock;
    }

    public PaperEquity read(Principal person) {
        PaperEquity equity;
        try {
            PaperEquityMarks read = guarded.run(() -> {
                Set<UUID> accounts = ledger.activePaperAccounts(person.tenantId(), person.userId());
                return marks.marks(person.tenantId(), person.userId(), accounts);
            });
            equity = PaperEquityCalculator.equity(read, clock.instant());
        } catch (GuardedRead.Failed failure) {
            log.warn("event=pnl_paper_equity_read_failed code={}", failure.code());
            equity = new PaperEquity.Unknown(PaperEquityUnknownReason.READ_FAILED);
        }
        if (equity instanceof PaperEquity.Unknown unknown) {
            meters.counter(UNKNOWN_COUNTER, "reason", unknown.reason().name()).increment();
        }
        return equity;
    }
}
