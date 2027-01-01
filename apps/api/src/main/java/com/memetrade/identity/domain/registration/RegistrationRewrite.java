package com.memetrade.identity.domain.registration;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Writes the new data of a registration over what was stored, for the person and for the administrator
 * (261229-cadastro-usuario U6, BR1.6, BR2.2, BR3.5, RD-1, RD-2). It runs in the transaction of the caller, which holds
 * the account, read {@code stored} after that and already checked the version and the fields.
 */
public class RegistrationRewrite {

    /** Outcome of the write; only {@link Changed} wrote something. */
    public sealed interface Outcome {

        /** @param fields the names, in the order of the contract, of what really changed (BR2.3) */
        record Changed(List<String> fields) implements Outcome {
            public Changed {
                fields = List.copyOf(fields);
            }
        }

        /** The new data are the stored ones, once normalised (BR2.2). */
        record NothingChanged() implements Outcome {}

        /** The CPF is in the registration of another account. */
        record CpfInUse() implements Outcome {}
    }

    private final RegistrationStore store;
    private final CpfProtector protector;
    private final CpfMasker masker;
    private final Clock clock;

    public RegistrationRewrite(RegistrationStore store, CpfProtector protector, CpfMasker masker, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.protector = Objects.requireNonNull(protector, "protector");
        this.masker = Objects.requireNonNull(masker, "masker");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Writes what changed and one version more. A CPF equal to the stored one is written again only when the stored
     * value can no longer be read, and then it counts as a change of the CPF (BR2.2); a person never sends one over a
     * stored one, so that only happens to an administrator.
     */
    public Outcome write(StoredRegistration stored, CheckedRegistration checked) {
        Optional<ProtectedCpf> sent = checked.cpf().map(cpf -> protector.protect(stored.accountId(), cpf));
        List<String> fields = stored.differencesTo(checked, sent);
        if (sent.isPresent() && !fields.contains(StoredRegistration.CPF) && unreadable(stored)) {
            fields = StoredRegistration.withTheCpf(fields);
        }
        if (fields.isEmpty()) {
            return new Outcome.NothingChanged();
        }
        Optional<ProtectedCpf> newCpf = fields.contains(StoredRegistration.CPF) ? sent : Optional.empty();
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        if (store.update(stored.tenantId(), stored.accountId(), stored.version(), checked, newCpf, now)) {
            return new Outcome.Changed(fields);
        }
        if (newCpf.isEmpty()) {
            // The account is held and the version was read after that: only somebody writing without the hold gets
            // here.
            throw new IllegalStateException("The registration changed while its account was held");
        }
        return new Outcome.CpfInUse();
    }

    private boolean unreadable(StoredRegistration stored) {
        return stored.cpf()
                .map(cpf -> CpfMasker.FULL_MASK.equals(masker.mask(stored.accountId(), cpf)))
                .orElse(false);
    }
}
