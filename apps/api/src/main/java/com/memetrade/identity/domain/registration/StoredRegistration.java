package com.memetrade.identity.domain.registration;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The registration as the database keeps it (261229-cadastro-usuario, entities.md Registration).
 *
 * @param cpf present only for Brazil, never readable
 * @param version grows with every change, from 1
 */
public record StoredRegistration(
        UUID accountId,
        UUID tenantId,
        String fullName,
        String email,
        String country,
        LocalDate birthDate,
        Optional<ProtectedCpf> cpf,
        int version,
        Instant createdAt,
        Instant updatedAt) {

    public StoredRegistration {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(cpf, "cpf");
    }

    /** Only the account: never a value of the person (BR3.4). */
    @Override
    public String toString() {
        return "StoredRegistration[accountId=" + accountId + ", version=" + version + "]";
    }
}
