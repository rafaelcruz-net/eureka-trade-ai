package com.memetrade.bots.web;

import com.memetrade.bots.api.BotOwnership;
import com.memetrade.bots.infra.BotDeletionMetrics;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.bots.infra.BotRefusalAuditExecutor.NotFoundPath;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U2 (security-design.md SD-2; BR5.1 to BR5.3; NFR3.2 to NFR3.4, NFR3.7): the path of the
 * 404 of the deletion and of its undo, the same in BOTH cases (an id that does not exist and a bot of another tenant):
 *
 * <ol>
 *   <li>asks {@link BotOwnership#ownedByAnotherTenant} ALWAYS, on the request thread, so the time of the answer does
 *       not tell one case from the other;
 *   <li>when the answer is {@code true}, hands the {@code TENANT_MISMATCH} to the {@link BotRefusalAuditExecutor} without
 *       waiting (microseconds) and counts {@code bot_deletion_refusals{reason="TENANT_MISMATCH"}};
 *   <li>answers the 404 of every unknown bot, with the same body.
 * </ol>
 *
 * One of the only three callers of the query outside the tenant (ArchUnit {@code ONLY_THE_404_PATH_ASKS_OTHER_TENANTS}).
 * A draft already deleted is not of another tenant: its 404 is never audited (BR2.4).
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class DeletionNotFound {

    private static final Logger log = LoggerFactory.getLogger(DeletionNotFound.class);

    private final BotOwnership ownership;
    private final BotRefusalAuditExecutor audit;
    private final BotDeletionMetrics metrics;

    public DeletionNotFound(BotOwnership ownership, BotRefusalAuditExecutor audit, BotDeletionMetrics metrics) {
        this.ownership = ownership;
        this.audit = audit;
        this.metrics = metrics;
    }

    /** @return the 404 to throw, the same as the one of an unknown bot */
    public ApiException refuse(Principal person, UUID botId, NotFoundPath path) {
        boolean anotherTenant = ownership.ownedByAnotherTenant(person.tenantId(), botId);
        if (anotherTenant) {
            audit.tenantMismatch(person, botId, path);
            metrics.refused("TENANT_MISMATCH", path == NotFoundPath.BOT_DELETE ? "DELETE" : "UNDO");
        }
        log.info("event=BOT_DELETE_NOT_FOUND path={} reason={}", path, anotherTenant ? "TENANT_MISMATCH" : "NOT_FOUND");
        return new ApiException(ErrorCode.NOT_FOUND, "Resource not found.");
    }
}
