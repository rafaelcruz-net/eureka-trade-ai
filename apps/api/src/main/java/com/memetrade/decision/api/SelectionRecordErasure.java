package com.memetrade.decision.api;

import java.util.UUID;

/**
 * The erasure of the cycle selection records of an account (261201-bot-delete-discovery U1, security-design.md SD-6,
 * NFR3.9; consumer: the anonymization of the {@code privacy} module, which never touches the table). Runs in the
 * transaction of the anonymization ({@code MANDATORY}).
 */
@FunctionalInterface
public interface SelectionRecordErasure {

    /** Deletes every {@code cycle_selection_record} of {@code tenantId}; returns how many rows went. */
    int eraseTenant(UUID tenantId);
}
