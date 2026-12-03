package com.memetrade.bots.application;

import com.memetrade.bots.domain.DeletionRefusal;
import java.util.Objects;

/**
 * 261201-bot-delete-discovery U2 (BR1.2, BR1.4, BR1.6): the deletion was refused; nothing was written (the whole
 * transaction rolled back, the reservation of the key included) and the refusal was handed to the limited audit. The web
 * layer answers {@code 409 BOT_DELETE_NOT_ALLOWED} or {@code 409 REAL_DELETE_NOT_AVAILABLE} with {@code reason},
 * {@code state} and {@code openPositions}.
 */
public class BotDeletionRefused extends RuntimeException {

    private final transient DeletionRefusal refusal;

    public BotDeletionRefused(DeletionRefusal refusal) {
        super("The deletion of the bot was refused: " + refusal.reason(), null, false, false);
        this.refusal = Objects.requireNonNull(refusal, "refusal");
    }

    public DeletionRefusal refusal() {
        return refusal;
    }
}
