package com.memetrade.sitevisits.infra;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the count of visits ({@code memetrade.site-visits}, BR2.1). A value out of its range stops the start with
 * the name of the field.
 *
 * @param ipLimitPerMinute calls of one origin in a minute (60; raised only by the loadtest profile)
 */
@ConfigurationProperties(prefix = "memetrade.site-visits")
public record SiteVisitsProperties(Integer ipLimitPerMinute) {

    public static final int DEFAULT_IP_LIMIT_PER_MINUTE = 60;

    /** Upper bound of the limit, like the other limiters. */
    public static final int MAX_IP_LIMIT_PER_MINUTE = 100_000;

    public SiteVisitsProperties {
        ipLimitPerMinute = ipLimitPerMinute == null ? DEFAULT_IP_LIMIT_PER_MINUTE : ipLimitPerMinute;
        if (ipLimitPerMinute < 1 || ipLimitPerMinute > MAX_IP_LIMIT_PER_MINUTE) {
            throw new IllegalArgumentException(
                    "memetrade.site-visits.ip-limit-per-minute must be between 1 and " + MAX_IP_LIMIT_PER_MINUTE);
        }
    }

    public static SiteVisitsProperties defaults() {
        return new SiteVisitsProperties(null);
    }
}
