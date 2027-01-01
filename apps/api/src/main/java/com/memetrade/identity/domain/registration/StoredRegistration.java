package com.memetrade.identity.domain.registration;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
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

    /** The name of the CPF in the contract and in the events. */
    static final String CPF = "cpf";

    public StoredRegistration {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(cpf, "cpf");
    }

    /**
     * U6 (BR2.2, BR2.3): the names, as in the contract and in its order, of what {@code checked} would change. The CPF is
     * compared by its mark, never by its number.
     *
     * @param sent the CPF that was sent, already protected; empty when none was, which keeps the stored one
     */
    public List<String> differencesTo(CheckedRegistration checked, Optional<ProtectedCpf> sent) {
        List<String> names = new ArrayList<>();
        addIf(names, "fullName", !fullName.equals(checked.fullName()));
        addIf(names, "email", !email.equals(checked.email().value()));
        addIf(names, "country", !country.equals(checked.country()));
        addIf(names, "birthDate", !birthDate.equals(checked.birthDate()));
        addIf(
                names,
                CPF,
                sent.isPresent() && !sent.map(ProtectedCpf::fingerprint).equals(cpf.map(ProtectedCpf::fingerprint)));
        return List.copyOf(names);
    }

    private static void addIf(List<String> names, String name, boolean changed) {
        if (changed) {
            names.add(name);
        }
    }

    /** {@code fields} with the CPF, which is the last of the contract: the same number was written again (BR2.2). */
    static List<String> withTheCpf(List<String> fields) {
        List<String> names = new ArrayList<>(fields);
        names.add(CPF);
        return List.copyOf(names);
    }

    /** Only the account: never a value of the person (BR3.4). */
    @Override
    public String toString() {
        return "StoredRegistration[accountId=" + accountId + ", version=" + version + "]";
    }
}
