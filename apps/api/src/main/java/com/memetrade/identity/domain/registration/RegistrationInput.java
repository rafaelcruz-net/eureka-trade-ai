package com.memetrade.identity.domain.registration;

/**
 * What the person typed, not checked yet (261229-cadastro-usuario BR1.1). Every text may be missing. It never names an
 * account or a tenant: those come from the invitation (SD-5).
 */
public record RegistrationInput(String fullName, String email, String country, String birthDate, String cpf) {

    /** Never a value of the person (BR3.4). */
    @Override
    public String toString() {
        return "RegistrationInput[hidden]";
    }
}
