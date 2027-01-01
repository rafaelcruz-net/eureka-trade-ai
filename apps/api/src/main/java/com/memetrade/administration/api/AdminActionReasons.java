package com.memetrade.administration.api;

import java.util.UUID;

/**
 * The reasons the administrators wrote about an account (261229-cadastro-usuario U6, C12, BR5.2). A reason is free text
 * and may name the person, so the anonymization of the account erases them.
 */
public interface AdminActionReasons {

    /**
     * Erases every reason of the account, whoever wrote it, in the transaction of the caller, which is mandatory. It may
     * be repeated, and it does not depend on the registration being on.
     */
    void erase(UUID tenantId, UUID userId);
}
