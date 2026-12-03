package com.memetrade.identity.api;

import java.util.function.Supplier;

/**
 * Common idempotency mechanism of the API (contract-summary.md "Idempotência"); born in U1 in the identity module
 * and used by later Units through this interface.
 */
public interface IdempotencyGuard {

    /**
     * Runs {@code action} at most once per (scope, key) while the stored result is retained. Same key and same
     * content return the stored response; same key with different content fails with {@code 409
     * IDEMPOTENCY_CONFLICT}. Must run inside the caller's transaction boundary so the action and the record commit
     * together.
     */
    IdempotentResponse execute(IdempotencyRequest request, Supplier<IdempotentOutcome> action);

    /**
     * 261201-bot-delete-discovery U2 (BR1.7, RD-1): the stored response of a COMPLETED key, read BEFORE the caller reads
     * or locks anything, without claiming the key; empty when there is none (or it is still in progress: the caller
     * then goes through {@link #execute}, which waits for it). The same key with different content fails like
     * {@link #execute} ({@code 409 IDEMPOTENCY_CONFLICT}).
     */
    default java.util.Optional<IdempotentResponse> stored(IdempotencyRequest request) {
        return java.util.Optional.empty();
    }
}
