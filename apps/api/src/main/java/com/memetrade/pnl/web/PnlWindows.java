package com.memetrade.pnl.web;

import com.memetrade.pnl.api.PnlWindow;
import com.memetrade.pnl.domain.PeriodTotals;
import com.memetrade.pnl.modeview.ModePnlStatement;
import com.memetrade.shared.web.QueryParameters;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * 261121-paper-real-unico U3 (BR2.4, AC7.2.3, NFR4.7; contract C4 and C6): the period of a request of the P&L by mode or
 * of the comparison, read from {@code period}, {@code from} and {@code to} WITHOUT any read of the database.
 *
 * <ul>
 *   <li>{@code period} absent or {@code ALL}: the window ALL; {@code from} or {@code to} with it is refused;
 *   <li>{@code RANGE}: {@code from} and {@code to} required, ISO 8601 instants, {@code from} before {@code to}, at most
 *       366 days in UTC ({@code [from, to)});
 *   <li>any other {@code period} is refused.
 * </ul>
 *
 * Every refusal is a violation of the field it is about, thrown as {@code 400 VALIDATION_FAILED} by
 * {@link QueryParameters#validate()}.
 */
final class PnlWindows {

    private PnlWindows() {}

    /**
     * The window of the request, or empty with the violations recorded in {@code query} (the caller validates).
     *
     * @param query the parameters of the route, already opened with its closed list
     */
    static Optional<PnlWindow> read(QueryParameters query) {
        String period = query.text("period").orElse(ModePnlStatement.ALL);
        boolean from = query.text("from").isPresent();
        boolean to = query.text("to").isPresent();
        if (ModePnlStatement.ALL.equals(period)) {
            if (from) {
                query.violation("from", "Only with the period RANGE.");
            }
            if (to) {
                query.violation("to", "Only with the period RANGE.");
            }
            return from || to ? Optional.empty() : Optional.of(PnlWindow.all());
        }
        if (!ModePnlStatement.RANGE.equals(period)) {
            query.violation("period", "Must be ALL or RANGE.");
            return Optional.empty();
        }
        Optional<Instant> start = query.requiredInstant("from");
        Optional<Instant> end = query.requiredInstant("to");
        if (start.isEmpty() || end.isEmpty()) {
            return Optional.empty();
        }
        if (!start.get().isBefore(end.get())) {
            query.violation("from", "from must be before to.");
            return Optional.empty();
        }
        if (Duration.between(start.get(), end.get()).compareTo(PnlWindow.Range.MAX) > 0) {
            query.violation("to", "The period has at most 366 days.");
            return Optional.empty();
        }
        return Optional.of(new PnlWindow.Range(start.get(), end.get()));
    }

    /** 261216-web-canvas-fidelity U3 (C2; BR3.3): the longest previous window and its oldest start. */
    static final Duration PREVIOUS_MAX = Duration.ofDays(7);

    /**
     * 261216-web-canvas-fidelity U3 (C2; BR3.3; NFR8.22): the previous window of the comparison, from
     * {@code previousFrom} and {@code previousTo}, validated WITHOUT any read of the database. Empty, with no violation,
     * when neither came (no comparison); empty with a violation and its reason, in this order:
     *
     * <ul>
     *   <li>only one of the two: {@code PREVIOUS_WINDOW_INCOMPLETE};
     *   <li>{@code previousFrom >= previousTo}: {@code PREVIOUS_WINDOW_INVERTED};
     *   <li>{@code previousTo} after {@code now}: {@code PREVIOUS_WINDOW_FUTURE};
     *   <li>longer than 7 days: {@code PREVIOUS_WINDOW_TOO_LONG};
     *   <li>{@code previousFrom} older than {@code now} minus the 31 days of the snapshots:
     *       {@code PREVIOUS_WINDOW_OUT_OF_RETENTION}.
     * </ul>
     *
     * @param query the parameters of the route, already opened with its closed list
     * @param now the instant of the injectable clock of the route
     */
    static Optional<PeriodTotals.Window> readPrevious(QueryParameters query, Instant now) {
        boolean from = query.text("previousFrom").isPresent();
        boolean to = query.text("previousTo").isPresent();
        if (!from && !to) {
            return Optional.empty();
        }
        if (from != to) {
            query.violation(
                    from ? "previousTo" : "previousFrom",
                    "previousFrom and previousTo go together.",
                    "PREVIOUS_WINDOW_INCOMPLETE");
            return Optional.empty();
        }
        Optional<Instant> start = query.requiredInstant("previousFrom");
        Optional<Instant> end = query.requiredInstant("previousTo");
        if (start.isEmpty() || end.isEmpty()) {
            return Optional.empty();
        }
        if (!start.get().isBefore(end.get())) {
            query.violation("previousFrom", "previousFrom must be before previousTo.", "PREVIOUS_WINDOW_INVERTED");
            return Optional.empty();
        }
        if (end.get().isAfter(now)) {
            query.violation("previousTo", "The previous window cannot end in the future.", "PREVIOUS_WINDOW_FUTURE");
            return Optional.empty();
        }
        if (Duration.between(start.get(), end.get()).compareTo(PREVIOUS_MAX) > 0) {
            query.violation("previousTo", "The previous window has at most 7 days.", "PREVIOUS_WINDOW_TOO_LONG");
            return Optional.empty();
        }
        if (start.get().isBefore(now.minus(PeriodTotals.RETENTION))) {
            query.violation(
                    "previousFrom",
                    "The previous window starts within the last 31 days.",
                    "PREVIOUS_WINDOW_OUT_OF_RETENTION");
            return Optional.empty();
        }
        return Optional.of(new PeriodTotals.Window(start.get(), end.get()));
    }

    /** The period of the answer: {@code ALL}, or {@code RANGE} with its two instants. */
    static ModePnlDtos.PnlPeriodDto dto(PnlWindow window) {
        return switch (window) {
            case PnlWindow.All all -> new ModePnlDtos.PnlPeriodDto(ModePnlStatement.ALL, null, null);
            case PnlWindow.Range range ->
                new ModePnlDtos.PnlPeriodDto(ModePnlStatement.RANGE, range.from(), range.to());
        };
    }
}
