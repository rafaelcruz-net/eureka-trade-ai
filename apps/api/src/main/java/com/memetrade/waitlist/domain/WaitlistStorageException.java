package com.memetrade.waitlist.domain;

/**
 * The database refused, or did not answer, a command of the waitlist. It carries only the SQLState: neither the message
 * nor the cause of the database, because both may hold the e-mail of a person (SD-5, BR2.7).
 */
public class WaitlistStorageException extends RuntimeException {

    /** The state used when the failure has none (no connection, transaction timeout). */
    public static final String UNKNOWN_STATE = "none";

    private final String sqlState;

    public WaitlistStorageException(String sqlState) {
        super("The waitlist storage failed (SQLState " + (sqlState == null ? UNKNOWN_STATE : sqlState) + ")");
        this.sqlState = sqlState == null ? UNKNOWN_STATE : sqlState;
    }

    public String sqlState() {
        return sqlState;
    }
}
