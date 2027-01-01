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
import javax.crypto.Mac;
import javax.crypto.SecretKey;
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
 * A {@link Mac} is created per call, as the cipher of {@link CpfCipher}, because threads cannot share them (PD-3).
 */
public final class CpfVault implements CpfProtector {

    /** The version of the encryption key in use; this Unit knows only this one. */
    public static final int KEY_VERSION = 1;

    private static final String FINGERPRINT = "HmacSHA256";

    private final CpfCipher cipher;
    private final SecretKey fingerprintKey;
    private final SecureRandom random;
    private final Runnable onUnreadable;

    /** @param onUnreadable called once for each stored CPF that cannot be read (BR6.3) */
    public CpfVault(byte[] encryptionKey, byte[] fingerprintKey, SecureRandom random, Runnable onUnreadable) {
        this.cipher = new CpfCipher(encryptionKey);
        this.fingerprintKey = new SecretKeySpec(fingerprintKey, FINGERPRINT);
        this.random = Objects.requireNonNull(random, "random");
        this.onUnreadable = Objects.requireNonNull(onUnreadable, "onUnreadable");
    }

    @Override
    public ProtectedCpf protect(UUID accountId, Cpf cpf) {
        byte[] digits = cpf.revealForProtection().getBytes(StandardCharsets.US_ASCII);
        try {
            byte[] stored = cipher.seal(random, accountId, digits);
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
        return cipher.open(accountId, encrypted, keyVersion).map(Cpf::masked).orElseThrow(this::unreadable);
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
