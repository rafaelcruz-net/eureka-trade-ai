package com.memetrade.identity.domain.registration;

import com.memetrade.identity.api.RegistrationView;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Reads the registration of one account as it may leave the module (261229-cadastro-usuario U6, BR1.1, BR4.3): with the
 * version and the CPF already masked. It exists with the registration on or off, because the copy of the data of the
 * person goes on (BR5.1).
 */
public class RegistrationReading {

    private final RegistrationStore store;
    private final CpfMasker masker;

    public RegistrationReading(RegistrationStore store, CpfMasker masker) {
        this.store = Objects.requireNonNull(store, "store");
        this.masker = Objects.requireNonNull(masker, "masker");
    }

    /** The registration of the account of that tenant, when it has one. */
    public Optional<RegistrationView> find(UUID tenantId, UUID accountId) {
        return store.find(tenantId, accountId)
                .map(stored -> new RegistrationView(
                        stored.fullName(),
                        stored.email(),
                        stored.country(),
                        stored.birthDate(),
                        stored.cpf().map(cpf -> masker.mask(accountId, cpf)),
                        stored.version()));
    }
}
