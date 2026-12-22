package com.memetrade.waitlist.infra;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.waitlist.domain.WaitlistService;
import com.memetrade.waitlist.domain.WaitlistStore;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Wires the request for an invite in the API process only, and refuses an unsafe origin in production (SD-3). */
@Configuration(proxyBeanMethods = false)
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistConfig {

    public WaitlistConfig(WaitlistProperties properties, Environment environment) {
        properties.requireHttpsWhenEnabled(environment.acceptsProfiles(Profiles.of("production")));
    }

    @Bean
    public WaitlistService waitlistService(WaitlistStore store, WaitlistProperties properties, Clock clock) {
        return new WaitlistService(store, properties.retention(), clock);
    }
}
