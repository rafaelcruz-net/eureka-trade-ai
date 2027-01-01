package com.memetrade.identity.domain.registration;

import com.memetrade.identity.api.RegistrationUnavailable;

/**
 * The database refused, or did not answer, a command of the registration. It carries only the SQLState: neither the
 * message nor the cause of the database, because both may hold a value of the person (261229-cadastro-usuario SD-6).
 */
public class RegistrationStorageException extends RegistrationUnavailable {

    private static final String UNKNOWN_STATE = "none";

    /** @param sqlState the state given by the database; {@code null} when it gave none */
    public RegistrationStorageException(String sqlState) {
        super("The registration storage failed (SQLState " + (sqlState == null ? UNKNOWN_STATE : sqlState) + ")");
    }
}
