package com.memetrade.sitevisits.web;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.OriginWindows;
import com.memetrade.sitevisits.infra.SiteVisitsProperties;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Calls of one origin to the count of visits in the last minute (BR2.1, SD-2), with windows of its own: opening the page
 * never spends the limit of the request for an invite.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class VisitIpLimiter extends OriginWindows {

    @Autowired
    public VisitIpLimiter(SiteVisitsProperties properties, Clock clock) {
        this(properties.ipLimitPerMinute(), clock);
    }

    VisitIpLimiter(int limit, Clock clock) {
        super(limit, clock);
    }
}
