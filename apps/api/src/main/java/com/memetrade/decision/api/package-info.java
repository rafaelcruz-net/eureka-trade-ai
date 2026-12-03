/**
 * Public interface of the Decision module (261201-bot-delete-discovery U1, ADR-003, ADR-005): the selection of the
 * tokens of a cycle ({@link com.memetrade.decision.api.SelectionInput}, {@link com.memetrade.decision.api.SelectionResult}),
 * the reads of the cycle selection records ({@link com.memetrade.decision.api.CycleSelectionHistory}) and the erasure
 * port of the account deletion ({@link com.memetrade.decision.api.SelectionRecordErasure}). Only this package reaches
 * the table {@code cycle_selection_record} from outside the module.
 */
package com.memetrade.decision.api;
