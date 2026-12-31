package com.memetrade.identity.domain.standing;

import java.util.Optional;
import java.util.UUID;

/**
 * The exclusive hold of an account by who changes its standing (261229-cadastro-usuario U4, RD-2). Buyers wait for it;
 * a withdrawal, a sale and any other row that only points to the account do not.
 */
public interface AccountHold {

    /**
     * Locks the row of the account until the end of the transaction of the caller, waiting at most 2 s, and only then
     * reads it. Empty when there is no such account in the tenant.
     */
    Optional<AccountFacts> holdExclusively(UUID tenantId, UUID accountId);
}
