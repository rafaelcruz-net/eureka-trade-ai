package com.memetrade.bots.infra;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U2 (observability-design.md OD-1; NFR5.1 to NFR5.7): the meters of the deletion of a bot
 * in the api, every series registered in the constructor so it exists with zero from the start. Prometheus adds
 * {@code _total} to the counters:
 *
 * <ul>
 *   <li>{@code bot_deletions{outcome,market}}: MARKED or HARD_DELETED, PAPER or REAL, after the commit;
 *   <li>{@code bot_deletion_undos{outcome}}: UNDONE (after the commit) or EXPIRED (the refusal of a late undo);
 *   <li>{@code bot_deletion_refusals{reason,operation}}: every refusal of DELETE or UNDO, the 404 of a bot of another
 *       tenant included (TENANT_MISMATCH), counted whether its audit was written or not;
 *   <li>{@code bot_deletion_audit_failures{cause,operation}}: a refusal whose limited audit was lost (QUEUE_FULL,
 *       DEADLINE, CONNECTION_TIMEOUT or ERROR); since 261201-bot-delete-discovery U3 (SD-2, OD-1) with the operation of
 *       the refusal (DELETE, UNDO or REAL_DISCOVERY_ACCEPTANCE), every pair registered, because Prometheus asks the same
 *       set of labels on one name. The name stays, so the panel does not break.
 * </ul>
 *
 * Labels are closed values only: never a bot, a person nor a tenant. The cycle skipped of a marked bot is counted by
 * the worker ({@link DeletedBotCycleMetrics}).
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class BotDeletionMetrics {

    public static final String DELETIONS = "bot_deletions";
    public static final String UNDOS = "bot_deletion_undos";
    public static final String REFUSALS = "bot_deletion_refusals";
    public static final String AUDIT_FAILURES = "bot_deletion_audit_failures";

    public static final List<String> OUTCOMES = List.of("MARKED", "HARD_DELETED");
    public static final List<String> MARKETS = List.of("PAPER", "REAL");
    public static final List<String> UNDO_OUTCOMES = List.of("UNDONE", "EXPIRED");
    public static final List<String> REASONS = List.of(
            "STATE_ACTIVE",
            "STATE_PAUSED",
            "STATE_CLOSING_PENDING",
            "OPEN_POSITION",
            "REAL_NOT_AVAILABLE",
            "CONFLICT",
            "TENANT_MISMATCH",
            // 261201-bot-delete-discovery U4 (OD-1, NFR5.4): the reasons of the REAL deletion and the codes of the
            // refusals of the close request, pre-registered with the operation CLOSE_REQUEST.
            "CLOSE_PENDING",
            "ORDER_IN_PROGRESS",
            "BOT_STATE_FORBIDS_CLOSE",
            "REAL_DISABLED",
            "CLOSE_REQUEST_ALREADY_OPEN",
            "NO_OPEN_POSITIONS");
    public static final List<String> OPERATIONS = List.of("DELETE", "UNDO", "CLOSE_REQUEST");
    public static final List<String> CAUSES = List.of("QUEUE_FULL", "DEADLINE", "CONNECTION_TIMEOUT", "ERROR");
    /** 261201-bot-delete-discovery U3 (SD-2): the operations of {@code bot_deletion_audit_failures}. */
    public static final List<String> AUDIT_OPERATIONS =
            List.of("DELETE", "UNDO", "REAL_DISCOVERY_ACCEPTANCE", "CLOSE_REQUEST");

    private final Map<String, Counter> deletions = new HashMap<>();
    private final Map<String, Counter> undos = new HashMap<>();
    private final Map<String, Counter> refusals = new HashMap<>();
    private final Map<String, Counter> auditFailures = new HashMap<>();

    public BotDeletionMetrics(MeterRegistry meters) {
        for (String outcome : OUTCOMES) {
            for (String market : MARKETS) {
                deletions.put(
                        outcome + "|" + market,
                        Counter.builder(DELETIONS)
                                .description("Bots deleted, marked or really deleted (U2)")
                                .tag("outcome", outcome)
                                .tag("market", market)
                                .register(meters));
            }
        }
        for (String outcome : UNDO_OUTCOMES) {
            undos.put(
                    outcome,
                    Counter.builder(UNDOS)
                            .description("Undos of a deletion, done or refused after the window (U2)")
                            .tag("outcome", outcome)
                            .register(meters));
        }
        for (String reason : REASONS) {
            for (String operation : OPERATIONS) {
                refusals.put(
                        reason + "|" + operation,
                        Counter.builder(REFUSALS)
                                .description("Refused deletions and undos of a bot, by reason (U2)")
                                .tag("reason", reason)
                                .tag("operation", operation)
                                .register(meters));
            }
        }
        for (String cause : CAUSES) {
            for (String operation : AUDIT_OPERATIONS) {
                auditFailures.put(
                        cause + "|" + operation,
                        Counter.builder(AUDIT_FAILURES)
                                .description(
                                        "Limited audit events of a refusal of a bot command that were lost (U2, U3)")
                                .tag("cause", cause)
                                .tag("operation", operation)
                                .register(meters));
            }
        }
    }

    /** One deletion committed: {@code MARKED} or {@code HARD_DELETED}, {@code PAPER} or {@code REAL}. */
    public void deleted(String outcome, String market) {
        require(deletions, outcome + "|" + market).increment();
    }

    /** One undo: {@code UNDONE} after the commit or {@code EXPIRED} in the refusal. */
    public void undo(String outcome) {
        require(undos, outcome).increment();
    }

    /** One refusal of {@code DELETE} or {@code UNDO}. */
    public void refused(String reason, String operation) {
        require(refusals, reason + "|" + operation).increment();
    }

    /** One limited audit event of {@code operation} lost by {@code cause}. */
    public void auditFailed(String cause, String operation) {
        require(auditFailures, cause + "|" + operation).increment();
    }

    private static Counter require(Map<String, Counter> counters, String key) {
        Counter counter = counters.get(key);
        if (counter == null) {
            throw new IllegalArgumentException("Unknown label of a deletion metric: " + key);
        }
        return counter;
    }
}
