package com.memetrade.identity.domain.registration;

import com.memetrade.shared.email.EmailAddress;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * A registration whose fields were all accepted (261229-cadastro-usuario BR1.2 to BR1.6).
 *
 * @param fullName as typed, without the spaces of the two ends
 * @param email normalised
 * @param country ISO 3166-1 code
 * @param birthDate a day that exists
 * @param cpf present only for Brazil
 */
public record CheckedRegistration(
        String fullName, EmailAddress email, String country, LocalDate birthDate, Optional<Cpf> cpf) {

    public CheckedRegistration {
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(country, "country");
        Objects.requireNonNull(birthDate, "birthDate");
        Objects.requireNonNull(cpf, "cpf");
    }

    /** Never a value of the person (BR3.4). */
    @Override
    public String toString() {
        return "CheckedRegistration[hidden]";
    }
}
