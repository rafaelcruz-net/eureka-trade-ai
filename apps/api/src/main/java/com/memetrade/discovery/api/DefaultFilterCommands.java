package com.memetrade.discovery.api;

import com.memetrade.discovery.api.DefaultFilterQuery.Rule;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Contract C6 of 261201-bot-delete-discovery U5 (BR1.2 to BR1.7, BR2.1, BR3.1; ADR-005): the versions of the default
 * filter written by an administrator. The Discovery owns the versions and their policy; the Administration owns the
 * route, the count of the affected bots (it reads the Bots, which the Discovery never does) and the audit of the
 * refusals. A version is only ever INSERTED: none is changed nor deleted.
 */
public interface DefaultFilterCommands {

    /**
     * Every version, newest first, the version in force and the risk limit of the ACTIVE weights (for the checks of the
     * screen).
     *
     * @throws com.memetrade.riskassessment.api.RiskWeightsUnavailable when the ACTIVE weights cannot be read
     */
    History history();

    /**
     * Creates the version {@code current + 1} from {@code draft} (one transaction with its audit event; the caller
     * provides the transaction). The order of the checks is fixed: shape, minimums, base version, equal values, then,
     * only when the draft loosens a field, {@code confirmation}.
     *
     * @param draft what the administrator sent
     * @param actor the id of the administrator, taken from the token, never from the body
     * @param confirmation called only when the version loosens (BR2.3); it throws to refuse
     * @throws DefaultFilterRefused a refusal of the policy; nothing was written
     * @throws com.memetrade.riskassessment.api.RiskWeightsUnavailable the ACTIVE weights could not be read
     * @throws DefaultFilterAuditUnavailable the audit event could not be written; the version is rolled back
     */
    VersionView createVersion(Draft draft, UUID actor, LooseningConfirmation confirmation);

    /**
     * One rule as the administrator sent it, still TEXT: the policy decides whether it is a field, an operator and an
     * exact decimal (BR1.2).
     */
    record DraftRule(String field, String operator, String value) {}

    /**
     * @param baseVersion the version the screen showed as the one in force; {@code null} when absent
     * @param rules the rules sent, in any order; {@code null} when absent
     */
    record Draft(Integer baseVersion, List<DraftRule> rules) {

        public Draft {
            rules = rules == null ? null : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(rules));
        }
    }

    /** The count of the affected bots the administrator confirmed, per mode and never summed (NFR2). */
    record ConfirmedCount(int paper, int real) {

        public ConfirmedCount {
            if (paper < 0 || real < 0) {
                throw new IllegalArgumentException("A count of bots is never negative");
            }
        }
    }

    /** BR2.3: the check of a loosening version, made by the Administration with the Bots. */
    @FunctionalInterface
    interface LooseningConfirmation {

        /**
         * @param currentVersion the version in force, for the audit of a refusal
         * @return the count confirmed by the administrator, which is audited with the version
         */
        ConfirmedCount confirm(int currentVersion);
    }

    /** The risk limit of the ACTIVE weights: a new version never allows a risk above {@code mediumMax} (BR1.3). */
    record RiskLimit(int weightSetVersion, int mediumMax) {}

    /** One version, with its five rules in the fixed order of the screens. */
    record VersionView(int version, int riskWeightSetVersion, List<Rule> rules, String createdBy, Instant createdAt) {

        public VersionView {
            rules = List.copyOf(rules);
            Objects.requireNonNull(createdBy, "createdBy");
            Objects.requireNonNull(createdAt, "createdAt");
        }
    }

    /**
     * @param current the version in force (the highest one)
     * @param riskLimit the ACTIVE weights and their MEDIUM bound
     * @param versions every version, newest first
     */
    record History(int current, RiskLimit riskLimit, List<VersionView> versions) {

        public History {
            versions = List.copyOf(versions);
        }
    }
}
