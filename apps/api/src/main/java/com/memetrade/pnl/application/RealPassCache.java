package com.memetrade.pnl.application;

import com.memetrade.pnl.infra.PnlRealProperties;
import com.memetrade.shared.jdbc.ReadDeadlineExceeded;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 261121-paper-real-unico U2, loop-back 2 (decision F8): the passes of the REAL P&L kept in memory, one per person, keyed
 * by tenant AND person (never anything else), reused only with the same version of the data and inside {@code ttl}. A
 * version that changed forgets the pass; an unknown version (null) never keeps nor reuses. The least recently used
 * person leaves first when the people pass {@code max-people} or the events kept pass {@code max-events}; a pass alone
 * above {@code max-events} is not kept. A {@code LinkedHashMap} in access order under this object's lock: no library,
 * and a reader never sees a pass half kept.
 *
 * <p>Each outcome is counted in {@code pnl.real.pass.reuse} (HIT, MISS, STALE, EXPIRED, EVICTED, JOINED, LATE, REFRESH)
 * and the
 * events kept
 * are the gauge {@code pnl.real.pass.cache.events}.
 */
final class RealPassCache<T> {

    private record Key(UUID tenantId, UUID userId) {}

    private record Kept<T>(Object version, T pass, long events, Instant keptAt) {}

    private final int maxPeople;
    private final long maxEvents;
    private final Duration ttl;
    private final Clock clock;
    private final PnlRealMetrics metrics;
    private final LinkedHashMap<Key, Kept<T>> kept = new LinkedHashMap<>(16, 0.75f, true);
    private long events;
    private final Map<FlightKey, CompletableFuture<Optional<T>>> flights = new HashMap<>();

