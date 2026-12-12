package com.memetrade.shared.scheduling;

import java.time.Instant;
import java.util.Objects;

/**
 * 261211-canvas-charts U1, C5 (entities.md PassOutcome, BR3.5): what one pass did, for the metrics and the log of the
 * scheduler. Counts only, never an account nor a value.
 *
 * @param passName the name of the pass ({@link SeriesPass#name()})
 * @param startedAt the instant the pass started, from the injectable clock
 * @param durationMillis how long it took, 0 or more
 * @param knownWritten points written KNOWN
 * @param unknownWritten points written UNKNOWN
 * @param purgedRows rows deleted by the retention purge of the pass
 * @param accountFailures accounts that failed and were skipped in this pass
 * @param skippedLocked true when another instance held the lock and the pass did nothing
 * @param failed true when the pass as a whole failed
 */
public record PassOutcome(
        String passName,
        Instant startedAt,
        long durationMillis,
        int knownWritten,
        int unknownWritten,
        int purgedRows,
        int accountFailures,
        boolean skippedLocked,
        boolean failed) {

    public PassOutcome {
        Objects.requireNonNull(passName, "passName");
        Objects.requireNonNull(startedAt, "startedAt");
        if (durationMillis < 0 || knownWritten < 0 || unknownWritten < 0 || purgedRows < 0 || accountFailures < 0) {
            throw new IllegalArgumentException("The counts and the duration of a pass are never negative");
        }
    }

    /** Another instance held the lock: nothing was done. */
    public static PassOutcome skipped(String passName, Instant startedAt) {
        return new PassOutcome(passName, startedAt, 0, 0, 0, 0, 0, true, false);
    }

    /** The pass failed as a whole after {@code durationMillis}. */
    public static PassOutcome failure(String passName, Instant startedAt, long durationMillis) {
        return new PassOutcome(passName, startedAt, Math.max(0, durationMillis), 0, 0, 0, 0, false, true);
    }

    /** The result label of the metric {@code charts_pass_runs_total}: {@code ok}, {@code failed} or {@code skipped_locked}. */
    public String result() {
        if (failed) {
            return "failed";
        }
        return skippedLocked ? "skipped_locked" : "ok";
    }
}
