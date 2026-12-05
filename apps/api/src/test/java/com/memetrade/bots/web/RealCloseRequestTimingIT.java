package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 16 (performance-design.md PD-2; NFR4.1, NFR4.2): the p95 of the close request
 * and of the deletion of a REAL bot through the whole filter chain, recorded WITHOUT a gate of time (no numeric target
 * is set by the NFRs yet, team.md "Desempenho"). One person signs in once and owns every bot of the measure. Before
 * measuring, the shared executor of the blocks of the P&L must be idle: nothing in this test reads the P&L, so the
 * measure is never taken behind a block read of another test.
 */
class RealCloseRequestTimingIT extends AbstractRealCloseRoutesIT {

    private static final Logger log = LoggerFactory.getLogger(RealCloseRequestTimingIT.class);
    private static final int SAMPLES = 12;

    @Test
    void theP95OfTheRequestAndOfTheDeletionIsRecorded() throws Exception {
        Stopped first = stoppedWith(UNITS);
        String bearer = bearer(first.setup());
        List<Long> requests = new ArrayList<>();
        List<Long> deletions = new ArrayList<>();
        for (int sample = 0; sample < SAMPLES; sample++) {
            UUID withPosition = sample == 0 ? first.botId() : stoppedBotOf(first, UNITS);
            long started = System.nanoTime();
            MockHttpServletResponse request = requestClose(bearer, withPosition);
            requests.add(System.nanoTime() - started);
            assertThat(request.getStatus()).isEqualTo(202);

            UUID empty = stoppedBotOf(first, 0);
            started = System.nanoTime();
            MockHttpServletResponse deletion = deleteBot(bearer, empty);
            deletions.add(System.nanoTime() - started);
            assertThat(deletion.getStatus()).isEqualTo(200);
        }

        log.info(
                "U4 timing (no gate): closeRequest p95={}ms deletion p95={}ms samples={}",
                p95(requests) / 1_000_000,
                p95(deletions) / 1_000_000,
                SAMPLES);
        assertThat(requests).hasSize(SAMPLES);
        assertThat(deletions).hasSize(SAMPLES);
    }

    /** Another stopped REAL bot of the same person, holding {@code units} of the mint of the setup. */
    private UUID stoppedBotOf(Stopped first, long units) {
        UUID bot = realBotRow(first.tenantId(), first.userId());
        if (units > 0) {
            first.seed().buy(bot, first.mint(), units, 100_000_000L, 5_000);
        }
        stop(bot);
        return bot;
    }

    private static long p95(List<Long> nanos) {
        List<Long> sorted = new ArrayList<>(nanos);
        Collections.sort(sorted);
        return sorted.get((int) Math.ceil(0.95 * sorted.size()) - 1);
    }
}
