package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionStatus;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Step 19 of 261201-bot-delete-discovery U1 (observability-design.md OD-1, OD-2; NFR5.1 to NFR5.5): the names and types
 * of the discovery meters, every series registered from the start (the starvation gauge with 0 in BOTH modes), only
 * closed labels (never a bot, a tenant nor a mint), and a mode absent from a starvation run written 0.
 */
class DiscoveryMetricsTest {

    private static final Set<String> ALLOWED_TAGS = Set.of("mode", "kind", "reason");

    private final MeterRegistry meters = new SimpleMeterRegistry();
    private final DiscoveryMetrics metrics = new DiscoveryMetrics(meters);

    @Test
    void everyMeterExistsFromTheStartWithItsType() {
        assertThat(type("discovery_selected_tokens")).isEqualTo(Meter.Type.DISTRIBUTION_SUMMARY);
        assertThat(type("discovery_candidates")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_empty_cycles")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_bots_without_selection_24h")).isEqualTo(Meter.Type.GAUGE);
        assertThat(type("discovery_cycle_unavailable")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_selection_changed")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_filter_mismatch")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_exit_only_buy_discarded")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_starvation_query_failures")).isEqualTo(Meter.Type.COUNTER);
        assertThat(type("discovery_starvation_last_success_timestamp_seconds")).isEqualTo(Meter.Type.GAUGE);
        for (String mode : new String[] {"PAPER", "REAL"}) {
            assertThat(starving(mode)).isZero();
            assertThat(meters.find("discovery_selected_tokens")
                            .tag("mode", mode)
                            .summaries())
                    .hasSize(SelectionKind.values().length);
        }
    }

    @Test
    void theLabelsAreClosedValuesOnly() {
        Set<String> keys = new TreeSet<>();
        for (Meter meter : meters.getMeters()) {
            if (!meter.getId().getName().startsWith("discovery_")) {
                continue;
            }
            for (Tag tag : meter.getId().getTags()) {
                if ("le".equals(tag.getKey())) {
                    // The bucket bound Micrometer adds to the SLO series of the summary, never a value of ours.
                    continue;
                }
                keys.add(tag.getKey());
                assertThat(tag.getValue()).matches("^[A-Z0-9_]+$");
            }
        }
        assertThat(ALLOWED_TAGS).containsAll(keys);
        assertThat(keys).doesNotContain("bot", "botId", "tenant", "tenantId", "mint");
    }

    @Test
    void aCycleRecordsTheSelectedTheEmptyTheCandidatesAndTheMismatches() {
        metrics.selected(DiscoveryMetrics.Mode.PAPER, SelectionKind.DISCOVERY, 0, 3, 1);
        metrics.selected(DiscoveryMetrics.Mode.PAPER, SelectionKind.DISCOVERY, 4, 5, 0);

        assertThat(meters.get("discovery_selected_tokens")
                        .tags("mode", "PAPER", "kind", "DISCOVERY")
                        .summary()
                        .count())
                .isEqualTo(2);
        assertThat(counter("discovery_empty_cycles", "mode", "PAPER", "kind", "DISCOVERY"))
                .isEqualTo(1);
        assertThat(counter("discovery_candidates", "mode", "PAPER")).isEqualTo(8);
        assertThat(counter("discovery_filter_mismatch", "mode", "PAPER")).isEqualTo(1);
        assertThat(counter("discovery_candidates", "mode", "REAL")).isZero();
    }

    @Test
    void theSelectionChangedIsCountedApartFromTheUnavailableReads() {
        metrics.unavailable(DiscoveryMetrics.Mode.REAL, SelectionStatus.LISTING_UNAVAILABLE);
        metrics.unavailable(DiscoveryMetrics.Mode.REAL, SelectionStatus.SELECTION_CHANGED);
        metrics.exitOnlyBuyDiscarded(DiscoveryMetrics.Mode.REAL);

        assertThat(counter("discovery_cycle_unavailable", "mode", "REAL", "reason", "LISTING_UNAVAILABLE"))
                .isEqualTo(1);
        assertThat(counter("discovery_cycle_unavailable", "mode", "REAL", "reason", "FILTER_UNAVAILABLE"))
                .isZero();
        assertThat(counter("discovery_selection_changed", "mode", "REAL")).isEqualTo(1);
        assertThat(counter("discovery_exit_only_buy_discarded", "mode", "REAL")).isEqualTo(1);
    }

    @Test
    void aModeAbsentFromARunIsWrittenZeroAndAFailureKeepsTheLastValues() {
        Instant first = Instant.parse("2026-12-02T12:00:00Z");
        metrics.starving(Map.of(DiscoveryMetrics.Mode.PAPER, 3L, DiscoveryMetrics.Mode.REAL, 2L), first);
        metrics.starving(Map.of(DiscoveryMetrics.Mode.REAL, 1L), first.plusSeconds(300));

        assertThat(starving("PAPER")).isZero();
        assertThat(starving("REAL")).isEqualTo(1);

        metrics.starvationFailed();

        assertThat(starving("REAL")).isEqualTo(1);
        assertThat(counter("discovery_starvation_query_failures")).isEqualTo(1);
        assertThat(meters.get("discovery_starvation_last_success_timestamp_seconds")
                        .gauge()
                        .value())
                .isEqualTo(first.plusSeconds(300).getEpochSecond());
    }

    @Test
    void theModeOfABotFollowsItsMarket() {
        assertThat(DiscoveryMetrics.modeOf(true)).isEqualTo(DiscoveryMetrics.Mode.REAL);
        assertThat(DiscoveryMetrics.modeOf(false)).isEqualTo(DiscoveryMetrics.Mode.PAPER);
    }

    private Meter.Type type(String name) {
        return meters.get(name).meters().iterator().next().getId().getType();
    }

    private double starving(String mode) {
        return meters.get("discovery_bots_without_selection_24h")
                .tag("mode", mode)
                .gauge()
                .value();
    }

    private double counter(String name, String... tags) {
        return meters.get(name).tags(tags).counter().count();
    }
}
