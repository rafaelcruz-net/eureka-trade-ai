package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261201-bot-delete-discovery U4, Step 17 (observability-design.md OD-3; NFR5.6): no alert is new, because the metrics
 * of the alerts {@code RealExecutionAmbiguousOld} and {@code RealExecutionSigningRefused} do not filter by the origin:
 * an ambiguous sale of a close request is counted by the gauges the ambiguous job refreshes, like any REAL order.
 */
class CloseRequestAmbiguousMetricIT extends AbstractRealCloseIT {

    @Autowired
    private MeterRegistry meters;

    @Test
    void anAmbiguousSaleOfACloseRequestIsCountedByTheGaugeOfTheAmbiguousOrders() {
        Stopped stopped = stoppedWith(UNITS);
        UUID requestId = request(stopped, UNITS);
        job(new CountingSource().available(stopped.mint(), UNITS)).runOnce();
        driver.runOnce();
        UUID order = orderOf(requestId, stopped.mint());
        assertThat(state(order)).isEqualTo("SENT");
        jdbc.sql("update real_order set state = 'AMBIGUOUS', updated_at = now() - interval '10 minutes'"
                        + " where real_order_id = :id")
                .param("id", order)
                .update();

        ambiguous.runOnce();

        assertThat(jdbc.sql("select origin from real_order where real_order_id = :id")
                        .param("id", order)
                        .query(String.class)
                        .single())
                .isEqualTo("CLOSE_REQUEST");
        assertThat(meters.get("real_orders_ambiguous_open").gauge().value())
                .as("the gauge counts the ambiguous sale of the close request")
                .isGreaterThanOrEqualTo(1.0);
    }
}
