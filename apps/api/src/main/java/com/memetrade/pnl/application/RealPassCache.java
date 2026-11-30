package com.memetrade.pnl.application;

import com.memetrade.pnl.infra.PnlRealProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * 261121-paper-real-unico U2, loop-back 2 (decision F8): the passes of the REAL P&L kept in memory, one per person, keyed
 * by tenant AND person (never anything else), reused only with the same version of the data and inside {@code ttl}. A
 * version that changed forgets the pass; an unknown version (null) never keeps nor reuses. The least recently used
 * person leaves first when the people pass {@code max-people} or the events kept pass {@code max-events}; a pass alone
 * above {@code max-events} is not kept. A {@code LinkedHashMap} in access order under this object's lock: no library,
 * and a reader never sees a pass half kept.
 *
 * <p>Each outcome is counted in {@code pnl.real.pass.reuse} (HIT, MISS, STALE, EXPIRED, EVICTED) and the events kept
 * are the gauge {@code pnl.real.pass.cache.events}.
 */
final class RealPassCache<T> {

    private record Key(UUID tenantId, UUID userId) {}

    private record Kept<T>(Object version, T pass, long events, Instant keptAt) {}

    private final int maxPeople;
    private final long maxEvents;
    private final java.time.Duration ttl;
    private final Clock clock;
    private final PnlRealMetrics metrics;
    private final LinkedHashMap<Key, Kept<T>> kept = new LinkedHashMap<>(16, 0.75f, true);
    private long events;

    RealPassCache(PnlRealProperties.PassCache limits, Clock clock, PnlRealMetrics metrics) {
        this.maxPeople = limits.maxPeople();
        this.maxEvents = limits.maxEvents();
        this.ttl = limits.ttl();
        this.clock = Objects.requireNonNull(clock, "clock");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    /** The pass of the person when it was kept with {@code version} less than {@code ttl} ago. */
    synchronized Optional<T> reuse(UUID tenantId, UUID userId, Object version) {
        Key key = new Key(tenantId, userId);
        Kept<T> found = kept.get(key);
        if (found == null || version == null) {
            metrics.passReuse(PnlRealMetrics.Reuse.MISS);
            return Optional.empty();
        }
        if (!clock.instant().isBefore(found.keptAt().plus(ttl))) {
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
