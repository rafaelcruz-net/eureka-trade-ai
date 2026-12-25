package com.memetrade.sitevisits.domain;

import java.time.LocalDate;

/** Storage port of the visits. */
public interface SiteVisitStore {

    /**
     * Adds one to the total of the UTC day, in one command and in its own short transaction (PD-1).
     *
     * @throws SiteVisitStorageException when the database refuses or does not answer in time
     */
    void addOne(LocalDate utcDay);
}
