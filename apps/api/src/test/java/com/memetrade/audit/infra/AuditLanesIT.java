package com.memetrade.audit.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.RateLimitedAuditPublisher;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.application.ReadRefusalAudit;
import com.memetrade.testsupport.AbstractU5IT;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261201-bot-delete-discovery U2, Step 8 (scalability-design.md NFR4.8): with the queues of the two refusal audits (the
 * refused reads of the P&L and the refusals of the deletion) full of real writes, the event of a mismatch of the P&L
 * REAL is still written within its deadline on the other connection of the pool {@code pnl-mismatch-audit}, and never
 * more than one write of the lane {@code REFUSAL} runs at the same time.
 */
class AuditLanesIT extends AbstractU5IT {

    @Autowired
    private MismatchAuditWriter writer;

    @Autowired
    private ReadRefusalAudit pnlRefusals;

    @Autowired
    private BotRefusalAuditExecutor deletionRefusals;

    @Test
    void theReconciliationIsWrittenWhileBothRefusalQueuesAreFull() {
        Principal person = newPerson();
        for (int i = 0; i < 16; i++) {
            pnlRefusals.tenantMismatch(newPerson(), "LINES", "NONE", List.of(UUID.randomUUID()));
        }
        for (int i = 0; i < 64; i++) {
            deletionRefusals.tenantMismatch(person, UUID.randomUUID(), BotRefusalAuditExecutor.NotFoundPath.BOT_DELETE);
        }

        for (int i = 0; i < 5; i++) {
            String fingerprint = (UUID.randomUUID().toString() + UUID.randomUUID())
                    .replace("-", "")
                    .substring(0, 64);
            AuditEventCommand mismatch = AuditEventCommand.person(
                    person.tenantId(),
                    person.userId(),
                    "REAL_PNL_RECONCILIATION_MISMATCH",
                    "pnl-real",
                    UUID.randomUUID().toString(),
                    clock.instant(),
                    Map.of("fingerprint", fingerprint));

            RateLimitedAuditPublisher.Outcome outcome = writer.publishOncePerHour(
                    mismatch, fingerprint, clock.instant().plusMillis(200));

            assertThat(outcome).isEqualTo(RateLimitedAuditPublisher.Outcome.WRITTEN);
        }
        assertThat(writer.peakRefusalWriters()).isEqualTo(1);
        assertThat(writer.freeRefusalPermits()).isBetween(0, 1);
        waitForTheLaneToBeFree();
    }

    /** The refusals still queued drain on their own; the next test starts with a free lane. */
    private void waitForTheLaneToBeFree() {
        long until = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        int freeInARow = 0;
        while (freeInARow < 200) {
            freeInARow = writer.freeRefusalPermits() == 1 ? freeInARow + 1 : 0;
            if (System.nanoTime() > until) {
                throw new AssertionError("The lane REFUSAL did not become free within 20 s");
            }
            Thread.onSpinWait();
        }
    }
}
