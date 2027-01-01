package com.memetrade.identity.api;

/**
 * The storage of the registrations refused, or did not answer (261229-cadastro-usuario U6). Another module that asks for
 * a registration recognises the failure by this type; the message has only the state given by the database.
 */
public abstract class RegistrationUnavailable extends RuntimeException {

    protected RegistrationUnavailable(String message) {
        super(message);
    }
}
