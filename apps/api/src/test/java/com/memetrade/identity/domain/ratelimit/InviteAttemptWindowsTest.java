package com.memetrade.identity.domain.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 261229-cadastro-usuario U1, Step 9, written before the code (BR4.4; NFR6.2, NFR6.6): 5 creations per hour per invite. */
class InviteAttemptWindowsTest {

    private final MutableClock clock = new MutableClock();
    private final InviteAttemptWindows windows = new InviteAttemptWindows(5, clock);
    private final UUID invite = UUID.randomUUID();

    @Test
    void theFifthAttemptPassesAndTheSixthLearnsHowLongToWait() {
        for (int attempt = 1; attempt <= 5; attempt++) {
            assertThat(windows.acquire(invite)).as("attempt %d", attempt).isEmpty();
            clock.advance(Duration.ofMinutes(5));
        }

        assertThat(windows.acquire(invite)).contains(Duration.ofMinutes(35));
        // The refused attempt did not count, so the one made after the wait passes.
        clock.advance(Duration.ofMinutes(35));
        assertThat(windows.acquire(invite)).isEmpty();
        assertThat(windows.acquire(invite)).contains(Duration.ofMinutes(5));
    }

    @Test
    void eachInvitationHasItsOwnWindow() {
        for (int attempt = 0; attempt < 6; attempt++) {
            windows.acquire(invite);
        }

        assertThat(windows.acquire(invite)).isPresent();
        assertThat(windows.acquire(UUID.randomUUID())).isEmpty();
    }

    @Test
    void theExpiredWindowsAreDropped() {
        windows.acquire(invite);
        clock.advance(Duration.ofMinutes(30));
        windows.acquire(UUID.randomUUID());
        assertThat(windows.trackedInvites()).isEqualTo(2);

        clock.advance(Duration.ofMinutes(30));
        windows.evictExpired();
        assertThat(windows.trackedInvites()).isEqualTo(1);

        clock.advance(Duration.ofMinutes(30));
        windows.evictExpired();
        assertThat(windows.trackedInvites()).isZero();
    }

    @Test
    void atMostTenThousandInvitationsAreKeptAndTheOldestLeavesFirst() {
        for (int attempt = 0; attempt < 5; attempt++) {
            windows.acquire(invite);
        }
        for (int other = 1; other < 10_000; other++) {
            windows.acquire(new UUID(0, other));
        }
        assertThat(windows.trackedInvites()).isEqualTo(10_000);
        assertThat(windows.acquire(invite)).as("still kept").isPresent();

        windows.acquire(new UUID(1, 1));

        assertThat(windows.trackedInvites()).isEqualTo(10_000);
        assertThat(windows.acquire(invite)).as("the oldest one left").isEmpty();
    }

    @Test
    void theLimitMustBePositive() {
        assertThatThrownBy(() -> new InviteAttemptWindows(0, clock)).isInstanceOf(IllegalArgumentException.class);
    }
}
