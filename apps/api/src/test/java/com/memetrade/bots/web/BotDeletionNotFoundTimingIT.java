package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 261201-bot-delete-discovery U2, Step 11 (SD-2; NFR3.4): the 404 of a bot of another account and the 404 of an id that
 * does not exist take the same time: 20 warm-ups are discarded, then 200 requests of each case alternate; the p95 of
 * the two differ by 20 ms at most (the tolerance of the CI runner; the expected difference is below 1 ms).
 */
class BotDeletionNotFoundTimingIT extends AbstractSelectionRoutesIT {

    private static final Logger log = LoggerFactory.getLogger(BotDeletionNotFoundTimingIT.class);

    private static final int WARM_UP = 20;
    private static final int MEASURED = 200;
    private static final long TOLERANCE_NANOS = 20_000_000L;

    @Test
    void theTwoCasesOfThe404TakeTheSameTime() throws Exception {
        Guest owner = signIn();
        Guest stranger = signIn();
        String strangersBot = validated(owner, DISCOVERY);
        List<Long> other = new ArrayList<>();
        List<Long> unknown = new ArrayList<>();

        for (int i = 0; i < WARM_UP + MEASURED; i++) {
            long otherNanos = timed(stranger, strangersBot);
            long unknownNanos = timed(stranger, UUID.randomUUID().toString());
            if (i >= WARM_UP) {
                other.add(otherNanos);
                unknown.add(unknownNanos);
            }
        }

        long otherP95 = p95(other);
        long unknownP95 = p95(unknown);
        log.info(
                "event=BOT_DELETION_NOT_FOUND_TIMING otherP95Micros={} unknownP95Micros={}",
                otherP95 / 1_000,
                unknownP95 / 1_000);
        assertThat(Math.abs(otherP95 - unknownP95)).isLessThanOrEqualTo(TOLERANCE_NANOS);
    }

    private long timed(Guest guest, String botId) throws Exception {
        long start = System.nanoTime();
        int status = call(guest, idem(delete("/api/v1/bots/" + botId))).getStatus();
        long elapsed = System.nanoTime() - start;
        assertThat(status).isEqualTo(404);
        return elapsed;
    }

    private static long p95(List<Long> samples) {
        List<Long> sorted = new ArrayList<>(samples);
        Collections.sort(sorted);
        return sorted.get((int) Math.ceil(sorted.size() * 0.95) - 1);
    }
}
