package com.memetrade.identity.api;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * The registration of a person as it leaves the identity module (261229-cadastro-usuario U6, BR1.1, BR4.3; C3, C8): it
 * has no field for the whole CPF, its encryption or its mark.
 *
 * @param cpfMasked {@code ***.123.456-**}, wholly covered when it cannot be read; empty for who has none
 * @param version grows with every change; a change names the one it was made over (BR1.3)
 */
public record RegistrationView(
        String fullName, String email, String country, LocalDate birthDate, Optional<String> cpfMasked, int version) {

    public RegistrationView {
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(country, "country");
        Objects.requireNonNull(birthDate, "birthDate");
        Objects.requireNonNull(cpfMasked, "cpfMasked");
    }

    /** Never a value of the person. */
    @Override
    public String toString() {
        return "RegistrationView[hidden, version=" + version + "]";
    }
}
