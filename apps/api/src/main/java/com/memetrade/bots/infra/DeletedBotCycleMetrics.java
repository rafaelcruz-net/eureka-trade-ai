package com.memetrade.bots.infra;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U2 (OD-1; BR4.4; NFR5.5): {@code bot_cycles_skipped_deleted}, the cycles already
 * dispatched that found the deletion mark when they locked the bot and were skipped (no decision, no order, no row of
 * {@code bot_cycle}). Worker only, registered with zero at start-up, without labels.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class DeletedBotCycleMetrics {

    public static final String SKIPPED = "bot_cycles_skipped_deleted";

    private final Counter skipped;

    public DeletedBotCycleMetrics(MeterRegistry meters) {
        this.skipped = Counter.builder(SKIPPED)
                .description("Cycles of a bot marked as deleted, skipped when the bot was locked (U2)")
                .register(meters);
    }

    public void skipped() {
        skipped.increment();
    }
}
