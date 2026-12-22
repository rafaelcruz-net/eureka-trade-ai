package com.memetrade.waitlist.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** 261221-site-comercial U1, Step 11 (BR2.2, BR2.4, SD-2): five attempts per origin in one sliding minute. */
class WaitlistIpLimiterTest {

    private final MutableClock clock = new MutableClock();
    private final WaitlistIpLimiter limiter = new WaitlistIpLimiter(5, clock);

    @Test
    void fiveAreAcceptedAndTheSixthWaitsForTheOldestToLeaveTheMinute() {
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(limiter.acquire("203.0.113.7"))
                    .as("attempt %d", attempt + 1)
                    .isEmpty();
            clock.advance(Duration.ofSeconds(10));
        }

        assertThat(limiter.acquire("203.0.113.7")).contains(Duration.ofSeconds(10));
        assertThat(limiter.acquire("203.0.113.8")).as("another origin").isEmpty();
    }

    @Test
    void aRefusedAttemptDoesNotCountAndTheWindowSlides() {
        useAll("203.0.113.7");
        clock.advance(Duration.ofSeconds(59));
        assertThat(limiter.acquire("203.0.113.7")).contains(Duration.ofSeconds(1));

        clock.advance(Duration.ofSeconds(1));

        // Had the refusal counted, only four of these would pass.
        useAll("203.0.113.7");
        assertThat(limiter.acquire("203.0.113.7")).contains(Duration.ofMinutes(1));
    }

    @Test
    void anIpv6CountsByItsBlockOf64() {
        for (int host = 1; host <= 5; host++) {
            assertThat(limiter.acquire("2001:db8:1:2::" + host)).isEmpty();
        }

        assertThat(limiter.acquire("2001:db8:1:2:ffff:ffff:ffff:ffff")).isPresent();
        assertThat(limiter.acquire("2001:db8:1:3::1")).as("the next block").isEmpty();
    }

    @Test
    void anIpv4InsideAnIpv6CountsAsTheIpv4() {
        useAll("203.0.113.7");

        assertThat(limiter.acquire("::ffff:203.0.113.7")).isPresent();
        assertThat(limiter.acquire("::ffff:cb00:7107"))
                .as("the same in hexadecimal")
                .isPresent();
        assertThat(limiter.acquire("::ffff:203.0.113.8")).as("another IPv4").isEmpty();
    }

    @Test
    void textThatIsNotAnAddressSharesOneWindowAndIsNeverLookedUp() {
        for (String text : new String[] {"unknown", "example.com", "999.1.1.1", "", "zz::1"}) {
            assertThat(limiter.acquire(text)).as(text).isEmpty();
        }

        assertThat(limiter.acquire(null)).isPresent();
        assertThat(limiter.acquire("another-name")).isPresent();
        assertThat(limiter.trackedOrigins()).isEqualTo(1);
    }

    @Test
    void theZoneOfALocalAddressDoesNotChangeTheOrigin() {
        assertThat(WaitlistIpLimiter.origin("fe80::1%eth0")).isEqualTo(WaitlistIpLimiter.origin("fe80::2"));
    }

    @Test
    void tenThousandOriginsAreKeptAndTheOneWithTheOldestLastAttemptLeavesFirst() {
        useAll("198.51.100.1");
        clock.advance(Duration.ofMillis(1));
        useAll("198.51.100.2");
        for (int i = 0; i < WaitlistIpLimiter.MAX_ORIGINS - 2; i++) {
            limiter.acquire("10." + (i >> 16) + "." + ((i >> 8) & 255) + "." + (i & 255));
        }
        assertThat(limiter.trackedOrigins()).isEqualTo(WaitlistIpLimiter.MAX_ORIGINS);

        assertThat(limiter.acquire("203.0.113.7")).isEmpty();

        assertThat(limiter.trackedOrigins()).isEqualTo(WaitlistIpLimiter.MAX_ORIGINS);
        assertThat(limiter.acquire("198.51.100.2")).as("still limited").isPresent();
        assertThat(limiter.acquire("198.51.100.1")).as("forgotten").isEmpty();
    }

    @Test
    void theMinuteTaskDropsOnlyTheExpiredOrigins() {
        useAll("203.0.113.7");
        clock.advance(Duration.ofSeconds(30));
        useAll("203.0.113.8");
        clock.advance(Duration.ofSeconds(30));

        limiter.evictExpired();

        assertThat(limiter.trackedOrigins()).isEqualTo(1);
        assertThat(limiter.acquire("203.0.113.8")).isPresent();
        clock.advance(Duration.ofSeconds(30));
        limiter.evictExpired();
        assertThat(limiter.trackedOrigins()).isZero();
    }

    private void useAll(String address) {
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(limiter.acquire(address)).isEmpty();
        }
    }
}
