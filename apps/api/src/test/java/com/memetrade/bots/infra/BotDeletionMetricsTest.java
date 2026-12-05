package com.memetrade.bots.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U2, Step 18 (observability-design.md OD-1; NFR5.1 to NFR5.5): the meters of the deletion
 * exist with zero from the start for every closed label, count each path, never take an id as a label, and the worker
 * registers only the counter of the skipped cycle.
 */
class BotDeletionMetricsTest {

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final BotDeletionMetrics metrics = new BotDeletionMetrics(meters);

    @Test
    void everySeriesIsRegisteredWithZeroAtStartUp() {
        assertThat(meters.find(BotDeletionMetrics.DELETIONS).counters()).hasSize(4);
        assertThat(meters.find(BotDeletionMetrics.UNDOS).counters()).hasSize(2);
        // 261201-bot-delete-discovery U4 (OD-1, NFR5.4): 13 reasons (the 7 of the U2, CLOSE_PENDING, ORDER_IN_PROGRESS
        // and the 4 other codes of the close request) by 3 operations (DELETE, UNDO, CLOSE_REQUEST).
        assertThat(meters.find(BotDeletionMetrics.REFUSALS).counters()).hasSize(13 * 3);
        // U3 (SD-2), U4: 4 causes by 4 operations (DELETE, UNDO, REAL_DISCOVERY_ACCEPTANCE, CLOSE_REQUEST).
        assertThat(meters.find(BotDeletionMetrics.AUDIT_FAILURES).counters()).hasSize(4 * 4);
        assertThat(meters.getMeters())
                .allSatisfy(meter -> assertThat(((io.micrometer.core.instrument.Counter) meter).count())
                        .isZero());
    }

    @Test
    void eachPathCountsInItsOwnSeries() {
        metrics.deleted("MARKED", "PAPER");
        metrics.deleted("HARD_DELETED", "PAPER");
        metrics.undo("UNDONE");
        metrics.undo("EXPIRED");
        metrics.refused("STATE_ACTIVE", "DELETE");
        metrics.refused("TENANT_MISMATCH", "UNDO");
        metrics.auditFailed("QUEUE_FULL", "DELETE");
        metrics.auditFailed("DEADLINE", "REAL_DISCOVERY_ACCEPTANCE");

        assertThat(count(BotDeletionMetrics.DELETIONS, "outcome", "MARKED", "market", "PAPER"))
                .isEqualTo(1.0);
        assertThat(count(BotDeletionMetrics.DELETIONS, "outcome", "HARD_DELETED", "market", "PAPER"))
                .isEqualTo(1.0);
        assertThat(count(BotDeletionMetrics.DELETIONS, "outcome", "MARKED", "market", "REAL"))
                .isZero();
        assertThat(meters.get(BotDeletionMetrics.UNDOS)
                        .tag("outcome", "EXPIRED")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(count(BotDeletionMetrics.REFUSALS, "reason", "STATE_ACTIVE", "operation", "DELETE"))
                .isEqualTo(1.0);
        assertThat(count(BotDeletionMetrics.REFUSALS, "reason", "TENANT_MISMATCH", "operation", "UNDO"))
                .isEqualTo(1.0);
        assertThat(count(BotDeletionMetrics.AUDIT_FAILURES, "cause", "QUEUE_FULL", "operation", "DELETE"))
                .isEqualTo(1.0);
        assertThat(count(BotDeletionMetrics.AUDIT_FAILURES, "cause", "QUEUE_FULL", "operation", "UNDO"))
                .isZero();
        assertThat(count(
                        BotDeletionMetrics.AUDIT_FAILURES,
                        "cause",
                        "DEADLINE",
                        "operation",
                        "REAL_DISCOVERY_ACCEPTANCE"))
                .isEqualTo(1.0);
    }

    /** U3 (SD-2): an unknown operation of a lost audit is refused like an unknown cause. */
    @Test
    void anUnknownOperationOfALostAuditIsRefused() {
        assertThatThrownBy(() -> metrics.auditFailed("QUEUE_FULL", "PAUSE"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anUnknownLabelIsRefusedAndNeverCreatesASeries() {
        int before = meters.getMeters().size();

        assertThatThrownBy(() -> metrics.refused("a0b1c2d3-bot-id", "DELETE"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(meters.getMeters()).hasSize(before);
    }

    @Test
    void noLabelEverCarriesABotAPersonNorATenant() {
        Set<String> keys = meters.getMeters().stream()
                .flatMap(meter -> meter.getId().getTags().stream())
                .map(tag -> tag.getKey())
                .collect(Collectors.toSet());

        assertThat(keys).containsExactlyInAnyOrder("outcome", "market", "reason", "operation", "cause");
        assertThat(meters.getMeters()).map(Meter::getId).allSatisfy(id -> assertThat(id.getTags())
                .allSatisfy(tag -> assertThat(tag.getValue()).doesNotContainPattern("[0-9a-f]{8}-")));
    }

    @Test
    void theWorkerCountsOnlyTheSkippedCycle() {
        SimpleMeterRegistry worker = new SimpleMeterRegistry();
        DeletedBotCycleMetrics cycles = new DeletedBotCycleMetrics(worker);

        cycles.skipped();

        assertThat(worker.getMeters()).hasSize(1);
        assertThat(worker.get(DeletedBotCycleMetrics.SKIPPED).counter().count()).isEqualTo(1.0);
    }

    private double count(String name, String k1, String v1, String k2, String v2) {
        return meters.get(name).tag(k1, v1).tag(k2, v2).counter().count();
    }
}
