package com.memetrade.sitevisits.infra;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** 261221-site-comercial U6, Step 4 (BR2.1): the limit of the count with the real application.yml. */
class SiteVisitsPropertiesTest {

    private final ApplicationContextRunner api = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Start.class);

    @ParameterizedTest
    @ValueSource(strings = {"", "test", "production"})
    void theLimitIsSixtyInEveryProfile(String profile) {
        api.withPropertyValues("spring.profiles.active=" + profile)
                .run(context -> assertThat(context.getBean(SiteVisitsProperties.class))
                        .isEqualTo(new SiteVisitsProperties(60))
                        .isEqualTo(SiteVisitsProperties.defaults()));
    }

    /** PD-4: only the load profile raises the limit, for one host to send the visits of 20 people. */
    @Test
    void theLoadProfileRaisesTheLimit() {
        api.withPropertyValues("spring.profiles.active=test,loadtest")
                .run(context -> assertThat(context.getBean(SiteVisitsProperties.class))
                        .isEqualTo(new SiteVisitsProperties(100_000)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "100001"})
    void aLimitOutOfRangeStopsTheStartNamingTheField(String limit) {
        api.withPropertyValues("memetrade.site-visits.ip-limit-per-minute=" + limit)
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining("memetrade.site-visits.ip-limit-per-minute"));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SiteVisitsProperties.class)
    static class Start {}
}
