package com.memetrade.identity.domain.standing;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port of the blocks (table {@code account_block}, 261229-cadastro-usuario U7, C12). Nothing here reads a
 * reason back. Every command joins the transaction of the caller and fails without one.
 */
public interface AccountBlockStore {

    /**
     * The tenant of any account, whatever its role or status: who blocks has to tell an administrator from nobody (SD-1).
     * It is a read across tenants by design; everything after it filters by the tenant found.
     */
    Optional<UUID> tenantOf(UUID accountId);

    void insert(UUID tenantId, UUID accountId, String reason, UUID adminId, Instant now);

    /** Deletes the block of the account, when it has one. */
    void erase(UUID tenantId, UUID accountId);
}
