package com.memetrade.shared.scheduling;

import com.memetrade.pnl.infra.PaperPnlHistoryPass;

/**
 * 261211-canvas-charts U1 (test sources only): a class of {@code shared.scheduling} that knows a class of a module.
 * {@code ArchitectureTest} must fail on it.
 */
public final class ImportingAModuleSample {

    private ImportingAModuleSample() {}

    public static String nameOfThePnlPass() {
        return PaperPnlHistoryPass.class.getSimpleName();
    }
}
