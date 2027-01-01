package com.memetrade.administration.domain;

/**
 * The database refused, or did not answer, a command of the reasons. It carries only the SQLState: neither the message
 * nor the cause, because PostgreSQL puts the whole row in them (261229-cadastro-usuario U6, SD-8).
 */
public class ActionReasonStorageException extends RuntimeException {

    /** @param sqlState the state given by the database; {@code null} when it gave none */
    public ActionReasonStorageException(String sqlState) {
        super("The storage of the reasons failed (SQLState " + (sqlState == null ? "none" : sqlState) + ")");
    }
}
