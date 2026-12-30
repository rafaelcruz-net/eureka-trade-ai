package com.memetrade.identity.domain.registration;

import java.util.Objects;

/**
 * The three facts of a CPF that reach the database, always together (261229-cadastro-usuario BR3.1, BR3.2).
 *
 * @param encrypted random value, encrypted digits and authentication tag
 * @param keyVersion version of the encryption key, from 1
 * @param fingerprint keyed mark of the 11 digits, equal for the same CPF
 */
public record ProtectedCpf(byte[] encrypted, int keyVersion, String fingerprint) {

    public ProtectedCpf {
        Objects.requireNonNull(encrypted, "encrypted");
        Objects.requireNonNull(fingerprint, "fingerprint");
        if (keyVersion < 1) {
            throw new IllegalArgumentException("The key version starts at 1.");
        }
        encrypted = encrypted.clone();
    }

    @Override
    public byte[] encrypted() {
        return encrypted.clone();
    }

    /** Not even the mark: it identifies a person who has an account (BR3.4). */
    @Override
    public String toString() {
        return "ProtectedCpf[hidden, keyVersion=" + keyVersion + "]";
    }
}
