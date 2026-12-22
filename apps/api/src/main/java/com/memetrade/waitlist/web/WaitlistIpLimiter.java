package com.memetrade.waitlist.web;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.ExpiringWindows;
import com.memetrade.waitlist.infra.WaitlistProperties;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Attempts of one origin at the request for an invite in the last minute (BR2.2, BR2.4, SD-2): a sliding window, only
 * in the memory of the process. A refused attempt does not count. An IPv6 counts by its /64 block and an IPv6 that
 * carries an IPv4 counts as that IPv4; no network is exempt.
 *
 * <p>At most {@value #MAX_ORIGINS} origins are kept: the next one takes the place of the origin whose last attempt is
 * the oldest. The map keeps the origins in the order of their last attempt, so both that and the eviction of the
 * expired ones look only at its beginning.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistIpLimiter implements ExpiringWindows {

    static final Duration WINDOW = Duration.ofMinutes(1);
    static final int MAX_ORIGINS = 10_000;

    /** Every text that is not an address shares one window: a forged value never buys a new one. */
    private static final String UNREADABLE = "unreadable";

    private static final Pattern IPV4 = Pattern.compile("(\\d{1,3}\\.){3}\\d{1,3}");
    private static final Pattern IPV6 = Pattern.compile("[0-9a-fA-F.]*:[0-9a-fA-F:.]*");
    private static final int IPV6_BLOCK_BYTES = 8;

    private final int limit;
    private final Clock clock;
    private final Map<String, Deque<Instant>> attempts = new LinkedHashMap<>();

    @Autowired
    public WaitlistIpLimiter(WaitlistProperties properties, Clock clock) {
        this(properties.ipLimitPerMinute(), clock);
    }

    WaitlistIpLimiter(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    /** Counts one attempt, or returns how long to wait when the origin already used its limit. */
    public synchronized Optional<Duration> acquire(String address) {
        Instant now = clock.instant();
        String origin = origin(address);
        Deque<Instant> window = attempts.get(origin);
        if (window == null) {
            window = new ArrayDeque<>();
        } else {
            dropExpired(window, now);
            if (window.size() >= limit) {
                return Optional.of(Duration.between(now, window.peekFirst().plus(WINDOW)));
            }
            attempts.remove(origin);
        }
        if (attempts.size() >= MAX_ORIGINS) {
            Iterator<String> oldest = attempts.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        window.addLast(now);
        attempts.put(origin, window);
        return Optional.empty();
    }

    @Override
    public synchronized void evictExpired() {
        Instant limitOfWindow = clock.instant().minus(WINDOW);
        Iterator<Deque<Instant>> oldestFirst = attempts.values().iterator();
        while (oldestFirst.hasNext() && !oldestFirst.next().peekLast().isAfter(limitOfWindow)) {
            oldestFirst.remove();
        }
    }

    /** Number of origins kept, for tests of the bound and of the eviction. */
    public synchronized int trackedOrigins() {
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

    static String origin(String address) {
        if (address == null) {
            return UNREADABLE;
        }
        String literal = address.split("%", 2)[0];
        if (!IPV4.matcher(literal).matches() && !IPV6.matcher(literal).matches()) {
            // Only a literal goes to InetAddress, so a name is never looked up on the network.
            return UNREADABLE;
        }
        try {
            // An IPv4 inside an IPv6 (::ffff:a.b.c.d) comes back as the IPv4.
            InetAddress parsed = InetAddress.getByName(literal);
            if (parsed instanceof Inet6Address) {
                return HexFormat.of().formatHex(parsed.getAddress(), 0, IPV6_BLOCK_BYTES) + "/64";
            }
            return parsed.getHostAddress();
        } catch (UnknownHostException notAnAddress) {
            return UNREADABLE;
        }
    }
}
