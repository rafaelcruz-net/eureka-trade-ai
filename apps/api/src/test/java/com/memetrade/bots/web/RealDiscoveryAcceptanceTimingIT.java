package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.memetrade.pnl.modeview.ModeBlockExecutor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 14 of 261201-bot-delete-discovery U3 (performance-design.md PD-2; NFR4.4): a measure WITHOUT a gate of time. The
 * p95 of the validation (step 3) of a REAL draft in discovery and of {@code PUT /selection} with the acceptance, 20
 * warm-ups and 200 measures each, registered in the output of the test. Before measuring it waits for the pool of the
 * blocks of the P&L to be idle (regression of {@code MismatchAuditAfterTheBlockIT}).
 */
class RealDiscoveryAcceptanceTimingIT extends AbstractSelectionRoutesIT {

    private static final int WARM_UPS = 20;
    private static final int MEASURES = 200;

    @Autowired
    private ModeBlockExecutor blocks;

    @BeforeEach
    void waitForTheBlocksOfEarlierTests() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (blocks.activeCount() > 0) {
            assertThat(System.nanoTime())
                    .as("the blocks of earlier tests ended")
                    .isLessThan(deadline);
            Thread.sleep(20);
        }
    }

    @Test
    void theP95OfTheValidationAndOfTheEditIsRegistered() throws Exception {
        Guest guest = signIn();
        String edited = realValidated(guest, customRules("60000"));
        List<Long> validations = new ArrayList<>();
        List<Long> edits = new ArrayList<>();

        for (int i = 0; i < WARM_UPS + MEASURES; i++) {
            String draft = realDiscoveryDraft(guest);
            long started = System.nanoTime();
            ok(call(guest, json(put(draftPath(draft)), VALIDATE_ACCEPTED)));
            long validation = System.nanoTime() - started;
            started = System.nanoTime();
            ok(selection(guest, edited, ACCEPTED_DISCOVERY));
            long edit = System.nanoTime() - started;
            if (i >= WARM_UPS) {
                validations.add(validation);
                edits.add(edit);
            }
        }

        System.out.printf(
                "RealDiscoveryAcceptanceTimingIT: step3 p95=%d ms, selection p95=%d ms (%d measures, no gate)%n",
                TimeUnit.NANOSECONDS.toMillis(p95(validations)), TimeUnit.NANOSECONDS.toMillis(p95(edits)), MEASURES);
        assertThat(validations).hasSize(MEASURES);
        assertThat(edits).hasSize(MEASURES);
    }

    private static long p95(List<Long> samples) {
        List<Long> sorted = new ArrayList<>(samples);
        sorted.sort(Long::compare);
        return sorted.get((int) Math.ceil(sorted.size() * 0.95) - 1);
    }
}
