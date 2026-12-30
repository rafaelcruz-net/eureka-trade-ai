package com.memetrade.identity.domain.registration;

import com.memetrade.shared.email.EmailAddress;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Creates the registration of an account inside the transaction of the caller (261229-cadastro-usuario C8, F3, F4). It
 * exists only with the registration on. It repeats every check, because the answer of the earlier check is never proof
 * of anything (BR4.5).
 */
public class RegistrationService {

    private final RegistrationChecks checks;
    private final RegistrationStore store;
    private final CpfProtector protector;
    private final Clock clock;

    public RegistrationService(
            RegistrationChecks checks, RegistrationStore store, CpfProtector protector, Clock clock) {
        this.checks = Objects.requireNonNull(checks, "checks");
        this.store = Objects.requireNonNull(store, "store");
        this.protector = Objects.requireNonNull(protector, "protector");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Outcome of the creation; only {@link Created} wrote something. */
    public sealed interface Creation {

        record Created() implements Creation {}

        record Invalid(List<FieldProblem> fields) implements Creation {
            public Invalid {
                fields = List.copyOf(fields);
            }
        }

        record Underage() implements Creation {}

        record EmailMismatch() implements Creation {}

        /** The CPF is in the registration of another account; whoever asks never learns it (BR2.4). */
        record CpfInUse() implements Creation {}

        /** The account already has a registration. */
        record AlreadyComplete() implements Creation {}
    }

    /** Fields, age and e-mail, without reading or writing anything stored. */
    public RegistrationChecks.Result check(RegistrationInput input, Optional<EmailAddress> inviteEmail) {
        return checks.check(input, inviteEmail);
    }

    /**
     * Fields, age, e-mail and only then the write. The unique index decides the CPF: a simultaneous write of the same
     * one waits for the first to finish (F4).
     *
     * @param inviteEmail e-mail of the invitation; empty when there is none to compare
     */
    public Creation create(UUID tenantId, UUID accountId, RegistrationInput input, Optional<EmailAddress> inviteEmail) {
        return switch (checks.check(input, inviteEmail)) {
            case RegistrationChecks.Result.Invalid invalid -> new Creation.Invalid(invalid.fields());
            case RegistrationChecks.Result.Underage underage -> new Creation.Underage();
            case RegistrationChecks.Result.EmailMismatch mismatch -> new Creation.EmailMismatch();
            case RegistrationChecks.Result.Valid valid -> write(tenantId, accountId, valid.registration());
        };
    }

    private Creation write(UUID tenantId, UUID accountId, CheckedRegistration registration) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        Optional<ProtectedCpf> cpf = registration.cpf().map(value -> protector.protect(accountId, value));
        if (store.insert(tenantId, accountId, registration, cpf, now)) {
            return new Creation.Created();
        }
        return store.find(tenantId, accountId).isPresent() ? new Creation.AlreadyComplete() : new Creation.CpfInUse();
    }
}
