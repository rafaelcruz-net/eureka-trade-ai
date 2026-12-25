package com.memetrade.waitlist.web;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.OriginWindows;
import com.memetrade.waitlist.infra.WaitlistProperties;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Attempts of one origin at the request for an invite in the last minute (BR2.2, BR2.4, SD-2), with windows of its own;
 * the rules of the window and of the address are in {@link OriginWindows}.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistIpLimiter extends OriginWindows {

    @Autowired
    public WaitlistIpLimiter(WaitlistProperties properties, Clock clock) {
        this(properties.ipLimitPerMinute(), clock);
    }

    WaitlistIpLimiter(int limit, Clock clock) {
        super(limit, clock);
    }
}
