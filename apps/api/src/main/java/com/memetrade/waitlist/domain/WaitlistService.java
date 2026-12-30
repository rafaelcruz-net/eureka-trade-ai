package com.memetrade.waitlist.domain;

import com.memetrade.shared.email.EmailAddress;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Keeps a request for an invite (F3, BR1.3 to BR1.6). It never tells whether the e-mail was already in the list: the
 * answer of the route is the same in both cases (BR1.5, SD-6).
 */
public class WaitlistService {

    private final WaitlistStore store;
    private final Duration retention;
    private final Clock clock;

    public WaitlistService(WaitlistStore store, Duration retention, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.retention = Objects.requireNonNull(retention, "retention");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (retention.isNegative() || retention.isZero()) {
            throw new IllegalArgumentException("The retention of the waitlist must be positive");
        }
    }

    /** @throws WaitlistStorageException when nothing could be kept */
    public void request(EmailAddress email) {
        Instant now = clock.instant();
        store.save(new InviteRequest(UUID.randomUUID(), email, now), now.minus(retention));
    }
}
