package com.memetrade.bots.api;

import java.util.UUID;

/**
 * The erasure of the creation facts of the bots of an account (261201-bot-delete-discovery U1, BR1.4, NFR3.9,
 * security-design.md SD-6; consumer: the anonymization of the {@code privacy} module, which never touches the table).
 * Runs in the transaction of the anonymization ({@code MANDATORY}).
 */
@FunctionalInterface
public interface CreationFactErasure {

    /** Deletes every {@code bot_creation_fact} of {@code tenantId}; returns how many rows went. */
    int eraseTenant(UUID tenantId);
}
