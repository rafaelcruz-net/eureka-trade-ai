package com.memetrade.bots.worker;

import java.time.Duration;

/**
 * The stopwatch of the cycle stages (performance-requirements.md "Frescor dentro da fatia"): only the {@code loadtest}
 * profile provides one ({@code bots.loadtest.CycleStopwatch}); everywhere else it is {@link #NONE} and costs nothing.
 * There is no permanent histogram in production (NFR2.1 to NFR2.3 are measured by the load scenario {@code u5}).
 */
public interface CycleTimings {

    CycleTimings NONE = new CycleTimings() {};

    /** The whole cycle, from the start of the transaction to the commit. */
    default void cycle(Duration duration, CycleResult result) {}

    /**
     * 261201-bot-delete-discovery U1 (performance-design.md PD-3, NFR4.1): the whole cycle with the selection kind of
     * the bot, so the load scenario {@code u5} compares the discovery with the own filters. Without an override, it is
     * {@link #cycle(Duration, CycleResult)}.
     */
    default void cycle(Duration duration, CycleResult result, com.memetrade.decision.api.SelectionKind kind) {
        cycle(duration, result);
    }

    /** The reads of the inputs, the decision and its record. */
    default void decision(Duration duration) {}

    /** {@code OrderGate.evaluate} plus {@code PaperExecution.execute} (NFR2.3). */
    default void barrierAndExecution(Duration duration) {}
}
