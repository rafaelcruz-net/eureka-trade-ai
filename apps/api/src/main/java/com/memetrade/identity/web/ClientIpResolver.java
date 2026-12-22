package com.memetrade.identity.web;

import com.memetrade.identity.domain.ratelimit.InternalNetworks;
import com.memetrade.identity.infra.IdentityProperties;
import com.memetrade.shared.web.ClientOrigin;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Source IP of every per-IP limit (login, invitation lookup, legal documents): the ONLY place that reads the
 * X-Forwarded-For header (261201-mainnet-beta-launch U1, SP-07, NFR3.5).
 *
 * <p>{@code TRUSTED_PROXIES} holds IP literals or CIDR ranges (IPv4 and IPv6, never a host name; NFR3.1). When the
 * direct peer is outside the ranges the header is never read and the direct peer is the client. Otherwise the header
 * is walked from right to left and the first hop outside the ranges is the client (NFR3.2). When every hop is inside
 * the ranges (internal traffic only), the leftmost hop is returned and a warning is logged without the header value.
 * An invalid entry stops the api at start-up with a message naming {@code TRUSTED_PROXIES} (NFR3.3). Locally the list
 * is empty, so the header is always ignored.
 */
@Component
@com.memetrade.shared.config.ProcessRole(com.memetrade.shared.config.ProcessRole.Kind.API)
public class ClientIpResolver implements ClientOrigin {

    /** The setting named when an entry of the trusted proxies is invalid. */
    public static final String TRUSTED_PROXIES_SETTING = "TRUSTED_PROXIES";

    static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";

    private static final Logger log = LoggerFactory.getLogger(ClientIpResolver.class);

    private final InternalNetworks trustedProxies;

    @Autowired
    public ClientIpResolver(IdentityProperties properties) {
        this(properties.trustedProxies());
    }

    /**
     * @throws IllegalArgumentException naming {@code TRUSTED_PROXIES} when an entry is not an IP literal or CIDR range
     */
    public ClientIpResolver(List<String> trustedProxies) {
        this.trustedProxies = InternalNetworks.parse(TRUSTED_PROXIES_SETTING, trustedProxies);
    }

    @Override
    public String resolve(HttpServletRequest request) {
        String direct = request.getRemoteAddr();
        if (!trustedProxies.contains(direct)) {
            return direct;
        }
        String forwarded = request.getHeader(FORWARDED_FOR_HEADER);
        if (forwarded == null || forwarded.isBlank()) {
            return direct;
        }
        String[] hops = forwarded.split(",");
        String leftmostTrusted = null;
        for (int i = hops.length - 1; i >= 0; i--) {
            String hop = hops[i].strip();
            if (hop.isEmpty()) {
                continue;
            }
            if (!trustedProxies.contains(hop)) {
                return hop;
            }
            leftmostTrusted = hop;
        }
        if (leftmostTrusted == null) {
            return direct;
        }
        // Never the header value in the log: only how many hops it had.
        log.warn("Every forwarded hop is a trusted proxy; using the leftmost hop as the client. hops={}", hops.length);
        return leftmostTrusted;
    }
}
