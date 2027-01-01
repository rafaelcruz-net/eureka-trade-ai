package com.memetrade.identity.api;

import java.util.UUID;

/**
 * The erasure of the registration of an account (261229-cadastro-usuario C13, BR5.3, SD-9; consumer: the anonymization
 * of the {@code privacy} module, which never touches the tables). Runs in the transaction of the anonymization
 * ({@code MANDATORY}), with the registration on or off, and may be repeated.
 */
@FunctionalInterface
public interface RegistrationErasure {

    /** Deletes the registration of the account, its refusal, its block with the reason (261229-cadastro-usuario U7, BR5.1)
     * and the e-mail its used invitation may still hold. */
    void eraseRegistration(UUID tenantId, UUID userId);
}
