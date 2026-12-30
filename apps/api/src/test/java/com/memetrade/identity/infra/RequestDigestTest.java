package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

/**
 * 261229-cadastro-usuario U1, Step 7, written before the code (BR3.6, SD-4, ADR-009): the digest of a request body with
 * a key, ready for the U4. Without the key, nobody can test CPFs against a stored digest.
 */
class RequestDigestTest {

    private static final byte[] KEY = "k".repeat(32).getBytes(StandardCharsets.US_ASCII);

    private final RequestDigest digest = new RequestDigest(KEY);

    @Test
    void theOrderOfTheMembersDoesNotMatterAndTheValuesDo() {
        String first = digest.ofJson(bytes("{\"a\":1,\"b\":{\"c\":\"x\",\"d\":[1,2]}}"));

        assertThat(digest.ofJson(bytes("{ \"b\": {\"d\":[1,2], \"c\":\"x\"}, \"a\": 1 }")))
                .isEqualTo(first);
        assertThat(digest.ofJson(bytes("{\"a\":1,\"b\":{\"c\":\"x\",\"d\":[2,1]}}")))
                .isNotEqualTo(first);
        assertThat(first).matches("[0-9a-f]{64}");
    }

    @Test
    void isTheHmacOfTheCanonicalBodyWithItsKey() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY, "HmacSHA256"));
        String expected = HexFormat.of().formatHex(mac.doFinal(bytes("{\"a\":1,\"b\":2}")));

        assertThat(digest.ofJson(bytes("{\"b\":2,\"a\":1}"))).isEqualTo(expected);
        assertThat(new RequestDigest("z".repeat(32).getBytes(StandardCharsets.US_ASCII))
                        .ofJson(bytes("{\"b\":2,\"a\":1}")))
                .isNotEqualTo(expected);
        assertThat(com.memetrade.identity.domain.idempotency.RequestDigest.ofJson(bytes("{\"b\":2,\"a\":1}")))
                .isNotEqualTo(expected);
    }

    @Test
    void aBodyThatIsNotJsonStillHasADigestAndTheTextShowsNoKey() {
        assertThat(digest.ofJson(bytes("{"))).matches("[0-9a-f]{64}").isNotEqualTo(digest.ofJson(new byte[0]));
        assertThat(digest.toString()).isEqualTo("RequestDigest[hidden]");
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
