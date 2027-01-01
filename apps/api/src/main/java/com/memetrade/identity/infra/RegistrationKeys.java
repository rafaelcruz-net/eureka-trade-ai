package com.memetrade.identity.infra;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The keys of the registration, read and checked once when the api starts (261229-cadastro-usuario BR5.2, NFR1.6, SD-4).
 * A key that is missing, malformed, too short or equal to another key of the api stops the start with the name of the
 * variable, never its value. After that only the vault of the CPF and the digest of the request receive them.
 */
public final class RegistrationKeys {

    static final String DIGEST_VARIABLE = "MEMETRADE_REQUEST_DIGEST_HMAC_KEY";
    static final String CPF_VARIABLE = "MEMETRADE_REGISTRATION_CPF_KEY";
    static final String CPF_HMAC_VARIABLE = "MEMETRADE_REGISTRATION_CPF_HMAC_KEY";

    private static final int KEY_BYTES = 32;
    private static final Logger LOG = LoggerFactory.getLogger(RegistrationKeys.class);

    private final byte[] requestDigestKey;
    private final byte[] cpfKey;
    private final byte[] cpfHmacKey;
    private final Optional<byte[]> keyToMask;

    private RegistrationKeys(byte[] requestDigestKey, byte[] cpfKey, byte[] cpfHmacKey, Optional<byte[]> keyToMask) {
        this.requestDigestKey = requestDigestKey;
        this.cpfKey = cpfKey;
        this.cpfHmacKey = cpfHmacKey;
        this.keyToMask = keyToMask;
    }

    /**
     * Off: only the key of the digest is required; the one of the encryption is used to mask, when it can be. On: the three, all different from each other and from the other keys.
     *
     * @param accessTokenKey the key of the access token, Base64, as configured
     * @param auditKey the key of the audit references, a text, as configured
     * @throws IllegalStateException naming the variable to correct
     */
    static RegistrationKeys read(RegistrationProperties properties, String accessTokenKey, String auditKey) {
        byte[] digest = decode(DIGEST_VARIABLE, properties.requestDigestHmacKey(), false);
        if (!properties.enabled()) {
            return new RegistrationKeys(digest, new byte[0], new byte[0], keyToMask(properties.cpfKey()));
        }
        List<byte[]> used = new ArrayList<>();
        addEveryReading(used, accessTokenKey);
        addEveryReading(used, auditKey);

        requireDifferent(DIGEST_VARIABLE, properties.requestDigestHmacKey(), digest, used);
        byte[] cpf = decode(CPF_VARIABLE, properties.cpfKey(), true);
        requireDifferent(CPF_VARIABLE, properties.cpfKey(), cpf, used);
        byte[] cpfHmac = decode(CPF_HMAC_VARIABLE, properties.cpfHmacKey(), false);
        requireDifferent(CPF_HMAC_VARIABLE, properties.cpfHmacKey(), cpfHmac, used);
        return new RegistrationKeys(digest, cpf, cpfHmac, Optional.of(cpf));
    }

    byte[] requestDigestKey() {
        return requestDigestKey.clone();
    }

    byte[] cpfKey() {
        return cpfKey.clone();
    }

    byte[] cpfHmacKey() {
        return cpfHmacKey.clone();
    }

    /** Off or on, the key that reads a stored CPF to mask it; empty when none can be used (U6, SD-4). */
    Optional<byte[]> keyToMask() {
        return keyToMask.map(byte[]::clone);
    }

    /** Off, a key that is missing or wrong never stops the start: the CPF is then shown wholly covered. */
    private static Optional<byte[]> keyToMask(String configured) {
        try {
            return Optional.of(decode(CPF_VARIABLE, configured, true));
        } catch (IllegalStateException unusable) {
            LOG.info(
                    "The registration is off and {} has no key that can be used; stored CPFs are shown wholly covered",
                    CPF_VARIABLE);
            return Optional.empty();
        }
    }

    private static byte[] decode(String variable, String configured, boolean exact) {
        String size = exact ? "exactly " + KEY_BYTES + " bytes" : "at least " + KEY_BYTES + " bytes";
        if (configured == null || configured.isBlank()) {
            throw new IllegalStateException(variable + " is required: Base64 of " + size);
        }
        byte[] key;
        try {
            key = Base64.getDecoder().decode(configured.trim());
        } catch (IllegalArgumentException malformed) {
            // The message of the decoder shows a character of the key, so it is not kept as the cause.
            throw new IllegalStateException(variable + " is not valid Base64; it must have " + size);
        }
        if (exact ? key.length != KEY_BYTES : key.length < KEY_BYTES) {
            throw new IllegalStateException(variable + " has the wrong size: Base64 of " + size);
        }
        return key;
    }

    private static void requireDifferent(String variable, String configured, byte[] key, List<byte[]> used) {
        byte[] text = configured.trim().getBytes(StandardCharsets.UTF_8);
        for (byte[] other : used) {
            if (MessageDigest.isEqual(other, key) || MessageDigest.isEqual(other, text)) {
                throw new IllegalStateException(
                        variable + " is equal to another key of the api; each key must be different");
            }
        }
        used.add(key);
    }

    /** The other keys have formats of their own, so the text and the decoded bytes both count as the same key. */
    private static void addEveryReading(List<byte[]> used, String configured) {
        if (configured == null || configured.isBlank()) {
            return;
        }
        used.add(configured.trim().getBytes(StandardCharsets.UTF_8));
        try {
            used.add(Base64.getDecoder().decode(configured.trim()));
        } catch (IllegalArgumentException notBase64) {
            // A key that is a plain text has only one reading, already added above.
            return;
        }
    }

    /** Never a key. */
    @Override
    public String toString() {
        return "RegistrationKeys[hidden]";
    }
}
