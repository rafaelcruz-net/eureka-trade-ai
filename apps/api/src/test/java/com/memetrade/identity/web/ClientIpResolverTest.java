package com.memetrade.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.identity.infra.IdentityProperties;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;

@Tag("u1")
class ClientIpResolverTest {

    /** The two public subnets of the balancer in the mainnet (NFR3.4). */
    private static final List<String> BALANCER_SUBNETS = List.of("10.40.0.0/24", "10.40.4.0/24");

    @Test
    void xForwardedForIsIgnoredWithoutTrustedProxies() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.7");
        request.addHeader("X-Forwarded-For", "1.2.3.4");

        assertThat(new ClientIpResolver(List.of()).resolve(request)).isEqualTo("203.0.113.7");
    }

    @Test
    void aTrustedProxyForwardsTheLastUntrustedHop() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.2");
        request.addHeader("X-Forwarded-For", "9.9.9.9, 198.51.100.4, 10.0.0.1");

        assertThat(new ClientIpResolver(List.of("10.0.0.1", "10.0.0.2")).resolve(request))
                .isEqualTo("198.51.100.4");
    }

    @Test
    void aTrustedProxyWithoutTheHeaderFallsBackToTheDirectPeer() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.2");

        assertThat(new ClientIpResolver(List.of("10.0.0.2")).resolve(request)).isEqualTo("10.0.0.2");
    }

    /** NFR3.1, NFR3.2: a balancer node anywhere in its /24 is trusted, and the client is the hop it appended. */
    @Test
    void aCidrRangeTrustsEveryBalancerNodeOfTheSubnet() {
        MockHttpServletRequest request = request("10.40.0.17", "203.0.113.7");

        assertThat(new ClientIpResolver(BALANCER_SUBNETS).resolve(request)).isEqualTo("203.0.113.7");
    }

    /** NFR3.2: a direct peer outside the ranges never makes the header be read. */
    @Test
    void aDirectPeerOutsideTheRangesNeverReadsTheHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public String getHeader(String name) {
                throw new AssertionError("the header must not be read for an untrusted direct peer: " + name);
            }
        };
        request.setRemoteAddr("10.40.1.17");

        assertThat(new ClientIpResolver(BALANCER_SUBNETS).resolve(request)).isEqualTo("10.40.1.17");
    }

    /** NFR3.2: a forged leftmost hop is never followed; the walk stops at the first hop outside the ranges. */
    @Test
    void mixedHopsStopAtTheFirstUntrustedHopFromTheRight() {
        MockHttpServletRequest request = request("10.40.4.9", "198.51.100.1, 203.0.113.7, 10.40.0.5");

        assertThat(new ClientIpResolver(BALANCER_SUBNETS).resolve(request)).isEqualTo("203.0.113.7");
    }

    @Test
    void ipv6RangesWorkOnThePeerAndOnTheHops() {
        MockHttpServletRequest request = request("fd00::1", "2001:db8::1, fd12::7");

        assertThat(new ClientIpResolver(List.of("fd00::/8")).resolve(request)).isEqualTo("2001:db8::1");
    }

    /** NFR3.2: only internal traffic gets here; the leftmost hop is returned and the warning never has the header. */
    @Test
    void everyHopTrustedReturnsTheLeftmostHopAndWarnsWithoutTheHeaderValue() {
        Logger logger = (Logger) LoggerFactory.getLogger(ClientIpResolver.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            MockHttpServletRequest request = request("10.40.0.2", "10.40.0.9, 10.40.4.5");

            assertThat(new ClientIpResolver(BALANCER_SUBNETS).resolve(request)).isEqualTo("10.40.0.9");
            assertThat(appender.list).hasSize(1);
            ILoggingEvent event = appender.list.get(0);
            assertThat(event.getLevel()).isEqualTo(Level.WARN);
            assertThat(event.getFormattedMessage())
                    .doesNotContain("10.40.0.9")
                    .doesNotContain("10.40.4.5")
                    .doesNotContain("10.40.0.2");
        } finally {
            logger.detachAppender(appender);
        }
    }

    /** NFR3.3: the start fails naming TRUSTED_PROXIES, not the variable of the legal documents. */
    @Test
    void anInvalidEntryStopsTheStartNamingTrustedProxies() {
        for (String invalid : List.of("10.40.0.0/33", "proxy.internal", "10.40.0.0/x")) {
            assertThatThrownBy(() -> new ClientIpResolver(properties(List.of("10.40.4.0/24", invalid))))
                    .as(invalid)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageStartingWith("TRUSTED_PROXIES ")
                    .hasMessageContaining(invalid)
                    .hasMessageNotContaining("MEMETRADE_LEGAL_RATE_LIMIT_INTERNAL_NETWORKS");
        }
    }

    @Test
    void theBoundPropertiesBuildTheResolver() {
        MockHttpServletRequest request = request("10.40.4.200", "203.0.113.7");

        assertThat(new ClientIpResolver(properties(List.of(" 10.40.0.0/24 ", "10.40.4.0/24"))).resolve(request))
                .isEqualTo("203.0.113.7");
    }

    private static MockHttpServletRequest request(String directPeer, String forwardedFor) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(directPeer);
        request.addHeader("X-Forwarded-For", forwardedFor);
        return request;
    }

    private static IdentityProperties properties(List<String> trustedProxies) {
        return new IdentityProperties(
                "key",
                URI.create("http://localhost:3000"),
                List.of(),
                "solana:mainnet",
                Duration.ofMinutes(5),
                Duration.ofMinutes(15),
                Duration.ofHours(8),
                Duration.ofHours(12),
                10,
                null,
                trustedProxies);
    }
}
