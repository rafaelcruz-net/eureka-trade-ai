package com.memetrade.waitlist.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdentityAdministration;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.waitlist.api.WaitlistRequests;
import com.memetrade.waitlist.domain.WaitlistAdministration;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261221-site-comercial U3: wires what the administrator does with a request, in the API process only. It exists whether
 * the public route is on or off (BR1.1), so it is apart from {@link WaitlistConfig}, which is about that route.
 */
@Configuration(proxyBeanMethods = false)
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistAdministrationConfig {

    @Bean
    public WaitlistAdministration waitlistAdministration(
            WaitlistRequests requests,
            IdentityAdministration identity,
            IdempotencyGuard idempotency,
            AuditEventPublisher audit,
            TransactionTemplate transactions,
            ObjectMapper json,
            Clock clock) {
        return new WaitlistAdministration(
                requests, identity, idempotency, audit, transactions, json, clock, CorrelationId::current);
    }
}
