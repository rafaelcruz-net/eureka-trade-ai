package com.memetrade.identity.domain.registration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence port of the registration (table {@code user_registration} of the identity module). Every command is of one
 * account of one tenant. Writing and erasing join the transaction of the caller and fail without one, so an account and
 * its registration are born and leave together (261229-cadastro-usuario RD-1).
 */
public interface RegistrationStore {

    /**
     * Writes the registration of an account that has none.
     *
     * @param cpf the protected CPF; empty for a person outside Brazil
     * @return false when nothing was written, because the account already has a registration or the CPF is in another
     *     one; it is not an error of the database, so the transaction is still usable (BR2.5)
     */
    boolean insert(
            UUID tenantId, UUID accountId, CheckedRegistration registration, Optional<ProtectedCpf> cpf, Instant now);

    /**
     * U6 (BR1.3, BR1.5, BR3.4): writes the new data over the version that was read, and one version more.
     *
     * @param newCpf the protected CPF to write; empty keeps what is stored, whatever it is
     * @return false when nothing was written, because the version is another one or the new CPF is in another account;
     *     it is not an error of the database, so the transaction is still usable
     */
    boolean update(
            UUID tenantId,
            UUID accountId,
            int version,
            CheckedRegistration registration,
            Optional<ProtectedCpf> newCpf,
            Instant now);

    /** The registration of the account, when it has one. */
    Optional<StoredRegistration> find(UUID tenantId, UUID accountId);

    /** Deletes the registration of the account, when it has one (BR5.3). */
    void erase(UUID tenantId, UUID accountId);
}
