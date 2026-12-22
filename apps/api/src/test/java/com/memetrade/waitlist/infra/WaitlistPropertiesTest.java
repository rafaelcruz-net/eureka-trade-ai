package com.memetrade.waitlist.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.waitlist.domain.WaitlistService;
import com.memetrade.waitlist.domain.WaitlistStore;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 261221-site-comercial U1, Step 9 (BR2.1; NFR3.4, NFR4.6, NFR5.3; SD-3): the settings of the route with the real
 * application.yml, without a profile, with test and with production, and each invalid value naming its field.
 */
class WaitlistPropertiesTest {

    private static final String HTTPS_SITE = "memetrade.waitlist.site-origin=https://memetrade.example";
    private static final String ON = "memetrade.waitlist.enabled=true";

    private final ApplicationContextRunner api = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Start.class, WaitlistConfig.class);

    @ParameterizedTest
    @ValueSource(strings = {"", "test", "production"})
    void theDefaultsStartInEveryProfileWithTheRouteOff(String profile) {
        api.withPropertyValues("spring.profiles.active=" + profile).run(context -> {
            assertThat(context).hasNotFailed().hasSingleBean(WaitlistService.class);
            assertThat(context.getBean(WaitlistProperties.class))
                    .isEqualTo(new WaitlistProperties(
                            false, "http://localhost:3002", 5, Duration.ofDays(90), Duration.ofHours(1)));
        });
    }

    @Test
    void theLoadtestProfileRaisesTheLimitAndPurgesEveryMinute() {
        api.withPropertyValues("spring.profiles.active=test,loadtest").run(context -> {
            WaitlistProperties properties = context.getBean(WaitlistProperties.class);
            assertThat(properties.ipLimitPerMinute()).isEqualTo(100_000);
            assertThat(properties.purgeInterval()).isEqualTo(Duration.ofMinutes(1));
            assertThat(properties.retention()).isEqualTo(Duration.ofDays(90));
            assertThat(properties.enabled()).isFalse();
        });
    }

    @Test
    void theRouteTurnedOnInProductionNeedsAnHttpsSite() {
        ApplicationContextRunner production = api.withPropertyValues("spring.profiles.active=production", ON);

        production.run(context -> assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("memetrade.waitlist.site-origin")
                .hasMessageContaining("https"));
        production.withPropertyValues(HTTPS_SITE).run(context -> assertThat(context)
                .hasNotFailed());
        api.withPropertyValues("spring.profiles.active=test", ON)
                .run(context -> assertThat(context).hasNotFailed());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://site.example",
                "https://www.site.example",
                "https://site.example:8443",
                "http://localhost:3002",
                "http://127.0.0.1:3002"
            })
    void anExactOriginIsAccepted(String origin) {
        assertThat(new WaitlistProperties(true, origin, null, null, null).siteOrigin())
                .isEqualTo(origin);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "''",
                "*",
                "https://*.site.example",
                "https://site.example/",
                "https://site.example/page",
                "https://site.example?x=1",
                "https://user@site.example",
                "https://Site.example",
                "http://site.example",
                "http://localhost.site.example",
                "ftp://site.example",
                "site.example",
                "null",
                "https://a.example,https://b.example"
            })
    void anyOtherOriginStopsTheStartNamingTheField(String origin) {
        assertStopsNaming("site-origin", origin);
    }

    @ParameterizedTest
    @CsvSource({
        "ip-limit-per-minute, 0",
        "ip-limit-per-minute, 100001",
        "retention, 23h",
        "retention, 91d",
        "purge-interval, 0s",
        "purge-interval, 61m"
    })
    void aValueOutOfRangeStopsTheStartNamingTheField(String field, String value) {
        assertStopsNaming(field, value);
    }

    private void assertStopsNaming(String field, String value) {
        api.withPropertyValues("memetrade.waitlist." + field + "=" + value).run(context -> assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("memetrade.waitlist." + field));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(WaitlistProperties.class)
    static class Start {
        @Bean
        WaitlistStore waitlistStore() {
            return Mockito.mock(WaitlistStore.class);
        }

        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }
}
