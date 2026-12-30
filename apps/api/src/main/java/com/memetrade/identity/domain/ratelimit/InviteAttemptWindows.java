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
 * Account creations tried with one invitation in the last hour (261229-cadastro-usuario BR4.4, NFR6.2): a sliding
 * window, only in the memory of the api. It counts the attempts that reach the check of the CPF, accepted or refused,
 * so nobody uses an invitation to test many CPFs. A refused attempt does not count.
 *
 * <p>At most {@value #MAX_INVITES} invitations are kept (NFR6.6): the next one takes the place of the invitation whose
 * last attempt is the oldest. The map keeps that order, so the eviction looks only at its beginning.
 */
public class InviteAttemptWindows {

    public static final Duration WINDOW = Duration.ofHours(1);
    public static final int MAX_INVITES = 10_000;

    private final int limit;
    private final Clock clock;
    private final Map<UUID, Deque<Instant>> attempts = new LinkedHashMap<>();

    public InviteAttemptWindows(int limit, Clock clock) {
        if (limit < 1) {
            throw new IllegalArgumentException("The limit of attempts of an invitation must be positive");
        }
        this.limit = limit;
        this.clock = clock;
    }

    /** Counts one attempt, or returns how long to wait when the invitation already used its limit. */
    public synchronized Optional<Duration> acquire(UUID inviteId) {
        Instant now = clock.instant();
        Deque<Instant> window = attempts.get(inviteId);
        if (window == null) {
            window = new ArrayDeque<>();
        } else {
            dropExpired(window, now);
            if (window.size() >= limit) {
                return Optional.of(Duration.between(now, window.peekFirst().plus(WINDOW)));
            }
            attempts.remove(inviteId);
        }
        if (attempts.size() >= MAX_INVITES) {
            Iterator<UUID> oldest = attempts.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        window.addLast(now);
        attempts.put(inviteId, window);
        return Optional.empty();
    }

    public synchronized void evictExpired() {
        Instant limitOfWindow = clock.instant().minus(WINDOW);
        Iterator<Deque<Instant>> oldestFirst = attempts.values().iterator();
        while (oldestFirst.hasNext() && !oldestFirst.next().peekLast().isAfter(limitOfWindow)) {
            oldestFirst.remove();
        }
    }

    /** Number of invitations kept, for tests of the bound and of the eviction. */
    public synchronized int trackedInvites() {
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
