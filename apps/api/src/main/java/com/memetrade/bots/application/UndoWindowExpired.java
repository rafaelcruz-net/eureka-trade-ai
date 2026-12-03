package com.memetrade.bots.application;

import java.time.Instant;
import java.util.Objects;

/**
 * 261201-bot-delete-discovery U2 (BR3.1): the undo arrived after the deadline recorded in the mark; the mark stays for
 * good, nothing was written and the refusal was handed to the limited audit ({@code BOT_UNDO_REFUSED}). The web layer
 * answers {@code 409 UNDO_WINDOW_EXPIRED}.
 */
public class UndoWindowExpired extends RuntimeException {

    private final Instant undoDeadline;

    public UndoWindowExpired(Instant undoDeadline) {
        super("The undo window of the deletion has passed", null, false, false);
        this.undoDeadline = Objects.requireNonNull(undoDeadline, "undoDeadline");
    }

    public Instant undoDeadline() {
        return undoDeadline;
    }
}
