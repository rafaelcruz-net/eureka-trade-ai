package com.memetrade.identity.infra.cpf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfUnreadableException;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.testsupport.TestCpfs;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * 261229-cadastro-usuario U1, Step 6, written before the code (BR3.1 to BR3.3; NFR1.1 to NFR1.5, NFR7.4; SD-3): the
 * encryption, the fingerprint and the mask of a CPF.
 */
class CpfVaultTest {

    private static final UUID ACCOUNT = UUID.fromString("0b6cf0a4-4d3a-4a58-9d5d-5a0f8f0a0001");
    private static final UUID OTHER_ACCOUNT = UUID.fromString("0b6cf0a4-4d3a-4a58-9d5d-5a0f8f0a0002");

    private final AtomicInteger failures = new AtomicInteger();
    private final CpfVault vault = vault("a", "f");
    private final Cpf cpf = Cpf.parse(TestCpfs.number(1)).orElseThrow();

    @Test
    void theSameCpfGivesTwoDifferentValuesAndNeverItsDigits() {
        ProtectedCpf first = vault.protect(ACCOUNT, cpf);
        ProtectedCpf second = vault.protect(ACCOUNT, cpf);

        assertThat(first.encrypted()).isNotEqualTo(second.encrypted());
        assertThat(first.keyVersion()).isEqualTo(1);
        // 12 random bytes, 11 encrypted digits and the tag of 16 bytes, in one column.
        assertThat(first.encrypted()).hasSize(12 + 11 + 16);
        assertThat(new String(first.encrypted(), StandardCharsets.ISO_8859_1)).doesNotContain(TestCpfs.number(1));
    }

    @Test
    void onlyTheMaskComesBack() {
        ProtectedCpf stored = vault.protect(ACCOUNT, Cpf.parse("111.444.777-35").orElseThrow());

        assertThat(vault.masked(ACCOUNT, stored.encrypted(), stored.keyVersion()))
                .isEqualTo("***.444.777-**");
        assertThat(failures).hasValue(0);
    }

    @Test
    void anyChangedByteIsRefused() {
        byte[] encrypted = vault.protect(ACCOUNT, cpf).encrypted();
        for (int position = 0; position < encrypted.length; position++) {
            byte[] changed = encrypted.clone();
            changed[position] ^= 1;
            assertUnreadable(vault, ACCOUNT, changed, 1);
        }
        assertThat(failures).hasValue(encrypted.length);
    }

    @Test
    void aValueOfAnotherAccountAnotherKeyOrAnUnknownVersionIsRefused() {
        ProtectedCpf stored = vault.protect(ACCOUNT, cpf);

        assertUnreadable(vault, OTHER_ACCOUNT, stored.encrypted(), 1);
        assertUnreadable(vault("b", "f"), ACCOUNT, stored.encrypted(), 1);
        assertUnreadable(vault, ACCOUNT, stored.encrypted(), 2);
        assertUnreadable(vault, ACCOUNT, stored.encrypted(), 0);
        assertUnreadable(vault, ACCOUNT, new byte[0], 1);
        assertUnreadable(vault, ACCOUNT, new byte[27], 1);
        assertThat(failures).hasValue(6);
    }

    /** RFC 4231 style vector: HMAC-SHA-256 computed outside the class, so the key and the input are the ones agreed. */
    @Test
    void theFingerprintIsTheHmacOfTheElevenDigitsWithItsOwnKey() throws Exception {
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(key("f"), "HmacSHA256"));
        String expected =
                HexFormat.of().formatHex(mac.doFinal(TestCpfs.number(1).getBytes(StandardCharsets.US_ASCII)));

        assertThat(vault.protect(ACCOUNT, cpf).fingerprint()).isEqualTo(expected);
        assertThat(vault.protect(
                                OTHER_ACCOUNT, Cpf.parse(TestCpfs.punctuated(1)).orElseThrow())
                        .fingerprint())
                .isEqualTo(expected);
        assertThat(vault("a", "g").protect(ACCOUNT, cpf).fingerprint()).isNotEqualTo(expected);
        assertThat(vault.protect(ACCOUNT, Cpf.parse(TestCpfs.number(2)).orElseThrow())
                        .fingerprint())
                .isNotEqualTo(expected);
    }

    @Test
    void theStandardTextShowsNoKey() {
        assertThat(vault.toString()).isEqualTo("CpfVault[hidden]");
    }

    /** NFR7.4: 1,000 CPFs protected after the warm-up, 5 ms each at most on average. */
    @Test
    void protectingCostsAtMostFiveMillisecondsOnAverage() {
        for (int n = 0; n < 200; n++) {
            vault.protect(ACCOUNT, cpf);
        }
        long start = System.nanoTime();
        for (int n = 0; n < 1_000; n++) {
            vault.protect(ACCOUNT, cpf);
        }
        assertThat(Duration.ofNanos((System.nanoTime() - start) / 1_000)).isLessThanOrEqualTo(Duration.ofMillis(5));
    }

    private void assertUnreadable(CpfVault reader, UUID account, byte[] encrypted, int version) {
        assertThatThrownBy(() -> reader.masked(account, encrypted, version))
                .isInstanceOf(CpfUnreadableException.class)
                .hasMessage("The stored CPF cannot be read.")
                .hasNoCause();
    }

    private CpfVault vault(String encryption, String fingerprint) {
        return new CpfVault(key(encryption), key(fingerprint), new SecureRandom(), failures::incrementAndGet);
    }

    private static byte[] key(String letter) {
        return letter.repeat(32).getBytes(StandardCharsets.US_ASCII);
    }
}
