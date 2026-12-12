package com.memetrade.shared.scheduling;

import java.time.Instant;

/**
 * 261211-canvas-charts U1, C5 (ADR-003, BR3.4): one pass of the chart series, called by the single
 * {@link ChartSeriesScheduler} every 5 minutes in the worker. A neutral type of {@code shared}: the modules implement
 * it (the P&L PAPER history in U1, the hourly price in U3) and the scheduler knows only this interface, never a class of
 * a module.
 *
 * <p>Rules of every implementation: it takes its own ShedLock and returns at once when another instance holds it; it
 * never throws to the scheduler (a failure becomes {@link PassOutcome#failed()}); {@code now} comes from the injectable
 * clock of the scheduler, never from {@code Instant.now()}.
 */
public interface SeriesPass {

    /** The short name of the pass, the {@code pass} label of the metrics (for example {@code pnl}). */
    String name();

    /** Runs the pass at {@code now} and tells what it did. */
    PassOutcome run(Instant now);
}
