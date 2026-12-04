package com.memetrade.bots.infra;

import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * The meters of the automatic discovery (261201-bot-delete-discovery U1; BR2.6; NFR5.1 to NFR5.5; observability-design
 * OD-1), in the worker only, all registered in the constructor so every series exists from the start, the gauge of the
 * starving bots with 0 in BOTH modes. Prometheus adds {@code _total} to the counters:
 *
 * <ul>
 *   <li>{@code discovery_selected_tokens{mode,kind}}: tokens selected per cycle, SLOs 0, 1, 5 and 10;
 *   <li>{@code discovery_candidates{mode}}: candidates the database returned (base of the divergence ratio);
 *   <li>{@code discovery_empty_cycles{mode,kind}}: cycles that selected no token;
 *   <li>{@code discovery_bots_without_selection_24h{mode}}: ACTIVE discovery bots without a selected token in 24 h;
 *   <li>{@code discovery_cycle_unavailable{mode,reason}}: FILTER_UNAVAILABLE, BLOCKLIST_UNAVAILABLE (U3) and
 *       LISTING_UNAVAILABLE;
 *   <li>{@code discovery_blocked_removed{mode}}: per cycle in discovery, the blocked tokens left out (U3, OD-1);
 *   <li>{@code discovery_selection_changed{mode}}: cycles whose selection changed under them (no alert);
 *   <li>{@code discovery_filter_mismatch{mode}} and {@code discovery_exit_only_buy_discarded{mode}};
 *   <li>{@code discovery_starvation_query_failures} and {@code discovery_starvation_last_success_timestamp_seconds}.
 * </ul>
 *
 * Labels are closed enums only: never a bot, a tenant nor a mint.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class DiscoveryMetrics {

    /** The two modes; every gauge and counter exists for both. */
    public enum Mode {
        PAPER,
        REAL
    }

    private final Map<String, DistributionSummary> selected = new HashMap<>();
    private final Map<String, Counter> empty = new HashMap<>();
    private final Map<String, Counter> unavailable = new HashMap<>();
    private final Map<Mode, Counter> candidates = new EnumMap<>(Mode.class);
    private final Map<Mode, DistributionSummary> blockedRemoved = new EnumMap<>(Mode.class);
    private final Map<Mode, Counter> changed = new EnumMap<>(Mode.class);
    private final Map<Mode, Counter> mismatch = new EnumMap<>(Mode.class);
    private final Map<Mode, Counter> exitOnlyBuys = new EnumMap<>(Mode.class);
    private final Map<Mode, AtomicLong> starving = new EnumMap<>(Mode.class);
    private final Counter starvationFailures;
    private final AtomicLong lastStarvationSuccess = new AtomicLong();

    public DiscoveryMetrics(MeterRegistry meters) {
        for (Mode mode : Mode.values()) {
            for (SelectionKind kind : SelectionKind.values()) {
                selected.put(
                        key(mode, kind.name()),
                        DistributionSummary.builder("discovery_selected_tokens")
                                .description("Tokens selected by one cycle of a bot (U1)")
                                // OD-1 asks for 0, 1, 5 and 10; Micrometer takes only bounds above 0, so the
                                // bucket "0 tokens" is le=0.5 (the counts are whole numbers).
                                .serviceLevelObjectives(0.5, 1, 5, 10)
                                .tag("mode", mode.name())
                                .tag("kind", kind.name())
                                .register(meters));
                empty.put(
                        key(mode, kind.name()),
                        counter(meters, "discovery_empty_cycles", "Cycles that selected no token (U1)", mode)
                                .tag("kind", kind.name())
                                .register(meters));
            }
            // 261201-bot-delete-discovery U3 (OD-1, NFR5.2): BLOCKLIST_UNAVAILABLE, the block list not read (only a
            // REAL
            // bot in discovery reaches it; the PAPER series stays at 0).
            for (SelectionStatus reason : new SelectionStatus[] {
                SelectionStatus.FILTER_UNAVAILABLE,
                SelectionStatus.BLOCKLIST_UNAVAILABLE,
                SelectionStatus.LISTING_UNAVAILABLE
            }) {
                unavailable.put(
                        key(mode, reason.name()),
                        counter(meters, "discovery_cycle_unavailable", "Cycles without the selection read (U1)", mode)
                                .tag("reason", reason.name())
                                .register(meters));
            }
            candidates.put(
                    mode,
                    counter(meters, "discovery_candidates", "Candidates returned by the database (U1)", mode)
                            .register(meters));
            blockedRemoved.put(
                    mode,
                    DistributionSummary.builder("discovery_blocked_removed")
                            .description("Blocked tokens left out of the candidates of one discovery cycle (U3)")
                            .tag("mode", mode.name())
                            .register(meters));
            changed.put(
                    mode,
                    counter(meters, "discovery_selection_changed", "Cycles whose selection changed (U1)", mode)
                            .register(meters));
            mismatch.put(
                    mode,
                    counter(meters, "discovery_filter_mismatch", "Candidates the decision refused again (U1)", mode)
                            .register(meters));
            exitOnlyBuys.put(
                    mode,
                    counter(meters, "discovery_exit_only_buy_discarded", "BUY for an EXIT_ONLY mint (U1)", mode)
                            .register(meters));
            AtomicLong value = new AtomicLong();
            starving.put(mode, value);
            Gauge.builder("discovery_bots_without_selection_24h", value, AtomicLong::get)
                    .description("ACTIVE discovery bots without a selected token in 24 hours (U1)")
                    .tag("mode", mode.name())
                    .register(meters);
        }
        starvationFailures = Counter.builder("discovery_starvation_query_failures")
                .description("Failed runs of the starvation query (U1)")
                .register(meters);
        Gauge.builder("discovery_starvation_last_success_timestamp_seconds", lastStarvationSuccess, AtomicLong::get)
                .description("Epoch seconds of the last successful starvation query (U1)")
                .register(meters);
    }

    /** One cycle with its selection read: the selected tokens, the candidates and the refused ones. */
    public void selected(Mode mode, SelectionKind kind, int tokens, int candidatesRead, int mismatches) {
        selected.get(key(mode, kind.name())).record(tokens);
        if (tokens == 0) {
            empty.get(key(mode, kind.name())).increment();
        }
        candidates.get(mode).increment(candidatesRead);
        mismatch.get(mode).increment(mismatches);
    }

    /** One cycle that evaluated only exits because the selection could not be read. */
    public void unavailable(Mode mode, SelectionStatus reason) {
        if (reason == SelectionStatus.SELECTION_CHANGED) {
            changed.get(mode).increment();
            return;
        }
        Counter counter = unavailable.get(key(mode, reason.name()));
        if (counter != null) {
            counter.increment();
        }
    }

    /** U3 (OD-1, NFR5.4): one cycle of a bot in discovery and how many blocked tokens left its candidates. */
    public void blockedRemoved(Mode mode, int count) {
        blockedRemoved.get(mode).record(count);
    }

    public void exitOnlyBuyDiscarded(Mode mode) {
        exitOnlyBuys.get(mode).increment();
    }

    /** OD-2: every mode receives its count; a mode absent from the result is written 0, never kept. */
    public void starving(Map<Mode, Long> counts, Instant at) {
        for (Mode mode : Mode.values()) {
            starving.get(mode).set(counts.getOrDefault(mode, 0L));
        }
        lastStarvationSuccess.set(at.getEpochSecond());
    }

    /** OD-2: a failed run keeps the last values of the gauges and counts the failure. */
    public void starvationFailed() {
        starvationFailures.increment();
    }

    public static Mode modeOf(boolean real) {
        return real ? Mode.REAL : Mode.PAPER;
    }

    private static Counter.Builder counter(MeterRegistry meters, String name, String description, Mode mode) {
        return Counter.builder(name).description(description).tag("mode", mode.name());
    }

    private static String key(Mode mode, String other) {
        return mode.name() + ":" + other;
    }
}
