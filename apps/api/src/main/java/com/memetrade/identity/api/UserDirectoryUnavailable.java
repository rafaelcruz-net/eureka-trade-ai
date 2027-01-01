package com.memetrade.identity.api;

/**
 * The accounts could not be read (261229-cadastro-usuario U6, SD-8). It carries only the SQLState: neither the message
 * nor the cause of the database, because both may show the term of the search.
 */
public class UserDirectoryUnavailable extends RuntimeException {

    /** @param sqlState the state given by the database; {@code null} when it gave none */
    public UserDirectoryUnavailable(String sqlState) {
        super("The accounts could not be read (SQLState " + (sqlState == null ? "none" : sqlState) + ")");
    }
}
