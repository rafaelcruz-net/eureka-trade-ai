package com.memetrade.bots.application;

/**
 * 261201-bot-delete-discovery U4 (rules.md BR2.1; NFR4.3): the REAL positions of the bot could not be read within the
 * budget, for a close request or a deletion; {@code 503 POSITIONS_UNAVAILABLE} and nothing was written ("tentar de
 * novo"). Never "no position".
 */
public class PositionsUnavailable extends RuntimeException {

    public PositionsUnavailable(String reason) {
        super("The REAL positions of the bot could not be read: " + reason);
    }
}
