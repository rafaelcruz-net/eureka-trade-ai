package com.memetrade.pnl.application;

import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperCountRead;
import com.memetrade.pnl.api.PnlWindow;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 261216-web-canvas-fidelity U3 (F2; BR3.6, BR3.5; NFR8.19, NFR8.21, NFR8.25, NFR8.26): the number of PAPER executions
 * of the person of the token in the window of the PAPER block, read ONLY through the public read model of the ledger
 * (the pnl module never reads {@code fill}). A failure or the timeout of that read is {@code UNKNOWN}, logged at WARN
 * (the correlationId rides in the MDC of the request) and counted in {@code pnl_paper_orders_unknown}; the rest of the
 * PAPER block is still answered.
 */
@Service
public class PaperOrdersQuery {

    private static final Logger log = LoggerFactory.getLogger(PaperOrdersQuery.class);

    /** The counter of the counts that could not be read. */
    public static final String UNKNOWN_COUNTER = "pnl_paper_orders_unknown";

    private final LedgerReadModel ledger;
    private final MeterRegistry meters;

    public PaperOrdersQuery(LedgerReadModel ledger, MeterRegistry meters) {
        this.ledger = ledger;
        this.meters = meters;
    }

    /** ALL counts every PAPER execution of the person; a RANGE only those in {@code [from, to)}. */
    public PaperOrders count(Principal person, PnlWindow window) {
        Optional<java.time.Instant> from =
                window instanceof PnlWindow.Range range ? Optional.of(range.from()) : Optional.empty();
        Optional<java.time.Instant> to =
                window instanceof PnlWindow.Range range ? Optional.of(range.to()) : Optional.empty();
        return switch (ledger.paperExecutionCount(person.tenantId(), person.userId(), from, to)) {
            case PaperCountRead.Available available -> new PaperOrders.Known(available.count());
            case PaperCountRead.Unavailable unavailable -> {
                log.warn("event=pnl_paper_orders_read_failed code={}", unavailable.code());
                meters.counter(UNKNOWN_COUNTER).increment();
                yield new PaperOrders.Unknown(unavailable.code());
            }
        };
    }
}
