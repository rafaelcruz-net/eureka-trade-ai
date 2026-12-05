package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.PositionClose;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 261201-bot-delete-discovery U4, Step 16 (performance-design.md PD-3; NFR4.4): a request of 10 tokens, one sale at a
 * time, with the TxSigner in process, the recorded router and the clock of the job advanced 5 s per pass (the interval
 * of the job). The time of the clock until the request completes and the passes are recorded WITHOUT a gate; the
 * scenario {@code real} records the real time on the local validator.
 */
class RealCloseTenTokensIT extends AbstractRealCloseIT {

    private static final Logger log = LoggerFactory.getLogger(RealCloseTenTokensIT.class);

    @Test
    void aRequestOfTenTokensCompletesOneSaleAtATimeAndItsTimeIsRecorded() {
        Stopped stopped = stoppedWith(UNITS);
        List<PositionClose.Item> items = new ArrayList<>();
        items.add(new PositionClose.Item(stopped.mint(), UNITS));
        CountingSource source = new CountingSource().available(stopped.mint(), UNITS);
        for (int token = 1; token < 10; token++) {
            String mint = token("0.000" + token, 6, 5);
            stopped.seed().buy(stopped.botId(), mint, UNITS, 100_000_000L, 5_000);
            items.add(new PositionClose.Item(mint, UNITS));
            source.available(mint, UNITS);
        }
        UUID requestId = request(stopped.setup(), stopped.botId(), items);
        Instant started = clock.instant();
        int passes = 0;

        while (status(stopped, requestId).status() == CloseRequestStatus.RequestStatus.OPEN && passes < 40) {
            job(source).runOnce();
            passes++;
            jdbc.sql("select real_order_id from real_order where close_request_id = :r and state = 'PROPOSED'")
                    .param("r", requestId)
                    .query(UUID.class)
                    .list()
                    .forEach(order -> settle(order, UNITS));
            clock.advance(Duration.ofSeconds(5));
        }

        CloseRequestStatus status = status(stopped, requestId);
        log.info(
                "U4 ten tokens (no gate): result={} passes={} clockSeconds={}",
                status.status(),
                passes,
                Duration.between(started, clock.instant()).toSeconds());
        assertThat(status.status()).isEqualTo(CloseRequestStatus.RequestStatus.COMPLETED);
        assertThat(status.count(CloseRequestStatus.PositionStatus.CLOSED)).isEqualTo(10);
        assertThat(orders(requestId)).hasSize(10);
    }

    private CloseRequestStatus status(Stopped stopped, UUID requestId) {
        return positionClose
                .status(stopped.tenantId(), stopped.botId(), requestId)
                .orElseThrow();
    }
}
