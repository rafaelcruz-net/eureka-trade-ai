package com.memetrade.identity.infra.cpf;

import com.memetrade.identity.domain.registration.Cpf;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The encryption of the CPF and nothing else (261229-cadastro-usuario SD-3, SD-4 of the U6), shared by the vault and by
 * the mask of the registration turned off, which has only this key. A {@link Cipher} is created per call, because
 * threads cannot share one (PD-3).
 */
final class CpfCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String PURPOSE = "memetrade:user-registration:cpf";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BYTES = 16;

    private final SecretKey key;

    CpfCipher(byte[] key) {
        this.key = new SecretKeySpec(key, "AES");
    }

    /** A new random value, the encrypted digits and the tag, in one array. */
    byte[] seal(SecureRandom random, UUID accountId, byte[] digits) throws GeneralSecurityException {
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce);
        byte[] sealed = cipher(Cipher.ENCRYPT_MODE, nonce, accountId, CpfVault.KEY_VERSION)
                .doFinal(digits);
        byte[] stored = Arrays.copyOf(nonce, NONCE_BYTES + sealed.length);
        System.arraycopy(sealed, 0, stored, NONCE_BYTES, sealed.length);
        return stored;
    }

    /** Empty when the value was changed, is of another account, was made with another key or has an unknown version. */
    Optional<Cpf> open(UUID accountId, byte[] encrypted, int keyVersion) {
        if (keyVersion != CpfVault.KEY_VERSION || encrypted.length < NONCE_BYTES + TAG_BYTES) {
            return Optional.empty();
        }
        try {
            byte[] digits = cipher(Cipher.DECRYPT_MODE, encrypted, accountId, keyVersion)
                    .doFinal(encrypted, NONCE_BYTES, encrypted.length - NONCE_BYTES);
            return Cpf.parse(new String(digits, StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException refused) {
            // The caller counts it and says so; the cause may describe the input, so it does not leave here.
            return Optional.empty();
        }
    }

    private Cipher cipher(int mode, byte[] nonce, UUID accountId, int keyVersion) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(mode, key, new GCMParameterSpec(TAG_BYTES * Byte.SIZE, nonce, 0, NONCE_BYTES));
        cipher.updateAAD((PURPOSE + "|" + accountId + "|" + keyVersion).getBytes(StandardCharsets.US_ASCII));
        return cipher;
    }
}
