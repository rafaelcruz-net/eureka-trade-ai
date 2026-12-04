package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.bots.domain.AcceptanceOrigin;
import com.memetrade.decision.api.SelectionStatus;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Step 15 of 261201-bot-delete-discovery U3 (observability-design.md OD-1; NFR5.1 to NFR5.4): the meters of the
 * acceptance exist with zero from the start for every origin and route and count each path; the meters of the discovery
 * gain the reason {@code BLOCKLIST_UNAVAILABLE} and the summary of the blocked tokens left out, in both modes, with
 * closed labels only.
 */
class RealDiscoveryAcceptanceMetricsTest {

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final RealDiscoveryAcceptanceMetrics metrics = new RealDiscoveryAcceptanceMetrics(meters);
    private final DiscoveryMetrics discovery = new DiscoveryMetrics(meters);

    @Test
    void everySeriesOfTheAcceptanceExistsWithZeroFromTheStart() {
        assertThat(meters.find(RealDiscoveryAcceptanceMetrics.ACCEPTANCES).counters())
                .hasSize(AcceptanceOrigin.values().length);
        assertThat(meters.find(RealDiscoveryAcceptanceMetrics.REFUSALS).counters())
                .hasSize(RealDiscoveryAcceptanceMetrics.ROUTES.size());
        assertThat(meters.find(RealDiscoveryAcceptanceMetrics.ACCEPTANCES).counters())
                .allSatisfy(counter -> assertThat(counter.count()).isZero());
    }

    @Test
    void eachAcceptanceAndRefusalCountsInItsOwnSeries() {
        metrics.accepted(AcceptanceOrigin.WIZARD_VALIDATE);
        metrics.accepted(AcceptanceOrigin.EDIT_SELECTION);
        metrics.accepted(AcceptanceOrigin.EDIT_SELECTION);
        metrics.refused("START");

        assertThat(count(RealDiscoveryAcceptanceMetrics.ACCEPTANCES, "origin", "WIZARD_VALIDATE"))
                .isEqualTo(1.0);
        assertThat(count(RealDiscoveryAcceptanceMetrics.ACCEPTANCES, "origin", "EDIT_SELECTION"))
                .isEqualTo(2.0);
        assertThat(count(RealDiscoveryAcceptanceMetrics.REFUSALS, "route", "START"))
                .isEqualTo(1.0);
        assertThat(count(RealDiscoveryAcceptanceMetrics.REFUSALS, "route", "SELECTION"))
                .isZero();
    }

    @Test
    void anUnknownRouteIsRefusedAndNeverCreatesASeries() {
        int before = meters.getMeters().size();

        assertThatThrownBy(() -> metrics.refused("a0b1c2d3-bot-id")).isInstanceOf(IllegalArgumentException.class);

        assertThat(meters.getMeters()).hasSize(before);
    }

    /** NFR5.2: the block list not read counts in its own reason, for the REAL; the PAPER series exists at 0. */
    @Test
    void theBlockListNotReadCountsInItsOwnReason() {
        discovery.unavailable(DiscoveryMetrics.Mode.REAL, SelectionStatus.BLOCKLIST_UNAVAILABLE);

        assertThat(meters.get("discovery_cycle_unavailable")
                        .tag("mode", "REAL")
                        .tag("reason", "BLOCKLIST_UNAVAILABLE")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(meters.get("discovery_cycle_unavailable")
                        .tag("mode", "PAPER")
                        .tag("reason", "BLOCKLIST_UNAVAILABLE")
                        .counter()
                        .count())
                .isZero();
    }

    /** NFR5.1, NFR5.4: the cycle of a REAL bot in discovery feeds the series of the REAL, with the blocked removed. */
    @Test
    void aRealDiscoveryCycleFeedsTheSeriesOfTheReal() {
        discovery.selected(DiscoveryMetrics.Mode.REAL, com.memetrade.decision.api.SelectionKind.DISCOVERY, 3, 4, 0);
        discovery.blockedRemoved(DiscoveryMetrics.Mode.REAL, 6);
        discovery.blockedRemoved(DiscoveryMetrics.Mode.REAL, 0);

        assertThat(meters.get("discovery_selected_tokens")
                        .tag("mode", "REAL")
                        .tag("kind", "DISCOVERY")
                        .summary()
                        .count())
                .isEqualTo(1);
        assertThat(meters.get("discovery_blocked_removed")
                        .tag("mode", "REAL")
                        .summary()
                        .totalAmount())
                .isEqualTo(6.0);
        assertThat(meters.get("discovery_blocked_removed")
                        .tag("mode", "REAL")
                        .summary()
                        .count())
                .isEqualTo(2);
        assertThat(meters.get("discovery_blocked_removed")
                        .tag("mode", "PAPER")
                        .summary()
                        .count())
                .isZero();
    }

    @Test
    void noLabelEverCarriesABotAPersonATenantNorAMint() {
        Set<String> keys = new TreeSet<>();
        for (Meter meter : meters.getMeters()) {
            for (Tag tag : meter.getId().getTags()) {
                if ("le".equals(tag.getKey())) {
                    continue;
                }
                keys.add(tag.getKey());
                assertThat(tag.getValue())
                        .doesNotContainPattern("[0-9a-f]{8}-")
                        .doesNotMatch("[1-9A-HJ-NP-Za-km-z]{32,44}");
            }
        }
        assertThat(keys).isSubsetOf("origin", "route", "mode", "kind", "reason");
    }

    private double count(String name, String key, String value) {
        return meters.get(name).tag(key, value).counter().count();
    }
}
