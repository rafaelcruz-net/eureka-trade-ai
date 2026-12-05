package com.memetrade.administration.application;

/**
 * 261201-bot-delete-discovery U5 (BR2.2, NFR10.2): the bots that use the default filter could not be counted. Nothing
 * is written; the route answers {@code 503 AFFECTED_COUNT_UNAVAILABLE} and the screen offers to try again.
 */
public class AffectedCountUnavailable extends RuntimeException {

    public AffectedCountUnavailable(Throwable cause) {
        super("The bots that use the default filter could not be counted", cause);
    }
}
