package com.memetrade.waitlist.infra;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the request for an invite ({@code memetrade.waitlist}, BR2.1, NFR3.4, NFR4.6, NFR5.3, SD-3). A value out
 * of its range stops the start with the name of the field.
 *
 * @param enabled the switch of the route, off by default ({@code MEMETRADE_WAITLIST_ENABLED})
 * @param siteOrigin the only origin the route accepts ({@code SITE_ORIGIN}): https with an exact host, or http only on
 *     {@code localhost} or {@code 127.0.0.1}
 * @param ipLimitPerMinute attempts of one origin in a minute (5; raised only by the loadtest profile)
 * @param retention age at which a request expires (90 days; 1 to 90 days). The write, the list, the purge and the
 *     retention declaration read this one value (SD-7)
 * @param purgeInterval time between two rounds of the purge (1 hour; never more)
 */
@ConfigurationProperties(prefix = "memetrade.waitlist")
public record WaitlistProperties(
        Boolean enabled, String siteOrigin, Integer ipLimitPerMinute, Duration retention, Duration purgeInterval) {

    public static final String DEFAULT_SITE_ORIGIN = "http://localhost:3002";
    public static final int DEFAULT_IP_LIMIT_PER_MINUTE = 5;

    /** Upper bound of the limit, like the other limiters. */
    public static final int MAX_IP_LIMIT_PER_MINUTE = 100_000;

    public static final Duration MAX_RETENTION = Duration.ofDays(90);
    public static final Duration MAX_PURGE_INTERVAL = Duration.ofHours(1);

    private static final Duration MIN_RETENTION = Duration.ofDays(1);
    private static final Set<String> LOCAL_HOSTS = Set.of("localhost", "127.0.0.1");

    public WaitlistProperties {
        enabled = enabled != null && enabled;
        siteOrigin = siteOrigin == null ? DEFAULT_SITE_ORIGIN : siteOrigin;
        ipLimitPerMinute = ipLimitPerMinute == null ? DEFAULT_IP_LIMIT_PER_MINUTE : ipLimitPerMinute;
        retention = retention == null ? MAX_RETENTION : retention;
        purgeInterval = purgeInterval == null ? MAX_PURGE_INTERVAL : purgeInterval;
        if (!isAcceptedOrigin(siteOrigin)) {
            throw new IllegalArgumentException("memetrade.waitlist.site-origin (SITE_ORIGIN) must be one https origin"
                    + " without path or wildcard, or http only on localhost or 127.0.0.1");
        }
        if (ipLimitPerMinute < 1 || ipLimitPerMinute > MAX_IP_LIMIT_PER_MINUTE) {
            throw new IllegalArgumentException(
                    "memetrade.waitlist.ip-limit-per-minute must be between 1 and " + MAX_IP_LIMIT_PER_MINUTE);
        }
        if (retention.compareTo(MIN_RETENTION) < 0 || retention.compareTo(MAX_RETENTION) > 0) {
            throw new IllegalArgumentException("memetrade.waitlist.retention must be between 1 and 90 days");
        }
        if (purgeInterval.isNegative() || purgeInterval.isZero() || purgeInterval.compareTo(MAX_PURGE_INTERVAL) > 0) {
            throw new IllegalArgumentException("memetrade.waitlist.purge-interval must be positive and at most 1 hour");
        }
    }

    public static WaitlistProperties defaults() {
        return new WaitlistProperties(null, null, null, null, null);
    }

    /** SD-3: with the route on, production accepts only an https site. */
    void requireHttpsWhenEnabled(boolean production) {
        if (enabled && production && !siteOrigin.startsWith("https://")) {
            throw new IllegalArgumentException("memetrade.waitlist.site-origin (SITE_ORIGIN) must be an https origin in"
                    + " production while memetrade.waitlist.enabled is true");
        }
    }

    private static boolean isAcceptedOrigin(String origin) {
        URI uri;
        try {
            uri = new URI(origin);
        } catch (URISyntaxException malformed) {
            return false;
        }
        String host = uri.getHost();
        // The browser sends the origin in lower case; the comparison with what it sends is exact.
        if (host == null || !origin.equals(origin.toLowerCase(Locale.ROOT))) {
            return false;
        }
        String exact = uri.getScheme() + "://" + host + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        if (!origin.equals(exact)) {
            return false;
        }
        return switch (uri.getScheme()) {
            case "https" -> true;
            case "http" -> LOCAL_HOSTS.contains(host);
            default -> false;
        };
    }
}
