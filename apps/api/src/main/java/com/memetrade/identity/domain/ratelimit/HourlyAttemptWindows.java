package com.memetrade.identity.domain.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Attempts made with one identifier in the last hour, a sliding window only in the memory of the api
 * (261229-cadastro-usuario NFR6.2, NFR6.1 of the U4). A refused attempt does not count.
 *
 * <p>At most {@value #MAX_TRACKED} identifiers are kept (NFR6.6, NFR7.10 of the U4): the next one takes the place of
 * the one whose last attempt is the oldest. The map keeps that order, so the eviction looks only at its beginning.
 */
public abstract class HourlyAttemptWindows {

    public static final Duration WINDOW = Duration.ofHours(1);
    public static final int MAX_TRACKED = 10_000;

    private final int limit;
    private final Clock clock;
    private final Map<UUID, Deque<Instant>> attempts = new LinkedHashMap<>();

    protected HourlyAttemptWindows(int limit, Clock clock) {
        if (limit < 1) {
            throw new IllegalArgumentException("The limit of attempts in an hour must be positive");
        }
        this.limit = limit;
        this.clock = clock;
    }

    /** Counts one attempt, or returns how long to wait when the identifier already used its limit. */
    public synchronized Optional<Duration> acquire(UUID id) {
        Instant now = clock.instant();
        Deque<Instant> window = attempts.get(id);
        if (window == null) {
            window = new ArrayDeque<>();
        } else {
            dropExpired(window, now);
            if (window.size() >= limit) {
                return Optional.of(Duration.between(now, window.peekFirst().plus(WINDOW)));
            }
            attempts.remove(id);
        }
        if (attempts.size() >= MAX_TRACKED) {
            Iterator<UUID> oldest = attempts.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        window.addLast(now);
        attempts.put(id, window);
        return Optional.empty();
    }

    public synchronized void evictExpired() {
        Instant limitOfWindow = clock.instant().minus(WINDOW);
        Iterator<Deque<Instant>> oldestFirst = attempts.values().iterator();
        while (oldestFirst.hasNext() && !oldestFirst.next().peekLast().isAfter(limitOfWindow)) {
            oldestFirst.remove();
        }
    }

    /** Number of identifiers kept, for tests of the bound and of the eviction. */
    public synchronized int tracked() {
        return attempts.size();
    }

    /** Forgets every attempt (used between integration tests that share the process). */
    public synchronized void clear() {
        attempts.clear();
    }

    private static void dropExpired(Deque<Instant> window, Instant now) {
        Instant limitOfWindow = now.minus(WINDOW);
        while (!window.isEmpty() && !window.peekFirst().isAfter(limitOfWindow)) {
            window.removeFirst();
        }
    }
}
