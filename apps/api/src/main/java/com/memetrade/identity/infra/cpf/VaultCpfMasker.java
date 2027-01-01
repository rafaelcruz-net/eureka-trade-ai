package com.memetrade.identity.infra.cpf;

import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.CpfProtector;
import com.memetrade.identity.domain.registration.CpfUnreadableException;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import java.util.Objects;
import java.util.UUID;

/** {@link CpfMasker} with the registration on: the vault, which already counts what it cannot read (SD-4). */
public final class VaultCpfMasker implements CpfMasker {

    private final CpfProtector vault;

    public VaultCpfMasker(CpfProtector vault) {
        this.vault = Objects.requireNonNull(vault, "vault");
    }

    @Override
    public String mask(UUID accountId, ProtectedCpf cpf) {
        try {
            return vault.masked(accountId, cpf.encrypted(), cpf.keyVersion());
        } catch (CpfUnreadableException unreadable) {
            return UnreadableCpf.covered(accountId, cpf);
        }
    }

    @Override
    public String toString() {
        return "VaultCpfMasker[hidden]";
    }
}
