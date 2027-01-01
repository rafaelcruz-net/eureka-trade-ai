package com.memetrade.privacy.domain.request;

/**
 * The database refused, or did not answer, the write of a request. It carries only the SQLState: neither the message nor
 * the cause, because PostgreSQL puts the whole row in them, with the copy of the data of the person
 * (261229-cadastro-usuario U6, SD-8).
 */
public class DataRequestStorageException extends RuntimeException {

    /** @param sqlState the state given by the database; {@code null} when it gave none */
    public DataRequestStorageException(String sqlState) {
        super("The storage of the data requests failed (SQLState " + (sqlState == null ? "none" : sqlState) + ")");
    }
}
