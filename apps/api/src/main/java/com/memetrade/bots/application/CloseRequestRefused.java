package com.memetrade.bots.application;

import java.util.Objects;

/**
 * 261201-bot-delete-discovery U4 (rules.md BR1.1 to BR1.5; contract C4): a close request refused with {@code 409};
 * nothing was written, and the refusal was handed to the limited audit after the rollback (BR4.3).
 */
public class CloseRequestRefused extends RuntimeException {

    /** The machine code of the problem, one per rule. */
    public enum Reason {
        /** BR1.1: a PAPER bot, or a REAL bot that is not STOPPED. */
        BOT_STATE_FORBIDS_CLOSE,
        /** BR1.2: the REAL or the close requests are switched off; the way out is the withdrawal. */
        REAL_DISABLED,
        /** BR1.3: the bot already has an open request. */
        CLOSE_REQUEST_ALREADY_OPEN,
        /** BR1.5: the bot has an order in progress or a position being sold. */
        ORDER_IN_PROGRESS,
        /** BR1.5: the bot has no open position. */
        NO_OPEN_POSITIONS
    }

    private final Reason reason;
    private final String state;
    private final java.util.Optional<java.util.UUID> openRequestId;

    public CloseRequestRefused(Reason reason, String state) {
        this(reason, state, java.util.Optional.empty());
    }

    /**
     * @param openRequestId review iteration 1, finding 3: with {@code CLOSE_REQUEST_ALREADY_OPEN}, the request already
     *     open, which the problem names so the screen follows it
     */
    public CloseRequestRefused(Reason reason, String state, java.util.Optional<java.util.UUID> openRequestId) {
        super("The close request was refused: " + reason);
        this.reason = Objects.requireNonNull(reason, "reason");
        this.state = Objects.requireNonNull(state, "state");
        this.openRequestId = Objects.requireNonNull(openRequestId, "openRequestId");
    }

    /** The request already open ({@code CLOSE_REQUEST_ALREADY_OPEN} only). */
    public java.util.Optional<java.util.UUID> openRequestId() {
        return openRequestId;
    }

    public Reason reason() {
        return reason;
    }

    /** The state of the bot when it was refused (audit only). */
    public String state() {
        return state;
    }
}
