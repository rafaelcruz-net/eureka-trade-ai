package com.memetrade.identity.web;

import com.memetrade.identity.infra.RegistrationProperties;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.OriginWindows;
import java.time.Clock;
import org.springframework.stereotype.Component;

/**
 * Checks of a registration asked by one origin in the last minute (261229-cadastro-usuario BR4.3), with windows of its
 * own; the rules of the window and of the address are in {@link OriginWindows}.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationCheckIpLimiter extends OriginWindows {

    public RegistrationCheckIpLimiter(RegistrationProperties properties, Clock clock) {
        super(properties.checkRateLimitPerMinute(), clock);
    }
}