    RealPassCache(PnlRealProperties.PassCache limits, Clock clock, PnlRealMetrics metrics) {
        this.maxPeople = limits.maxPeople();
        this.maxEvents = limits.maxEvents();
        this.ttl = limits.ttl();
        this.clock = Objects.requireNonNull(clock, "clock");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    /** The pass of the person when it was kept with {@code version} less than {@code ttl} ago. */
    synchronized Optional<T> reuse(UUID tenantId, UUID userId, Object version) {
        return reuse(tenantId, userId, version, null);
    }

    /**
     * As {@link #reuse(UUID, UUID, Object)}; with a {@code refresh} (after the load of c5b3a66, founder decision), a pass
     * past {@code ttl} whose version is still {@code version} is reused (counted REFRESH, valid one more {@code ttl})
     * and {@code refresh} runs once to make it again off the read.
     */
    synchronized Optional<T> reuse(UUID tenantId, UUID userId, Object version, Runnable refresh) {
        Key key = new Key(tenantId, userId);
        Kept<T> found = kept.get(key);
        if (found == null || version == null) {
            metrics.passReuse(PnlRealMetrics.Reuse.MISS);
            return Optional.empty();
        }
        boolean expired = !clock.instant().isBefore(found.keptAt().plus(ttl));
        if (expired && refresh != null && found.version().equals(version)) {
            kept.put(key, new Kept<>(found.version(), found.pass(), found.events(), clock.instant()));
            metrics.passReuse(PnlRealMetrics.Reuse.REFRESH);
            refresh.run();
            return Optional.of(found.pass());
        }
        // With a refresh, an expired pass of another version is STALE (below), like a valid one.
        if (expired && refresh == null) {
            remove(key);
            metrics.passReuse(PnlRealMetrics.Reuse.EXPIRED);
            return Optional.empty();
        }
        if (!found.version().equals(version)) {
            remove(key);
            metrics.passReuse(PnlRealMetrics.Reuse.STALE);
            return Optional.empty();
        }
        metrics.passReuse(PnlRealMetrics.Reuse.HIT);
        return Optional.of(found.pass());
    }

    /** Keeps the pass of the person made with {@code version}, in place of the one it had. */
    synchronized void keep(UUID tenantId, UUID userId, Object version, T pass, long events) {
        if (version == null || maxPeople == 0 || events > maxEvents) {
            return;
        }
        Key key = new Key(tenantId, userId);
        remove(key);
        kept.put(key, new Kept<>(version, Objects.requireNonNull(pass, "pass"), events, clock.instant()));
        this.events += events;
        Iterator<Map.Entry<Key, Kept<T>>> oldest = kept.entrySet().iterator();
        while ((kept.size() > maxPeople || this.events > maxEvents) && oldest.hasNext()) {
            Map.Entry<Key, Kept<T>> entry = oldest.next();
            if (entry.getKey().equals(key)) {
                continue;
            }
            this.events -= entry.getValue().events();
            oldest.remove();
            metrics.passReuse(PnlRealMetrics.Reuse.EVICTED);
        }
        metrics.passCacheEvents(this.events);
    }

    /**
     * Single flight (after the load of 5f18a57): the first read of the person without a pass for {@code version} leads
     * and makes it; the reads that arrive while it flies join it (counted JOINED) and wait for it instead of making
     * their own. An unknown version (null) always flies alone.
     */
    synchronized Flight<T> flight(UUID tenantId, UUID userId, Object version) {
        if (version == null) {
            return new Flight<>(true, new CompletableFuture<>(), () -> {}, this::late);
        }
        FlightKey key = new FlightKey(new Key(tenantId, userId), version);
        CompletableFuture<Optional<T>> flying = flights.get(key);
        if (flying != null) {
            metrics.passReuse(PnlRealMetrics.Reuse.JOINED);
            return new Flight<>(false, flying, () -> {}, this::late);
        }
        CompletableFuture<Optional<T>> made = new CompletableFuture<>();
        flights.put(key, made);
        return new Flight<>(true, made, () -> land(key, made), this::late);
    }

    private void late() {
        metrics.passReuse(PnlRealMetrics.Reuse.LATE);
    }

    private synchronized void land(FlightKey key, CompletableFuture<Optional<T>> made) {
        flights.remove(key, made);
    }

    private record FlightKey(Key person, Object version) {}

    /**
     * The pass being made for one person and version. It ends with {@link #land} (the pass, or empty for a pass that
     * stopped on a bot outside the person's), {@link #fail} (the failure of the pass, which every read waiting gets) or
     * {@link #crash} (no pass for this version: each read makes its own).
     */
    static final class Flight<T> {

        private final boolean leader;
        private final CompletableFuture<Optional<T>> made;
        private final Runnable over;
        private final Runnable late;

        private Flight(boolean leader, CompletableFuture<Optional<T>> made, Runnable over, Runnable late) {
            this.leader = leader;
            this.made = made;
            this.over = over;
            this.late = late;
        }

        boolean leader() {
            return leader;
        }

        void land(Optional<T> pass) {
            over.run();
            made.complete(pass);
        }

        void crash() {
            over.run();
            made.completeExceptionally(new MakeYourOwn());
        }

        /** After the load of 0a3e933: the pass failed; every read waiting for it fails with {@code failure}. */
        void fail(RuntimeException failure) {
            over.run();
            made.completeExceptionally(Objects.requireNonNull(failure, "failure"));
        }

        /**
         * Waits for the pass of the leader at most {@code wait}.
         *
         * @return the pass, or empty when there is none for this version (make your own)
         * @throws ReadDeadlineExceeded when the wait passes {@code wait} (counted LATE; the pass goes on)
         * @throws RuntimeException the failure of the pass, when it failed
         */
        Optional<Optional<T>> await(Duration wait) {
            try {
                return Optional.of(made.get(Math.max(0, wait.toNanos()), TimeUnit.NANOSECONDS));
            } catch (TimeoutException waited) {
                late.run();
                throw new ReadDeadlineExceeded(wait);
            } catch (ExecutionException failed) {
                if (failed.getCause() instanceof RuntimeException failure && !(failure instanceof MakeYourOwn)) {
                    throw failure;
                }
                return Optional.empty();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new ReadDeadlineExceeded(wait);
            }
        }
    }

    /** The end of a flight without a pass for its version: each read makes its own. */
    private static final class MakeYourOwn extends RuntimeException {
        private static final long serialVersionUID = 1L;

        MakeYourOwn() {
            super("no pass for this version", null, false, false);
        }
    }

    /** Forgets the pass of the person (a mismatch read from it). */
    synchronized void forget(UUID tenantId, UUID userId) {
        remove(new Key(tenantId, userId));
    }

    synchronized int people() {
        return kept.size();
    }

    synchronized long events() {
        return events;
    }

    private void remove(Key key) {
        Kept<T> removed = kept.remove(key);
        if (removed != null) {
            events -= removed.events();
            metrics.passCacheEvents(events);
        }
    }
}
