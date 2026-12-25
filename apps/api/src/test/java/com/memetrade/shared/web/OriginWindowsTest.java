package com.memetrade.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * 261221-site-comercial U6, Step 2 (NFR4.1, NFR4.2, NFR4.6, SD-2, CD-3): the windows common to the public routes of the
 * site, with the limit of the visits. The reading of the address and the slide are also in WaitlistIpLimiterTest.
 */
class OriginWindowsTest {

    private static final int LIMIT = 60;

    private final MutableClock clock = new MutableClock();
    private final OriginWindows windows = new OriginWindows(LIMIT, clock);

    @Test
    void theSixtyFirstAttemptWaitsForTheOldestAndIsAcceptedAfterThat() {
        useAll(windows, "203.0.113.7");
        clock.advance(Duration.ofSeconds(20));

        assertThat(windows.acquire("203.0.113.7")).contains(Duration.ofSeconds(40));

        clock.advance(Duration.ofSeconds(40));
        assertThat(windows.acquire("203.0.113.7")).isEmpty();
    }

    /** The first bound of CD-3: refused attempts add nothing, so an origin never keeps more than its limit. */
    @Test
    void anOriginKeepsAtMostItsLimitHoweverManyTimesItTries() {
        useAll(windows, "203.0.113.7");
        for (int refused = 0; refused < 500; refused++) {
            assertThat(windows.acquire("203.0.113.7")).contains(OriginWindows.WINDOW);
        }

        clock.advance(OriginWindows.WINDOW);

        // Had any refusal been kept, fewer than the limit would pass now.
        useAll(windows, "203.0.113.7");
    }

    /** The second bound of CD-3. */
    @Test
    void atMostTenThousandOriginsAreKept() {
        for (int i = 0; i < OriginWindows.MAX_ORIGINS + 250; i++) {
            assertThat(windows.acquire("10." + (i >> 16) + "." + ((i >> 8) & 255) + "." + (i & 255)))
                    .isEmpty();
        }

        assertThat(OriginWindows.MAX_ORIGINS).isEqualTo(10_000);
        assertThat(windows.trackedOrigins()).isEqualTo(OriginWindows.MAX_ORIGINS);
    }

    @Test
    void twoInstancesNeverSpendTheLimitOfEachOther() {
        OriginWindows other = new OriginWindows(5, clock);
        useAll(windows, "203.0.113.7");
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(other.acquire("203.0.113.7")).isEmpty();
        }

        assertThat(windows.acquire("203.0.113.7")).isPresent();
        assertThat(other.acquire("203.0.113.7")).isPresent();
        windows.clear();
        assertThat(windows.trackedOrigins()).isZero();
        assertThat(other.trackedOrigins()).isEqualTo(1);
    }

    private static void useAll(OriginWindows windows, String address) {
        for (int attempt = 0; attempt < LIMIT; attempt++) {
            assertThat(windows.acquire(address)).as("attempt %d", attempt + 1).isEmpty();
        }
    }
}
