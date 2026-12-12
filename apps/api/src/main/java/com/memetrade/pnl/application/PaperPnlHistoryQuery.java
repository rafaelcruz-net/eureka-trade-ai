package com.memetrade.pnl.application;

import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.api.PnlMarket;
import com.memetrade.pnl.domain.PnlSeries;
import com.memetrade.pnl.domain.PnlSeries.Period;
import com.memetrade.pnl.domain.PnlSeriesAssembler;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.infra.JdbcPnlSnapshotStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 261211-canvas-charts U1 (F2; BR2.1 to BR2.8; NFR1.4, NFR4.2): the series of the P&L PAPER of the person of the token.
 * One read-only REPEATABLE READ transaction with three reads, all by tenant and person: the range of the snapshots on
 * the primary key (at most 744 rows), the first snapshot of the account and whether it has or had a PAPER bot (its own
 * directory, inside the tenant). Never a scan of the ledger; never a value of another account; PAPER only.
 */
@Service
public class PaperPnlHistoryQuery {

    private final JdbcPnlSnapshotStore store;
    private final BotDirectory directory;
    private final Clock clock;

    public PaperPnlHistoryQuery(JdbcPnlSnapshotStore store, BotDirectory directory, Clock clock) {
        this.store = store;
        this.directory = directory;
        this.clock = clock;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PnlSeries read(Principal person, Period period) {
        Instant now = clock.instant();
        PnlSeriesAssembler.Range range = PnlSeriesAssembler.range(period, now);
        List<PnlSnapshot> snapshots = store.range(person.tenantId(), person.userId(), range.from(), range.to());
        Optional<Instant> first = store.firstSnapshotAt(person.tenantId(), person.userId());
        boolean hasPaperBot = !directory
                .botsOf(person.tenantId(), person.userId(), PnlMarket.PAPER)
                .isEmpty();
        return PnlSeriesAssembler.assemble(period, now, snapshots, first, hasPaperBot);
    }
}
