package com.memetrade.identity.api;

import java.util.UUID;

/**
 * The only door to the standing of an account (261229-cadastro-usuario U4, C9, SD-1), in the api and in the worker.
 * Nothing is kept in memory. With the registration off, an account is {@link AccountStanding#ACTIVE} or {@link
 * AccountStanding#BLOCKED} (U7, BR3.2), read and locked like with it on. A sell never calls it.
 *
 * <p>The {@code Locked} variants take the shared lock of the account and only then read it, in two statements, so who
 * waited for a refusal in progress sees it (RD-2). They need an open transaction and keep the lock until its end. After
 * a failure that transaction must not go on.
 *
 * <p>Every method throws {@link AccountStandingUnavailable} when there is no answer.
 */
public interface AccountStandings {

    AccountStanding standing(UUID tenantId, UUID userId);

    default boolean botsMayBuy(UUID tenantId, UUID userId) {
        return standing(tenantId, userId).botsMayBuy();
    }

    default boolean personMaySignBuy(UUID tenantId, UUID userId) {
        return standing(tenantId, userId).personMaySignBuy();
    }

    AccountStanding standingLocked(UUID tenantId, UUID userId);

    default boolean botsMayBuyLocked(UUID tenantId, UUID userId) {
        return standingLocked(tenantId, userId).botsMayBuy();
    }

    default boolean personMaySignBuyLocked(UUID tenantId, UUID userId) {
        return standingLocked(tenantId, userId).personMaySignBuy();
    }

    /** The shared lock alone, for a cycle that may still find nothing to buy. */
    void lockForBuyer(UUID tenantId, UUID userId);
}
