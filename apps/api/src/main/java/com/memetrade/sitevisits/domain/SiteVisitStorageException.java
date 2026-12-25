package com.memetrade.sitevisits.domain;

/** A visit could not be counted. It carries only the SQLState, never the message nor the cause of the database (SD-4). */
public class SiteVisitStorageException extends RuntimeException {

    /** The state used when the failure has none (no connection, no free slot, transaction timeout). */
    public static final String UNKNOWN_STATE = "none";

    private final String sqlState;

    public SiteVisitStorageException(String sqlState) {
        super("The visit could not be counted (SQLState " + (sqlState == null ? UNKNOWN_STATE : sqlState) + ")");
        this.sqlState = sqlState == null ? UNKNOWN_STATE : sqlState;
    }

    public String sqlState() {
        return sqlState;
    }
}
