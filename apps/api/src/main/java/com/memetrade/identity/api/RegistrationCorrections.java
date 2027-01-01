package com.memetrade.identity.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * An administrator reads and corrects the registration of a person (261229-cadastro-usuario U6, C8, BR3.1 to BR3.5).
 * Every operation receives who asks and refuses any other role with {@code 403 FORBIDDEN_ROLE} before it reads anything
 * (SD-2). With the registration off nobody has one to correct.
 */
public interface RegistrationCorrections {

    /** Every field of the form of the administrator; the standard text shows none of them. */
    record Correction(String fullName, String email, String country, String birthDate, String cpf, int version) {

        /** Never a value of the person. */
        @Override
        public String toString() {
            return "Correction[hidden]";
        }
    }

    /** A field that is wrong, by its name in the contract; the message never has the value. */
    record WrongField(String field, String message) {}

    /** Why a correction with the right fields was refused. */
    enum Refusal {
        UNDERAGE,
        CPF_IN_USE
    }

    sealed interface Outcome {

        /** Written, with its event; the caller writes the reason in the same transaction. */
        record Corrected(UUID tenantId) implements Outcome {}

        /** Right, and there was nothing to write (BR2.2). */
        record NothingChanged() implements Outcome {}

        /** No guest in use with a registration has this id; which of the reasons is never told. */
        record NotFound() implements Outcome {}

        /** The data changed after the administrator opened them (BR1.3). */
        record Stale() implements Outcome {}

        record Invalid(List<WrongField> fields) implements Outcome {
            public Invalid {
                fields = List.copyOf(fields);
            }
        }

        record Refused(Refusal reason) implements Outcome {}
    }

    /** Whether the registration is on. */
    boolean enabled();

    /** The registration of a guest in use, with the CPF masked. */
    Optional<RegistrationView> read(UUID userId, Principal administrator);

    /**
     * Holds the account, checks and writes, in the transaction of the caller, which is mandatory and is undone by the
     * caller for every outcome but {@link Outcome.Corrected} and {@link Outcome.NothingChanged}.
     *
     * @param alsoWrong what the caller found wrong in its own part of the form; told together with the other fields
     */
    Outcome correct(
            UUID userId,
            Correction correction,
            List<WrongField> alsoWrong,
            Principal administrator,
            String correlationId);

    /** The event of a refusal, in a transaction of the caller that is not the one of {@link #correct}. */
    void recordRefusal(UUID userId, Refusal reason, Principal administrator, String correlationId);

    /** The mark, with a key that never leaves the module, of a body with personal data (ADR-009). */
    String digestOf(byte[] body);
}
