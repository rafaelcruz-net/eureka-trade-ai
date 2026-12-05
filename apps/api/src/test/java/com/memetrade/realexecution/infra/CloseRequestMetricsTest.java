package com.memetrade.realexecution.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.RealFailureCode;
import com.memetrade.realexecution.api.RealOrderState;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 17 (observability-design.md OD-1; NFR5.1 to NFR5.3): every series of the close
 * requests is registered at zero at start-up with labels from closed lists, and each count goes to its series.
 */
class CloseRequestMetricsTest {

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final CloseRequestMetrics metrics = new CloseRequestMetrics(meters);

    private double count(String name, String... tags) {
        return meters.get(name).tags(tags).counter().count();
    }

    @Test
    void everySeriesIsRegisteredAtZeroAtStartUp() {
        assertThat(meters.find(CloseRequestMetrics.REQUESTS).counters()).hasSize(2);
        assertThat(meters.find(CloseRequestMetrics.POSITIONS).counters())
                .hasSize(CloseRequestMetrics.STATUSES.size() * CloseRequestMetrics.REASONS.size());
        assertThat(meters.find(CloseRequestMetrics.WAITS_EXPIRED).counters()).hasSize(5);
        assertThat(meters.find(CloseRequestMetrics.HOLDINGS_UNAVAILABLE).counters())
                .hasSize(3);
        assertThat(meters.getMeters())
                .allSatisfy(meter ->
                        assertThat(meter.measure().iterator().next().getValue()).isZero());
    }

    @Test
    void theReasonsAreEveryCodeOfTheOrderEveryReasonOfTheItemAndNone() {
        assertThat(CloseRequestMetrics.REASONS)
                .contains("NO_ROUTE", "LIQUIDATION", "MODE_LOWERED", "SIGNING_REFUSED", "PAUSED")
                .contains("OTHER_SALE_IN_PROGRESS", "EXIT_GUARD_WAIT", "POSITIONS_UNAVAILABLE", "REAL_DISABLED")
                .contains("NONE")
                .doesNotHaveDuplicates();
        for (RealFailureCode code : RealFailureCode.values()) {
            assertThat(CloseRequestMetrics.REASONS).contains(code.name());
        }
    }

    @Test
    void theEndOfARequestCountsTheResultAndEachPositionThatEnded() {
        CloseRequestStatus status = CloseRequestStatus.of(
                UUID.randomUUID(),
                List.of(
                        facts("A", RealOrderState.CONFIRMED, null),
                        facts("B", RealOrderState.FAILED, "NO_ROUTE"),
                        facts("C", RealOrderState.CANCELLED, "LIQUIDATION")));

        metrics.finished(status);

        assertThat(count(CloseRequestMetrics.REQUESTS, "result", "PARTIALLY_FAILED"))
                .isEqualTo(1.0);
        assertThat(count(CloseRequestMetrics.POSITIONS, "status", "CLOSED", "reason", "NONE"))
                .isEqualTo(1.0);
        assertThat(count(CloseRequestMetrics.POSITIONS, "status", "NO_ROUTE", "reason", "NO_ROUTE"))
                .isEqualTo(1.0);
        assertThat(count(CloseRequestMetrics.POSITIONS, "status", "FAILED", "reason", "LIQUIDATION"))
                .isEqualTo(1.0);
    }

    @Test
    void anExpiredWaitAndAnUnavailableReadAreCountedByTheirLabel() {
        metrics.waitExpired("REAL_DISABLED");
        metrics.holdingsUnavailable("JOB");

        assertThat(count(CloseRequestMetrics.WAITS_EXPIRED, "reason", "REAL_DISABLED"))
                .isEqualTo(1.0);
        assertThat(count(CloseRequestMetrics.HOLDINGS_UNAVAILABLE, "route", "JOB"))
                .isEqualTo(1.0);
    }

    @Test
    void aLabelOutsideTheClosedListsIsRefused() {
        assertThatThrownBy(() -> metrics.waitExpired("SOMETHING_ELSE")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> metrics.holdingsUnavailable("ADMIN")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theBotsCountTheirRoutesOnTheSameSeries() {
        CloseRequestMetrics.holdingsUnavailableCounter(meters, "DELETE").increment();

        assertThat(count(CloseRequestMetrics.HOLDINGS_UNAVAILABLE, "route", "DELETE"))
                .isEqualTo(1.0);
        assertThat(meters.find(CloseRequestMetrics.HOLDINGS_UNAVAILABLE).counters())
                .hasSize(3);
    }

    private static CloseRequestStatus.ItemFacts facts(String mint, RealOrderState state, String code) {
        return new CloseRequestStatus.ItemFacts(
                mint, Optional.empty(), Optional.empty(), Optional.of(state), Optional.ofNullable(code));
    }
}
