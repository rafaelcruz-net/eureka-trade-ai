package com.memetrade.decision.infra;

import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionEnforcerDeclaration;
import com.memetrade.shared.retention.RetentionTerm;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * J7 (261201-bot-delete-discovery U1, BR2.5): the purge of the cycle selection records declares the period it applies,
 * 30 days from the cycle. The purge runs in the worker; the declaration exists in both processes (no
 * {@code @ProcessRole}), like {@code BotsRetentionDeclarationConfig}.
 */
@Configuration(proxyBeanMethods = false)
public class DecisionRetentionDeclarationConfig {

    @Bean
    public RetentionEnforcerDeclaration cycleSelectionPurgeDeclaration() {
        return RetentionEnforcerDeclaration.of(
                CycleSelectionPurgeJob.PURGE_ID,
                RetentionTerm.days(CycleSelectionPurgeJob.RETENTION_DAYS),
                RetentionAnchor.CREATED);
    }
}
