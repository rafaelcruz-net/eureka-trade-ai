package com.memetrade.sitevisits.infra;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.sitevisits.domain.SiteVisitService;
import com.memetrade.sitevisits.domain.SiteVisitStore;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the count of visits in the API process only. */
@Configuration(proxyBeanMethods = false)
@ProcessRole(ProcessRole.Kind.API)
public class SiteVisitsConfig {

    @Bean
    public SiteVisitService siteVisitService(SiteVisitStore store, Clock clock) {
        return new SiteVisitService(store, clock);
    }
}
