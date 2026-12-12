package com.memetrade.architecture.othertenant;

import com.memetrade.pnl.api.AccountRef;
import com.memetrade.pnl.api.BotDirectory;
import com.memetrade.pnl.application.PaperTotalAt;
import com.memetrade.pnl.domain.PnlCalculator.Amount;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 261211-canvas-charts U1 (test sources only): a class other than the hourly pass that asks for the accounts with a
 * PAPER bot outside the tenant and reads the total of an account for a background task. {@code PnlViewsArchitectureTest}
 * must fail on it for both.
 */
public final class AskingForTheAccountsSample {

    private final BotDirectory directory;
    private final PaperTotalAt totals;

    public AskingForTheAccountsSample(BotDirectory directory, PaperTotalAt totals) {
        this.directory = directory;
        this.totals = totals;
    }

    public List<AccountRef> peek() {
        return directory.accountsWithPaperBots(10, Optional.empty());
    }

    public Amount total(AccountRef account) {
        return totals.totalAt(account, Instant.EPOCH);
    }
}
