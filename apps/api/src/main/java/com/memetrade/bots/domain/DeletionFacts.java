package com.memetrade.bots.domain;

import com.memetrade.bots.api.BotState;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * 261201-bot-delete-discovery U2 (BR1.2 to BR1.4, BR2.3): what the deletion of a bot depends on, read under the lock of
 * the bot. The open PAPER positions are not here: they are read lazily, only when the rules need them (never for a REAL
 * bot, nor for a state that is refused anyway).
 *
 * @param hasLimitsVersion whether the bot has a recorded version of limits ({@code current_limits_version})
 * @param hasOrders whether the bot has any PAPER or REAL order
 * @param mark the existing deletion mark of the bot, if it is already marked
 */
public record DeletionFacts(
        BotMarket market, BotState state, boolean hasLimitsVersion, boolean hasOrders, Optional<ExistingMark> mark) {

    public DeletionFacts {
        Objects.requireNonNull(market, "market");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(mark, "mark");
    }

    /** The mark already recorded in {@code bot_deletion} (ADR-002: the only source of the mark). */
    public record ExistingMark(Instant deletedAt, Instant undoDeadline) {
        public ExistingMark {
            Objects.requireNonNull(deletedAt, "deletedAt");
            Objects.requireNonNull(undoDeadline, "undoDeadline");
        }
    }
}
