package com.memetrade.identity.infra.cpf;

import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * {@link CpfMasker} with the registration off (261229-cadastro-usuario U6, BR5.1, NFR8.8, SD-4). It only masks: there is
 * no vault, so nothing can be written. Without a key it covers every CPF, which is not a failure and is not counted.
 */
public final class KeyOnlyCpfMasker implements CpfMasker {

    private final Optional<CpfCipher> cipher;
    private final Runnable onUnreadable;

    /**
     * @param key the key of the encryption, or empty when there is none that can be used
     * @param onUnreadable called once for each stored CPF that the key cannot read (BR6.3)
     */
    public KeyOnlyCpfMasker(Optional<byte[]> key, Runnable onUnreadable) {
        this.cipher = key.map(CpfCipher::new);
        this.onUnreadable = Objects.requireNonNull(onUnreadable, "onUnreadable");
    }

    @Override
    public String mask(UUID accountId, ProtectedCpf cpf) {
        if (cipher.isEmpty()) {
            return FULL_MASK;
        }
        return cipher.get()
                .open(accountId, cpf.encrypted(), cpf.keyVersion())
                .map(Cpf::masked)
                .orElseGet(() -> {
                    onUnreadable.run();
                    return UnreadableCpf.covered(accountId, cpf);
                });
    }

    @Override
    public String toString() {
        return "KeyOnlyCpfMasker[hidden]";
    }
}
