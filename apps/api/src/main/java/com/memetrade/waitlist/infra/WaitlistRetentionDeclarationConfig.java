package com.memetrade.waitlist.infra;

import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionEnforcerDeclaration;
import com.memetrade.shared.retention.RetentionTerm;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * J7 (BR3.4, C9): the purge of the requests for an invite ({@link WaitlistPurgeJob}) declares the period it applies, read
 * from the same setting ({@code memetrade.waitlist.retention}), from the moment of the request. Both processes declare
 * it, like the other purges, whichever of them runs the purge.
 */
@Configuration(proxyBeanMethods = false)
public class WaitlistRetentionDeclarationConfig {

    /** Id of the purge in the retention catalog; the name of its lock is another one. */
    public static final String PURGE_ID = "waitlist-request-purge";

    @Bean
    public RetentionEnforcerDeclaration waitlistRequestPurgeDeclaration(WaitlistProperties properties) {
        return RetentionEnforcerDeclaration.of(
                PURGE_ID, RetentionTerm.of(properties.retention()), RetentionAnchor.CREATED);
    }
}
