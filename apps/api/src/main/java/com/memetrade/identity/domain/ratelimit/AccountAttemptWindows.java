package com.memetrade.identity.domain.ratelimit;

import java.time.Clock;

/**
 * Registrations tried by one account in the last hour, accepted or refused, the age included (261229-cadastro-usuario
 * U4, BR1.5): nobody uses an account to test many CPFs. The change of the own data (U6) uses this same counter.
 */
public class AccountAttemptWindows extends HourlyAttemptWindows {

    public static final int LIMIT = 5;

    public AccountAttemptWindows(Clock clock) {
        super(LIMIT, clock);
    }
}
