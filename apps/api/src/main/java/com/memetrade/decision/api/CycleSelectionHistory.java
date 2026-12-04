package com.memetrade.decision.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The reads and the write of the cycle selection records, owned by the decision module (261201-bot-delete-discovery U1,
 * ADR-003, BR2.5; security-design.md SD-1, SD-2). The only way into {@code cycle_selection_record} from outside the
 * module.
 */
public interface CycleSelectionHistory {

    /** Writes the record of one cycle, in the transaction of the cycle ({@code MANDATORY}, NFR5.9). */
    void record(NewRecord record);

    /** The last record of a bot of the tenant (C1 {@code GET /bots/{botId}/selection/last-cycle}). */
    Optional<LastCycle> lastCycle(UUID botId, UUID tenantId);

    /**
     * Task of the system without tenant (SD-2), called only by {@code DiscoveryStarvationJob} of the worker: the subset
     * of {@code botIds} that had a cycle with at least one selected token at or after {@code since}. Only bot ids, never
     * a tenant nor a mint.
     */
    Set<UUID> botsWithSelectionSince(Set<UUID> botIds, Instant since);

    /** The filter used by a cycle: the default one (with its version), the bot's rules, or explicit tokens. */
    enum FilterKind {
        DEFAULT,
        CUSTOM_RULES,
        TOKENS
    }

    /**
     * @param mode {@code PAPER} or {@code REAL}, the mode of the bot (separate metrics and reads)
     * @param result the selection of the cycle
     * @param blockedRemoved 261201-bot-delete-discovery U3 (BR2.6): how many tokens that passed the rules were left out
     *     because they are blocked, carried by the cycle from its read, never through the decision; 0 outside a REAL bot
     *     in discovery. Kept for the log and the support, never shown on the screen of the bot (Q4)
     */
    record NewRecord(
            UUID botId,
            UUID tenantId,
            String mode,
            Instant cycleAt,
            SelectionKind kind,
            Optional<Integer> filterVersion,
            Optional<Integer> riskScoreMax,
            SelectionResult result,
            int blockedRemoved) {

        public NewRecord {
            if (blockedRemoved < 0) {
                throw new IllegalArgumentException("The blocked count is never negative");
            }
        }

        /** The record of the U1, without block list. */
        public NewRecord(
                UUID botId,
                UUID tenantId,
                String mode,
                Instant cycleAt,
                SelectionKind kind,
                Optional<Integer> filterVersion,
                Optional<Integer> riskScoreMax,
                SelectionResult result) {
            this(botId, tenantId, mode, cycleAt, kind, filterVersion, riskScoreMax, result, 0);
        }
    }

    /** One field of a selected token as observed in the cycle: KNOWN with its value, source and time, or UNKNOWN. */
    record ObservedField(Optional<BigDecimal> value, Optional<Instant> observedAt, Optional<String> source) {
        public boolean known() {
            return value.isPresent();
        }
    }

    record LastCycleToken(
            String chain, String mint, String symbol, Map<String, ObservedField> fields, Optional<Integer> riskScore) {}

    record LastCycle(
            Instant cycleAt,
            FilterKind filterKind,
            Optional<Integer> filterVersion,
            Optional<Integer> riskScoreMax,
            SelectionStatus outcome,
            List<LastCycleToken> selected,
            List<String> openPositionMints) {}
}
