package com.memetrade.identity.domain.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.MutableClock;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261229-cadastro-usuario U4, Step 5, written before the code (BR1.5; NFR6.1, NFR7.10): the window of the invitation,
 * for the accounts. {@link InviteAttemptWindowsTest} keeps proving that the one of the invitation did not change.
 */
class AccountAttemptWindowsTest {

    private final MutableClock clock = new MutableClock();
    private final AccountAttemptWindows windows = new AccountAttemptWindows(clock);

    @Test
    void theSixthAttemptOfAnHourWaits() {
        UUID account = UUID.randomUUID();
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(windows.acquire(account)).isEmpty();
        }

        assertThat(windows.acquire(account)).contains(Duration.ofHours(1));

        clock.advance(Duration.ofHours(1));
        assertThat(windows.acquire(account)).isEmpty();
    }

    @Test
    void theAccountTenThousandAndOneTakesThePlaceOfTheOldest() {
        UUID oldest = UUID.randomUUID();
        for (int attempt = 0; attempt < 5; attempt++) {
            windows.acquire(oldest);
        }
        for (int other = 1; other < 10_000; other++) {
            windows.acquire(new UUID(0, other));
        }
        assertThat(windows.acquire(oldest)).as("still kept").isPresent();

        windows.acquire(new UUID(1, 1));

        assertThat(windows.tracked()).isEqualTo(10_000);
        assertThat(windows.acquire(oldest)).as("the oldest one left").isEmpty();
    }
}
