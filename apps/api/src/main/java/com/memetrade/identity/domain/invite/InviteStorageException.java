package com.memetrade.identity.domain.invite;

/**
 * The database refused a command on the invitations. It carries only the SQLState: neither the message nor the cause of
 * the database, because both may quote the whole row, with the e-mail of a person (261229-cadastro-usuario U2 SD-5).
 */
public class InviteStorageException extends RuntimeException {

    /** The state used when the failure has none (no connection, transaction timeout). */
    public static final String UNKNOWN_STATE = "none";

    private final String sqlState;

    public InviteStorageException(String sqlState) {
        super("The invitation storage failed (SQLState " + (sqlState == null ? UNKNOWN_STATE : sqlState) + ")");
        this.sqlState = sqlState == null ? UNKNOWN_STATE : sqlState;
    }

    public String sqlState() {
        return sqlState;
    }
}
