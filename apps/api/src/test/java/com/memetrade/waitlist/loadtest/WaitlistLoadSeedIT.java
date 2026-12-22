package com.memetrade.waitlist.loadtest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.waitlist.WaitlistTables;
import com.memetrade.waitlist.infra.WaitlistProperties;
import com.memetrade.waitlist.infra.WaitlistPurgeJob;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;

/**
 * 261221-site-comercial U1, Step 22 (BR6.6, PD-6): the seed of the load scenario {@code waitlist} on PostgreSQL. The
 * 1,200 requests that expire leave along the five minutes of the sends, not before and not after.
 */
class WaitlistLoadSeedIT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2027-03-01T12:00:00Z");
    private static final int SEED = 3_000;

    @Autowired
    private WaitlistPurgeJob purge;

    @BeforeEach
    void emptyListAtAKnownInstant() {
        WaitlistTables.clear();
        clock.set(NOW);
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void theExpiringRequestsLeaveAlongTheFiveMinutesOfTheSends() {
        seeder(SEED).onReady();

        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(SEED);
        assertThat(purge.runOnce().deleted()).as("at the seed").isZero();
        for (int minute = 1; minute <= 5; minute++) {
            clock.set(NOW.plus(Duration.ofMinutes(minute)));
            assertThat(purge.runOnce().deleted()).as("minute %d", minute).isBetween(239L, 241L);
        }
        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(SEED - WaitlistLoadSeed.EXPIRING);
        clock.set(NOW.plus(Duration.ofHours(1)));
        assertThat(purge.runOnce().deleted()).as("after the run").isZero();
    }

    @Test
    void aSecondStartDoesNotSeedTwice() {
        assertThat(seeder(SEED).seed()).isEqualTo(SEED);
        assertThat(seeder(SEED).seed()).isZero();
        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(SEED);
    }

    @Test
    void theDefaultSeedsNothingAndANegativeOneIsRefused() {
        assertThat(seeder(0).seed()).isZero();
        assertThat(WaitlistTables.requests(jdbc)).isZero();
        assertThatThrownBy(() -> seeder(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.loadtest.waitlist.seed");
    }

    /** It exists only with the loadtest profile, and scripts/load-test.sh waits for exactly the line it writes. */
    @Test
    void itBelongsToTheLoadtestProfileAndTheScriptWaitsForItsLine() throws Exception {
        assertThat(WaitlistLoadSeed.class.getAnnotation(Profile.class).value()).containsExactly("loadtest");
        assertThat(Files.readString(Path.of("..", "..", "scripts", "load-test.sh"), StandardCharsets.UTF_8))
                .contains(WaitlistLoadSeed.COMPLETED);
        assertThat(Files.readString(
                        Path.of("src", "main", "resources", "application-loadtest.yml"), StandardCharsets.UTF_8))
                .contains("seed: ${LOADTEST_WAITLIST_SEED:0}");
    }

    private WaitlistLoadSeed seeder(int seed) {
        return new WaitlistLoadSeed(jdbc, clock, WaitlistProperties.defaults(), seed);
    }
}
