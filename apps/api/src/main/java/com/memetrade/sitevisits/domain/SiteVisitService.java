package com.memetrade.sitevisits.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Counts one opening of the page (BR1.1, SD-5). Every visit of a day writes the same row, so at most
 * {@value #MAX_WRITES} writes happen at the same time: a flood waits here, before it takes a connection, and never holds
 * the pool of the api. The day is read after the wait, so a visit that waited over midnight belongs to the new day.
 */
public class SiteVisitService {

    public static final int MAX_WRITES = 5;
    public static final Duration MAX_WAIT = Duration.ofSeconds(2);

    private final SiteVisitStore store;
    private final Clock clock;
    private final Duration maxWait;
    private final Semaphore slots = new Semaphore(MAX_WRITES, true);

    public SiteVisitService(SiteVisitStore store, Clock clock) {
        this(store, clock, MAX_WAIT);
    }

    SiteVisitService(SiteVisitStore store, Clock clock, Duration maxWait) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.maxWait = Objects.requireNonNull(maxWait, "maxWait");
    }

    /** @throws SiteVisitStorageException when there was no slot in time or the database did not count it */
    public void count() {
        if (!takeSlot()) {
            throw new SiteVisitStorageException(null);
        }
        try {
            store.addOne(LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC));
        } finally {
            slots.release();
        }
    }

    private boolean takeSlot() {
        try {
            return slots.tryAcquire(maxWait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException stopping) {
            // The process is stopping: the visit is lost, like any other failure, and the interruption is kept.
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
