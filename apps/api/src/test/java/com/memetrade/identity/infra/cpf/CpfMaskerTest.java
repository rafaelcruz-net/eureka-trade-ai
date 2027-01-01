package com.memetrade.identity.infra.cpf;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.testsupport.TestCpfs;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

/**
 * 261229-cadastro-usuario U6, Step 3, written before the code (BR4.3, BR5.1; NFR1.2, NFR8.8, NFR8.10, NFR10.3; SD-4):
 * the mask of a stored CPF never fails, with the registration on (the vault) or off (only the key of the encryption).
 */
class CpfMaskerTest {

    private static final UUID ACCOUNT = UUID.fromString("0b6cf0a4-4d3a-4a58-9d5d-5a0f8f0a0001");
    private static final UUID OTHER_ACCOUNT = UUID.fromString("0b6cf0a4-4d3a-4a58-9d5d-5a0f8f0a0002");
    private static final String MIDDLE = "***." + TestCpfs.punctuated(1).substring(4, 11) + "-**";

    private final AtomicInteger failures = new AtomicInteger();
    private final ProtectedCpf stored =
            vault("a").protect(ACCOUNT, Cpf.parse(TestCpfs.number(1)).orElseThrow());
    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void listen() {
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void stopListening() {
        root.detachAppender(logs);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aCpfThatCanBeReadShowsOnlyTheSixDigitsOfTheMiddle(boolean on) {
        assertThat(masker(on, "a").mask(ACCOUNT, stored)).isEqualTo(MIDDLE);
        assertThat(failures).hasValue(0);
        assertThat(logs.list).isEmpty();
    }

    /** NFR8.10: a changed value, another account, another key or an unknown version cover everything and are counted. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aCpfThatCannotBeReadIsWhollyCoveredAndCountedOnce(boolean on) {
        byte[] changed = stored.encrypted();
        changed[20] ^= 1;

        assertThat(masker(on, "a").mask(ACCOUNT, new ProtectedCpf(changed, 1, stored.fingerprint())))
                .isEqualTo(CpfMasker.FULL_MASK)
                .isEqualTo("***.***.***-**");
        assertThat(masker(on, "a").mask(OTHER_ACCOUNT, stored)).isEqualTo(CpfMasker.FULL_MASK);
        assertThat(masker(on, "b").mask(ACCOUNT, stored)).isEqualTo(CpfMasker.FULL_MASK);
        assertThat(masker(on, "a").mask(ACCOUNT, new ProtectedCpf(stored.encrypted(), 2, stored.fingerprint())))
                .isEqualTo(CpfMasker.FULL_MASK);
        assertThat(masker(on, "a").mask(ACCOUNT, new ProtectedCpf(new byte[3], 1, stored.fingerprint())))
                .isEqualTo(CpfMasker.FULL_MASK);
        assertThat(failures).hasValue(5);
    }

    /** NFR10.3: the line has what the runbook needs to tell one damaged value from a wrong key, and nothing else. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void eachFailureWritesOneWarningWithTheAccountAndTheVersionOfTheKey(boolean on) {
        masker(on, "b").mask(ACCOUNT, stored);

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.WARN);
            assertThat(line.getFormattedMessage())
                    .isEqualTo("A stored CPF cannot be read: accountId=" + ACCOUNT + ", keyVersion=1");
            assertThat(line.getThrowableProxy()).isNull();
        });
    }

    /** BR5.1: without a key nothing can be read, which is not a failure. */
    @Test
    void withoutAKeyEverythingIsCoveredAndNothingIsCounted() {
        CpfMasker masker = new KeyOnlyCpfMasker(java.util.Optional.empty(), failures::incrementAndGet);

        assertThat(masker.mask(ACCOUNT, stored)).isEqualTo(CpfMasker.FULL_MASK);
        assertThat(failures).hasValue(0);
        assertThat(logs.list).isEmpty();
    }

    @Test
    void theStandardTextShowsNoKeyAndNoDigit() {
        for (CpfMasker masker : List.of(masker(true, "a"), masker(false, "a"))) {
            assertThat(masker.toString()).endsWith("CpfMasker[hidden]");
        }
    }

    private CpfMasker masker(boolean on, String key) {
        return on
                ? new VaultCpfMasker(vault(key))
                : new KeyOnlyCpfMasker(java.util.Optional.of(key(key)), failures::incrementAndGet);
    }

    private CpfVault vault(String encryption) {
        return new CpfVault(key(encryption), key("f"), new SecureRandom(), failures::incrementAndGet);
    }

    private static byte[] key(String letter) {
        return letter.repeat(32).getBytes(StandardCharsets.US_ASCII);
    }
}
