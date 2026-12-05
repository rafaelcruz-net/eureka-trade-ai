package com.memetrade.administration.infra;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U5 (BR3.2, NFR3.8; security-design.md SD-4, observability-design.md OB-2): the event
 * {@code DEFAULT_FILTER_VERSION_REFUSED} of a refused version of the default filter, written in its OWN transaction
 * ({@code REQUIRES_NEW}) after the creation rolled back, outside the idempotency key, in the pattern of the audit of a
 * refused REAL creation. Exactly one event per refusal (only an administrator reaches the route). When the event cannot
 * be written the refusal keeps its 4xx (it wrote nothing) and the failure becomes one ERROR line with the code; the
 * correlation id is already in the MDC.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class FilterRefusalAudit {

    private static final Logger log = LoggerFactory.getLogger(FilterRefusalAudit.class);

    public static final String TARGET = "default-filter";

    private final AuditEventPublisher publisher;
    private final Clock clock;
    private final TransactionTemplate ownTransaction;

    public FilterRefusalAudit(AuditEventPublisher publisher, Clock clock, PlatformTransactionManager transactions) {
        this.publisher = publisher;
        this.clock = clock;
        this.ownTransaction = new TransactionTemplate(transactions);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * @param code the machine code of the refusal
     * @param baseVersion the base version sent, when the body had one
     * @param currentVersion the version in force
     */
    public void refused(Principal administrator, String code, Optional<Integer> baseVersion, int currentVersion) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("code", code);
        details.put("baseVersion", baseVersion.map(String::valueOf).orElse("NONE"));
        details.put("currentVersion", Integer.toString(currentVersion));
        try {
            ownTransaction.executeWithoutResult(status -> publisher.publish(AuditEventCommand.admin(
                    administrator.userId(),
                    AuditActions.DEFAULT_FILTER_VERSION_REFUSED,
                    TARGET,
                    CorrelationId.current(),
                    clock.instant(),
                    details)));
        } catch (RuntimeException unwritten) {
            log.error(
                    "Default filter refusal audit failed: code={}, failure={}",
                    code,
                    unwritten.getClass().getSimpleName());
        }
    }
}
