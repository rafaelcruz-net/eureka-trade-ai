package com.memetrade.waitlist.api;

import java.util.Optional;
import java.util.UUID;

/**
 * The requests for an invite, for the administrator routes (C5, BR3.3, BR3.6). Every method requires the transaction of
 * the caller and is refused without one. A request that completed its term is never returned, even before the purge.
 *
 * <p>The answers carry an e-mail, personal data: only a route that checked the ADMIN role may send them out, and they
 * never go to a log, a metric or an audit record.
 */
public interface WaitlistRequests {

    /**
     * One page, from the oldest request to the newest.
     *
     * @param cursor the {@code nextCursor} of the previous page, or empty for the first one
     * @param limit 1 to 100
     * @throws com.memetrade.shared.error.ApiException {@code VALIDATION_FAILED} on {@code limit} or {@code cursor}
     */
    WaitlistPageView list(Optional<String> cursor, int limit);

    Optional<WaitlistRequestView> find(UUID requestId);

    /**
     * Deletes the request when the transaction of the caller commits.
     *
     * @return false when the request no longer exists
     */
    boolean delete(UUID requestId);
}
