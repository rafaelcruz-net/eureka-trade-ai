package com.memetrade.pnl.application;

import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.pnl.api.AccountRef;
import com.memetrade.pnl.domain.PnlCalculator.Amount;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261211-canvas-charts U1 (BR1.1, BR1.6, BR1.7; ADR-001; NFR3.2, NFR7.3): the total of the PAPER block of an account at
 * an instant, by the SAME calculation as the PAPER block of the P&L by mode (reused, never copied): the report of the
 * whole PAPER ledger of the account, from the beginning to {@code at}, without a bot filter, and its total
 * {@code realized + unrealized - fees} ({@link PaperModeBlockReader#total}). Read in its own read-only REPEATABLE READ
 * transaction, never nested in a write. The tenant and the person are those of the account passed in: the background
 * principal is built from them only for the reads of the ledger, each of which filters by that tenant and person.
 * Nothing REAL is read.
 */
@Component
public class PaperTotalAtService implements PaperTotalAt {

    private final PnlQueryService pnl;
    private final TransactionTemplate readOnly;

    public PaperTotalAtService(PnlQueryService pnl, PlatformTransactionManager transactions) {
        this.pnl = pnl;
        this.readOnly = new TransactionTemplate(transactions);
        this.readOnly.setReadOnly(true);
        this.readOnly.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.readOnly.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public Amount totalAt(AccountRef account, Instant at) {
        Principal owner = new Principal(account.tenantId(), account.userId(), Role.BETA_USER);
        return readOnly.execute(status ->
                PaperModeBlockReader.total(pnl.reportSince(owner, PaperModeBlockReader.BEGINNING, at, Optional.empty())
                        .report()));
    }
}
