package com.memetrade.identity.domain.registration;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence port of the refused registrations (table {@code registration_refusal}): the account, the code of the
 * reason and the instant, and nothing the person typed (261229-cadastro-usuario U4, BR2.3, NFR2.3). Both commands join
 * the transaction of the caller and fail without one.
 */
public interface RefusalStore {

    /** Writes the refusal of the account, or puts the new reason in the place of the last one (BR2.4). */
    void save(UUID tenantId, UUID accountId, RegistrationRefusal reason, Instant now);

    /** Deletes the refusal of the account, when it has one. */
    void erase(UUID tenantId, UUID accountId);
}
