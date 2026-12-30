package com.memetrade.identity.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.ratelimit.InviteAttemptWindows;
import com.memetrade.identity.infra.RateLimitConfig;
import com.memetrade.identity.infra.RegistrationProperties;
import com.memetrade.shared.web.ExpiringWindows;
import com.memetrade.testsupport.MutableClock;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * 261229-cadastro-usuario U1, Step 9, written before the code (BR4.3, BR4.4; NFR6.1, NFR6.2, NFR6.6): the limits that
 * hold when nobody configures one, and the cleaning by the task that already runs every minute.
 */
class RegistrationLimitsTest {

    private static final MutableClock CLOCK = new MutableClock();

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RegistrationProperties.class)
    static class Settings {}

    private final ApplicationContextRunner api = new ApplicationContextRunner()
            .withUserConfiguration(
                    Settings.class, RegistrationCheckIpLimiter.class, RateLimitConfig.RegistrationLimits.class)
            .withBean(Clock.class, () -> CLOCK);

    @Test
    void withoutConfigurationTenChecksPerMinuteAndFiveCreationsPerHour() {
        api.run(context -> {
            RegistrationCheckIpLimiter checks = context.getBean(RegistrationCheckIpLimiter.class);
            for (int i = 0; i < 10; i++) {
                assertThat(checks.acquire("192.0.2.1")).isEmpty();
            }
            assertThat(checks.acquire("192.0.2.1")).contains(Duration.ofMinutes(1));
            assertThat(checks.acquire("192.0.2.2")).isEmpty();

            InviteAttemptWindows attempts = context.getBean(InviteAttemptWindows.class);
            UUID invite = UUID.randomUUID();
            for (int i = 0; i < 5; i++) {
                assertThat(attempts.acquire(invite)).isEmpty();
            }
            assertThat(attempts.acquire(invite)).contains(Duration.ofHours(1));
        });
    }

    @Test
    void theLimitPerIpIsConfigurable() {
        api.withPropertyValues("memetrade.registration.check-rate-limit-per-minute=2")
                .run(context -> {
                    RegistrationCheckIpLimiter checks = context.getBean(RegistrationCheckIpLimiter.class);
                    checks.acquire("192.0.2.1");
                    checks.acquire("192.0.2.1");
                    assertThat(checks.acquire("192.0.2.1")).isPresent();
                });
    }

    /** NFR6.6: the task receives every {@link ExpiringWindows}, so both windows are cleaned without a new thread. */
    @Test
    void bothWindowsAreCleanedByTheCommonTask() {
        api.run(context -> {
            RegistrationCheckIpLimiter checks = context.getBean(RegistrationCheckIpLimiter.class);
            InviteAttemptWindows attempts = context.getBean(InviteAttemptWindows.class);
            checks.acquire("192.0.2.1");
            attempts.acquire(UUID.randomUUID());
            CLOCK.advance(Duration.ofHours(1));

            context.getBeansOfType(ExpiringWindows.class).values().forEach(ExpiringWindows::evictExpired);

            assertThat(checks.trackedOrigins()).isZero();
            assertThat(attempts.trackedInvites()).isZero();
        });
    }
}
