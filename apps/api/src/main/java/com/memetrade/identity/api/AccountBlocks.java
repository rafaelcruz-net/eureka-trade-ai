package com.memetrade.identity.api;

import java.util.UUID;

/**
 * An administrator blocks an account and takes the block away (261229-cadastro-usuario U7, C10; BR1.1 to BR1.6, BR2.1 to
 * BR2.3). Both refuse any other role with {@code 403 FORBIDDEN_ROLE} before they read anything, hold the account
 * exclusively for at most 2 s and need the transaction of the caller, who undoes it for every outcome but {@link
 * Outcome.Changed} and {@link Outcome.AlreadySo}. They work with the registration on and off.
 *
 * <p>No operation gives a reason back. A failure of the write of a block is an {@link AccountBlocksUnavailable}, which
 * has nothing of the row in it.
 */
public interface AccountBlocks {

    sealed interface Outcome {

        /** Written, with its event; the tenant is the one of the account. */
        record Changed(UUID tenantId) implements Outcome {}

        /** The account was already in the state asked for; nothing was written. */
        record AlreadySo() implements Outcome {}

        /** No account in use has this id; which of the reasons is never told. */
        record NotFound() implements Outcome {}

        /** Only of {@link #block}: an administrator is never blocked. */
        record AdministratorAccount() implements Outcome {}
    }

    /** @param reason already checked by the caller; it is stored and never told to anyone */
    Outcome block(UUID userId, String reason, Principal administrator, String correlationId);

    /** Deletes the block, and with it its reason. An administrator has none, so it is {@link Outcome.NotFound}. */
    Outcome unblock(UUID userId, Principal administrator, String correlationId);

    /** The mark of a body with a reason, with a key that never leaves the module (ADR-009). */
    String digestOf(byte[] body);
}
