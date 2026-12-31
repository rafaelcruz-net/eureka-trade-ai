package com.memetrade.identity.api;

import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;

/**
 * The answer of a route that is closed for the standing of the account (261229-cadastro-usuario U4, C2, BR4.3), the
 * same in the gate of the routes and in the signature of a REAL buy.
 */
public final class AccountStandingProblems {

    private AccountStandingProblems() {}

    /** @throws IllegalArgumentException when the account is active, which closes nothing */
    public static ApiException closed(AccountStanding standing) {
        return switch (standing.state()) {
            case ACTIVE -> throw new IllegalArgumentException("An active account is not refused");
            case REGISTRATION_PENDING ->
                new ApiException(
                        ErrorCode.REGISTRATION_REQUIRED, "The registration must be completed before using this route.");
            // No path answers BLOCKED before the U7, which gives it a code of its own.
            case REGISTRATION_REFUSED, BLOCKED ->
                new ApiException(ErrorCode.REGISTRATION_REFUSED, "This route is not available for this account.");
        };
    }

    /** The standing could not be read; the reader already counted and logged the failure. */
    public static ApiException unreadable() {
        return new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable.");
    }
}
