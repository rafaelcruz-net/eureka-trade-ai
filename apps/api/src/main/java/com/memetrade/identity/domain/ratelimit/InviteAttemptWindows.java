package com.memetrade.identity.domain.ratelimit;

import java.time.Clock;

/**
 * Account creations tried with one invitation in the last hour (261229-cadastro-usuario BR4.4, NFR6.2). It counts the
 * attempts that reach the check of the CPF, accepted or refused, so nobody uses an invitation to test many CPFs.
 */
public class InviteAttemptWindows extends HourlyAttemptWindows {

    public InviteAttemptWindows(int limit, Clock clock) {
        super(limit, clock);
    }

    /** Number of invitations kept, for tests of the bound and of the eviction. */
    public int trackedInvites() {
        return tracked();
    }
}
