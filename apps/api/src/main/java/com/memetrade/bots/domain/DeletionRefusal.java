package com.memetrade.bots.domain;

import com.memetrade.bots.api.BotState;
import java.util.Objects;

/**
 * 261201-bot-delete-discovery U2 (entities.md DeletionRefusal; BR1.2, BR1.4): why a deletion was refused, sent in the
 * problem ({@code reason}, {@code state}, {@code openPositions}) and recorded in the audit. Never a name nor a key.
 *
 * @param openPositions the PAPER positions OPEN or CLOSE_PENDING of the bot; 0 when it does not apply
 */
public record DeletionRefusal(Code code, Reason reason, BotState state, int openPositions) {

    public enum Code {
        /** BR1.2: the state of the bot or an open position. */
        BOT_DELETE_NOT_ALLOWED,
        /**
         * BR1.4: the deletion of a REAL bot was not available before the U4. 261201-bot-delete-discovery U4 (BR4.2): no
         * longer answered; kept so the contract documents it as such.
         */
        REAL_DELETE_NOT_AVAILABLE
    }

    public enum Reason {
        STATE_ACTIVE,
        STATE_PAUSED,
        STATE_CLOSING_PENDING,
        OPEN_POSITION,
        /** No longer answered since the U4 (BR4.2). */
        REAL_NOT_AVAILABLE,
        /** 261201-bot-delete-discovery U4 (BR4.1): the REAL positions of the bot are being sold by a close request. */
        CLOSE_PENDING,
        /** 261201-bot-delete-discovery U4 (BR4.1): the bot has a REAL order in progress. */
        ORDER_IN_PROGRESS
    }

    public DeletionRefusal {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(state, "state");
        if (openPositions < 0) {
            throw new IllegalArgumentException("openPositions is never negative");
        }
    }
}
