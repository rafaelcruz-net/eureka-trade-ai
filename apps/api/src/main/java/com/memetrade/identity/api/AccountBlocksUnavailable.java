package com.memetrade.identity.api;

/**
 * The database refused, or did not answer, a command of the block of an account (261229-cadastro-usuario U7, SD-5). It
 * carries only the SQLState: neither the message nor the cause, because PostgreSQL puts the whole row, with the reason,
 * in them.
 */
public class AccountBlocksUnavailable extends RuntimeException {

    /** @param sqlState the state given by the database; {@code null} when it gave none */
    public AccountBlocksUnavailable(String sqlState) {
        super("The storage of the blocks failed (SQLState " + (sqlState == null ? "none" : sqlState) + ")");
    }
}
