package com.memetrade.sitevisits.api;

import java.time.LocalDate;
import java.util.List;

/** How many visits were counted per UTC day (C10, BR1.6); no personal data. Requires the transaction of the caller. */
public interface SiteVisitDailyTotals {

    /**
     * One item per day that had a visit, in order of day; a day without one does not appear.
     *
     * @throws com.memetrade.shared.error.ApiException {@code VALIDATION_FAILED} when {@code fromUtc} is after
     *     {@code toUtcInclusive}
     */
    List<DailyCount> visits(LocalDate fromUtc, LocalDate toUtcInclusive);
}
