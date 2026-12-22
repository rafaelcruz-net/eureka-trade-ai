package com.memetrade.waitlist.domain;

import java.time.Instant;

/** Storage port of the waitlist. Every method runs in its own short transaction (PD-1, PD-3). */
public interface WaitlistStore {

    /**
     * Keeps the request when its e-mail has none, or when the one it has was made at or before {@code expiredAt} (then
     * the new request takes its place), and adds one to the total of the UTC day; both or nothing. A valid request of
     * the same e-mail stays as it is and nothing is added.
     *
     * @return true when the request was kept
     * @throws WaitlistStorageException when the database refuses or does not answer in time
     */
    boolean save(InviteRequest request, Instant expiredAt);

    /**
     * Deletes at most {@code limit} requests made at or before {@code expiredAt}, the oldest first, and skips a request
     * that another transaction holds.
     *
     * @return how many were deleted
     * @throws WaitlistStorageException when the database refuses or does not answer in time
     */
    int deleteExpired(Instant expiredAt, int limit);
}
