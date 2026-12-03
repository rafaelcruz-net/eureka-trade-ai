package com.memetrade.bots.application;

/**
 * 261201-bot-delete-discovery U1 (BR4.3, NFR5.10): the selection of a bot was not written. {@link Reason#STATE} is
 * {@code 409 BOT_STATE_FORBIDS_EDIT} (ACTIVE, CLOSING_PENDING, or a DRAFT that is edited through the wizard);
 * {@link Reason#CONFLICT} is {@code 409 BOT_CONFLICT} (the version of the bot is not the one expected). Nothing is
 * written and no event is sent.
 */
public class SelectionEditRefused extends RuntimeException {

    public enum Reason {
        STATE,
        CONFLICT
    }

    private final Reason reason;

    public SelectionEditRefused(Reason reason, String message) {
        super(message, null, false, false);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
