package com.memetrade.pnl.infra;

import com.memetrade.shared.retention.RetentionAnchor;
import com.memetrade.shared.retention.RetentionEnforcerDeclaration;
import com.memetrade.shared.retention.RetentionTerm;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * J7 (BR2.17); 261211-canvas-charts U1 (BR3.1, BR4.3; ADR-004; NFR13.3): the purge of the hourly snapshots of the P&L
 * PAPER ({@code pnlSnapshotPurge}) declares the period it applies, 31 days from the hour of the snapshot, the same
 * constant the hourly pass uses. The pass runs in the worker; the declaration exists in both processes (no
 * {@code @ProcessRole}), so the api context, where the retention table is served, has it too. The retention catalog
 * declares it inside the GUARD row PAPER_HISTORY.
 */
@Configuration(proxyBeanMethods = false)
public class PnlRetentionDeclarationConfig {

    @Bean
    public RetentionEnforcerDeclaration pnlSnapshotPurgeDeclaration() {
        return RetentionEnforcerDeclaration.of(
                PaperPnlHistoryPass.PURGE_ID, RetentionTerm.of(PaperPnlHistoryPass.RETENTION), RetentionAnchor.CREATED);
    }
}
