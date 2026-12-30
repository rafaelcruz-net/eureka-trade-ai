package com.memetrade.identity.infra;

import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * The digest of a request body with a key (261229-cadastro-usuario BR3.6, SD-4, ADR-009): HMAC-SHA-256 of the canonical
 * JSON. A plain digest of a body with a CPF would let anyone who reads it test every CPF. The entrance by invitation
 * stores nothing for repetition, so the first user is the U4; this Unit only makes it ready and requires its key.
 */
public final class RequestDigest {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKey key;

    public RequestDigest(byte[] key) {
        this.key = new SecretKeySpec(key, ALGORITHM);
    }

    /** Lower-case hex of 64 characters; the order of the members of the JSON does not matter. */
    public String ofJson(byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of()
                    .formatHex(mac.doFinal(com.memetrade.identity.domain.idempotency.RequestDigest.canonical(body)));
        } catch (GeneralSecurityException missing) {
            throw new IllegalStateException(ALGORITHM + " is required by the Java platform", missing);
        }
    }

    /** Never the key. */
    @Override
    public String toString() {
        return "RequestDigest[hidden]";
    }
}
