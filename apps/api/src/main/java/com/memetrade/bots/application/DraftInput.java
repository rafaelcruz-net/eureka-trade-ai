package com.memetrade.bots.application;

import com.memetrade.bots.domain.BotConfigValidator.RawLimits;
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import java.util.Map;

/**
 * One accepted step of the wizard (C4 {@code PUT /bots/{botId}/draft}, BR1.1): step 1 carries parameters and selection,
 * step 2 the limits and the virtual balance, step 3 asks for the validation, step 4 records the start screen. Values
 * arrive as TEXT and are validated by the domain; fields of other steps are ignored by the step.
 *
 * @param realDiscoveryAccepted 261201-bot-delete-discovery U3 (BR1.1, BR1.6): read only at step 3 of a REAL draft in
 *     discovery; absent or {@code false} is not accepted, and anywhere else it is ignored
 */
public record DraftInput(
        int step,
        Map<String, String> parameters,
        RawSelection tokenSelection,
        RawLimits limits,
        String virtualBalance,
        Boolean realDiscoveryAccepted) {

    /** The step of before the U3, without the acceptance. */
    public DraftInput(
            int step, Map<String, String> parameters, RawSelection tokenSelection, RawLimits limits, String balance) {
        this(step, parameters, tokenSelection, limits, balance, null);
    }

    /**
     * BR1.10: the content the idempotency compares: the field as the policy reads it ({@code normalized}), and the
     * field of the selection of step 1 dropped (only {@code PUT /selection} reads it).
     */
    DraftInput normalized(boolean normalizedField) {
        return new DraftInput(
                step,
                parameters,
                tokenSelection == null ? null : tokenSelection.withAccepted(null),
                limits,
                virtualBalance,
                normalizedField);
    }
}
