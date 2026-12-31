package com.memetrade.identity.api;

/**
 * The standing of an account could not be known: the database failed, the wait for the lock was too long, or the account
 * does not exist or is out of use (261229-cadastro-usuario U4, SD-1). It is an exception, so no caller takes it for a
 * "may": who buys does not buy. The message never names the account.
 */
public class AccountStandingUnavailable extends RuntimeException {

    public AccountStandingUnavailable(String message) {
        super(message);
    }

    public AccountStandingUnavailable(String message, Throwable cause) {
        super(message, cause);
    }
}
