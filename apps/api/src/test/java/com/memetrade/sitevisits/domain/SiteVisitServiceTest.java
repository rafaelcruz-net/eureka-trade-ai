package com.memetrade.sitevisits.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** 261221-site-comercial U6, Step 4 (BR1.1; SD-5, PD-1): the day of a visit and the slots of the writes, without a database. */
class SiteVisitServiceTest {

    private final MutableClock clock = new MutableClock();
    private final HoldingStore store = new HoldingStore();
    private final ExecutorService pool = Executors.newCachedThreadPool();

    @AfterEach
    void stop() {
        store.open.countDown();
        pool.shutdownNow();
    }

    @Test
    void theDayIsTheUtcDayOfTheClock() {
        store.open.countDown();
        SiteVisitService service = new SiteVisitService(store, clock);

        clock.set(Instant.parse("2027-01-10T23:59:59.999Z"));
        service.count();
        clock.set(Instant.parse("2027-01-11T00:00:00Z"));
        service.count();

        assertThat(store.days).containsExactly(LocalDate.parse("2027-01-10"), LocalDate.parse("2027-01-11"));
    }

    @Test
    void theSixthSimultaneousWriteFailsWithoutReachingTheStore() throws Exception {
        SiteVisitService service = new SiteVisitService(store, clock, Duration.ofMillis(50));
        List<Future<?>> writes = fillEverySlot(service);

        assertThatThrownBy(service::count)
                .isInstanceOfSatisfying(SiteVisitStorageException.class, failure -> assertThat(failure.sqlState())
                        .isEqualTo(SiteVisitStorageException.UNKNOWN_STATE));
        assertThat(store.days).hasSize(SiteVisitService.MAX_WRITES);

        store.open.countDown();
        for (Future<?> write : writes) {
            write.get(10, TimeUnit.SECONDS);
        }
        service.count();
        assertThat(store.days).hasSize(SiteVisitService.MAX_WRITES + 1);
    }

    /** PD-1: the clock is read after the slot. */
    @Test
    void aVisitThatWaitedOverMidnightBelongsToTheNewDay() throws Exception {
        clock.set(Instant.parse("2027-01-10T23:59:59Z"));
        SiteVisitService service = new SiteVisitService(store, clock, Duration.ofSeconds(30));
        fillEverySlot(service);
        Thread waiting = new Thread(service::count);
        waiting.start();
        waitUntilParked(waiting);

        clock.set(Instant.parse("2027-01-11T00:00:01Z"));
        store.open.countDown();
        waiting.join(10_000);

        assertThat(store.days).hasSize(SiteVisitService.MAX_WRITES + 1);
        assertThat(store.days.getLast()).isEqualTo(LocalDate.parse("2027-01-11"));
    }

    @Test
    void aFailureOfTheStoreReachesTheCallerAndGivesTheSlotBack() {
        store.open.countDown();
        store.failure = new SiteVisitStorageException("57014");
        SiteVisitService service = new SiteVisitService(store, clock, Duration.ofMillis(50));

        for (int call = 0; call < SiteVisitService.MAX_WRITES * 2; call++) {
            assertThatThrownBy(service::count).isSameAs(store.failure);
        }
    }

    private List<Future<?>> fillEverySlot(SiteVisitService service) throws InterruptedException {
        List<Future<?>> writes = new CopyOnWriteArrayList<>();
        for (int write = 0; write < SiteVisitService.MAX_WRITES; write++) {
            writes.add(pool.submit(service::count));
        }
        assertThat(store.inside.await(10, TimeUnit.SECONDS)).isTrue();
        return writes;
    }

    private static void waitUntilParked(Thread thread) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (thread.getState() != Thread.State.TIMED_WAITING) {
            assertThat(System.nanoTime()).as("the visit waits for a slot").isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    /** Keeps every write inside until the latch opens. */
    private static final class HoldingStore implements SiteVisitStore {
        private final List<LocalDate> days = new CopyOnWriteArrayList<>();
        private final CountDownLatch inside = new CountDownLatch(SiteVisitService.MAX_WRITES);
        private final CountDownLatch open = new CountDownLatch(1);
        private RuntimeException failure;

        @Override
        public void addOne(LocalDate utcDay) {
            days.add(utcDay);
            inside.countDown();
            try {
                assertThat(open.await(30, TimeUnit.SECONDS)).isTrue();
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
            }
            if (failure != null) {
                throw failure;
            }
        }
    }
}
