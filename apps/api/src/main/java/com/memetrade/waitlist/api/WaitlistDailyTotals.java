package com.memetrade.waitlist.api;

import java.time.LocalDate;
import java.util.List;

/** How many new requests arrived per UTC day (C5, BR3.7); no personal data. Requires the transaction of the caller. */
public interface WaitlistDailyTotals {

    /**
     * One item per day that had a new request, in order of day; a day without one does not appear.
     *
     * @throws com.memetrade.shared.error.ApiException {@code VALIDATION_FAILED} when {@code fromUtc} is after
     *     {@code toUtcInclusive}
     */
    List<DailyCount> newRequests(LocalDate fromUtc, LocalDate toUtcInclusive);
}
