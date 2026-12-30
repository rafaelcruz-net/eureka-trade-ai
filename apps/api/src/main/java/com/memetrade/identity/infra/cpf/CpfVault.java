package com.memetrade.identity.infra.cpf;

import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfProtector;
import com.memetrade.identity.domain.registration.CpfUnreadableException;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The only class that reads the digits of a CPF (261229-cadastro-usuario SD-3, NFR1.1 to NFR1.5; ArchUnit).
 *
 * <ul>
 *   <li>Encryption: AES-256-GCM with a new random value of 12 bytes for each CPF and a tag of 128 bits, stored together.
 *   <li>The purpose, the account and the version of the key are authenticated with it, so a value copied to another
 *       account or changed in the database is refused.
 *   <li>Fingerprint: HMAC-SHA-256 of the 11 digits with a key of its own, in lower-case hex.
 *   <li>Output: only the mask. A failure is an exception without the value or the cause, and is counted.
 * </ul>
 *
 * A {@link Cipher} and a {@link Mac} are created per call, because threads cannot share them (PD-3).
 */
public final class CpfVault implements CpfProtector {

    /** The version of the encryption key in use; this Unit knows only this one. */
    public static final int KEY_VERSION = 1;

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String FINGERPRINT = "HmacSHA256";
    private static final String PURPOSE = "memetrade:user-registration:cpf";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BYTES = 16;

    private final SecretKey encryptionKey;
    private final SecretKey fingerprintKey;
    private final SecureRandom random;
    private final Runnable onUnreadable;

    /** @param onUnreadable called once for each stored CPF that cannot be read (BR6.3) */
    public CpfVault(byte[] encryptionKey, byte[] fingerprintKey, SecureRandom random, Runnable onUnreadable) {
        this.encryptionKey = new SecretKeySpec(encryptionKey, "AES");
        this.fingerprintKey = new SecretKeySpec(fingerprintKey, FINGERPRINT);
        this.random = Objects.requireNonNull(random, "random");
        this.onUnreadable = Objects.requireNonNull(onUnreadable, "onUnreadable");
    }

    @Override
    public ProtectedCpf protect(UUID accountId, Cpf cpf) {
        byte[] digits = cpf.revealForProtection().getBytes(StandardCharsets.US_ASCII);
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            random.nextBytes(nonce);
            byte[] sealed = cipher(Cipher.ENCRYPT_MODE, nonce, 0, accountId, KEY_VERSION)
                    .doFinal(digits);
            byte[] stored = Arrays.copyOf(nonce, NONCE_BYTES + sealed.length);
            System.arraycopy(sealed, 0, stored, NONCE_BYTES, sealed.length);

            Mac mac = Mac.getInstance(FINGERPRINT);
            mac.init(fingerprintKey);
            return new ProtectedCpf(stored, KEY_VERSION, HexFormat.of().formatHex(mac.doFinal(digits)));
        } catch (GeneralSecurityException failure) {
            // The algorithms belong to the JDK and the keys were checked at start-up; the cause may describe the input.
            throw new IllegalStateException(
                    "The CPF could not be protected: " + failure.getClass().getSimpleName());
        } finally {
            Arrays.fill(digits, (byte) 0);
        }
    }

    @Override
    public String masked(UUID accountId, byte[] encrypted, int keyVersion) {
        if (keyVersion != KEY_VERSION || encrypted.length < NONCE_BYTES + TAG_BYTES) {
            throw unreadable();
        }
        try {
            byte[] digits = cipher(Cipher.DECRYPT_MODE, encrypted, 0, accountId, keyVersion)
                    .doFinal(encrypted, NONCE_BYTES, encrypted.length - NONCE_BYTES);
            return Cpf.parse(new String(digits, StandardCharsets.US_ASCII))
                    .map(Cpf::masked)
                    .orElseThrow(this::unreadable);
        } catch (GeneralSecurityException refused) {
            throw unreadable();
        }
    }

    private Cipher cipher(int mode, byte[] nonce, int offset, UUID accountId, int keyVersion)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(mode, encryptionKey, new GCMParameterSpec(TAG_BYTES * Byte.SIZE, nonce, offset, NONCE_BYTES));
        cipher.updateAAD((PURPOSE + "|" + accountId + "|" + keyVersion).getBytes(StandardCharsets.US_ASCII));
        return cipher;
    }

    private CpfUnreadableException unreadable() {
        onUnreadable.run();
        return new CpfUnreadableException();
    }

    /** Never a key. */
    @Override
    public String toString() {
        return "CpfVault[hidden]";
    }
}
