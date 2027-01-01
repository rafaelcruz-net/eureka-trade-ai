package com.memetrade.identity.domain.standing;

import java.util.Optional;
import java.util.UUID;

/**
 * The tenant of a guest in use, found by the id an administrator opened (261229-cadastro-usuario U6, SD-5). It is a read
 * across tenants by design, only for the administrative operations; everything after it filters by the tenant found.
 */
@FunctionalInterface
public interface GuestDirectory {

    /** Empty for an unknown, deleted or administrative account. */
    Optional<UUID> tenantOf(UUID accountId);
}
