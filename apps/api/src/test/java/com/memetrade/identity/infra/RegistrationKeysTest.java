package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.actuate.endpoint.SanitizableData;

/**
 * 261229-cadastro-usuario U1, Step 7, written before the code (BR5.2; NFR1.6; SD-4): each key missing, short, malformed
 * or repeated, with the registration on and off; the message names the variable and never shows the value.
 */
class RegistrationKeysTest {

    private static final String DIGEST = key("digest-key", 32);
    private static final String CPF = key("cpf-key", 32);
    private static final String CPF_HMAC = key("cpf-hmac-key", 32);
    private static final String ACCESS = key("access-key", 48);
    private static final String AUDIT = "test-only-wallet-hmac-key-not-a-secret-0000";

    private static final String DIGEST_VARIABLE = "MEMETRADE_REQUEST_DIGEST_HMAC_KEY";
    private static final String CPF_VARIABLE = "MEMETRADE_REGISTRATION_CPF_KEY";
    private static final String CPF_HMAC_VARIABLE = "MEMETRADE_REGISTRATION_CPF_HMAC_KEY";

    @Test
    void acceptsTheThreeKeysAndGivesTheirBytes() {
        RegistrationKeys keys = read(true, DIGEST, CPF, CPF_HMAC);
        assertThat(keys.requestDigestKey()).isEqualTo(Base64.getDecoder().decode(DIGEST));
        assertThat(keys.cpfKey()).isEqualTo(Base64.getDecoder().decode(CPF));
        assertThat(keys.cpfHmacKey()).isEqualTo(Base64.getDecoder().decode(CPF_HMAC));
        assertThat(keys.toString()).isEqualTo("RegistrationKeys[hidden]");
    }

    /** With the registration off only the key of the digest counts (F6, BR5.1). */
    @Test
    void theKeysOfTheCpfAreNotReadWithTheRegistrationOff() {
        assertThatCode(() -> read(false, DIGEST, null, "")).doesNotThrowAnyException();
        assertThatCode(() -> read(false, DIGEST, "not base64!", DIGEST)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "c2hvcnQ=", "***not-base64-value***"})
    void theDigestKeyIsAlwaysRequired(String wrong) {
        assertRefused(false, wrong, CPF, CPF_HMAC, DIGEST_VARIABLE, wrong);
        assertRefused(true, wrong, CPF, CPF_HMAC, DIGEST_VARIABLE, wrong);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "c2hvcnQ=", "***not-base64-value***"})
    void theTwoKeysOfTheCpfAreRequiredWithTheRegistrationOn(String wrong) {
        assertRefused(true, DIGEST, wrong, CPF_HMAC, CPF_VARIABLE, wrong);
        assertRefused(true, DIGEST, CPF, wrong, CPF_HMAC_VARIABLE, wrong);
    }

    @Test
    void theEncryptionKeyHasExactly32BytesAndTheOthers32OrMore() {
        assertRefused(true, DIGEST, key("cpf-key", 33), CPF_HMAC, CPF_VARIABLE, key("cpf-key", 33));
        assertRefused(true, DIGEST, CPF, key("cpf-hmac-key", 31), CPF_HMAC_VARIABLE, key("cpf-hmac-key", 31));
        assertThatCode(() -> read(true, key("digest-key", 64), CPF, key("cpf-hmac-key", 64)))
                .doesNotThrowAnyException();
    }

    @Test
    void noKeyIsEqualToAnother() {
        assertRefused(true, CPF, CPF, CPF_HMAC, CPF_VARIABLE, CPF);
        assertRefused(true, DIGEST, CPF, CPF, CPF_HMAC_VARIABLE, CPF);
        assertRefused(true, DIGEST, CPF, DIGEST, CPF_HMAC_VARIABLE, DIGEST);
    }

    @Test
    void noKeyIsEqualToTheAccessTokenKeyOrToTheAuditKey() {
        assertRefused(true, ACCESS, CPF, CPF_HMAC, DIGEST_VARIABLE, ACCESS);
        assertRefused(true, DIGEST, CPF, ACCESS, CPF_HMAC_VARIABLE, ACCESS);
        // The audit key is a text in UTF-8, so the same bytes in Base64 are the same key.
        String audit = Base64.getEncoder().encodeToString(AUDIT.getBytes(StandardCharsets.UTF_8));
        assertRefused(true, DIGEST, CPF, audit, CPF_HMAC_VARIABLE, audit);
        // And a key written with the very same characters as the audit key is refused too.
        assertThatThrownBy(() -> RegistrationKeys.read(properties(true, DIGEST, CPF, CPF_HMAC), ACCESS, CPF))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CPF_VARIABLE);
    }

    /** SD-4: the management page hides the three values, by property and by variable. */
    @Test
    void theManagementPageHidesTheThreeValues() {
        RegistrationKeySanitizer sanitizer = new RegistrationKeySanitizer();
        for (String name : new String[] {
            "memetrade.registration.request-digest-hmac-key",
            "memetrade.registration.requestDigestHmacKey",
            "memetrade.registration.cpf-key",
            "memetrade.registration.cpfKey",
            "memetrade.registration.cpf-hmac-key",
            DIGEST_VARIABLE,
            CPF_VARIABLE,
            CPF_HMAC_VARIABLE
        }) {
            assertThat(sanitizer.apply(new SanitizableData(null, name, "value")).getValue())
                    .as(name)
                    .isEqualTo(SanitizableData.SANITIZED_VALUE);
        }
        assertThat(sanitizer
                        .apply(new SanitizableData(null, "memetrade.registration.enabled", "true"))
                        .getValue())
                .isEqualTo("true");
        assertThat(sanitizer.apply(new SanitizableData(null, null, "x")).getValue())
                .isEqualTo("x");
    }

    @Test
    void theSettingsNeverShowTheKeysAndTheLimitsHaveBounds() {
        assertThat(properties(true, DIGEST, CPF, CPF_HMAC).toString())
                .contains("enabled=true")
                .doesNotContain(DIGEST, CPF, CPF_HMAC);
        RegistrationProperties defaults = new RegistrationProperties(null, null, null, null, null, null);
        assertThat(defaults.enabled()).isFalse();
        assertThat(defaults.checkRateLimitPerMinute()).isEqualTo(10);
        assertThat(defaults.inviteAttemptsPerHour()).isEqualTo(5);
        assertThatThrownBy(() -> new RegistrationProperties(null, 0, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("REGISTRATION_CHECK_RATE_LIMIT_PER_MINUTE");
        assertThatThrownBy(() -> new RegistrationProperties(null, null, 100_001, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invite-attempts-per-hour");
    }

    private static void assertRefused(
            boolean enabled, String digest, String cpf, String cpfHmac, String variable, String value) {
        assertThatThrownBy(() -> read(enabled, digest, cpf, cpfHmac))
                .isInstanceOf(IllegalStateException.class)
                .hasNoCause()
                .satisfies(refusal -> {
                    assertThat(refusal.getMessage()).startsWith(variable + " ");
                    if (value != null && !value.isBlank()) {
                        assertThat(refusal.getMessage()).doesNotContain(value);
                    }
                });
    }

    private static RegistrationKeys read(boolean enabled, String digest, String cpf, String cpfHmac) {
        return RegistrationKeys.read(properties(enabled, digest, cpf, cpfHmac), ACCESS, AUDIT);
    }

    private static RegistrationProperties properties(boolean enabled, String digest, String cpf, String cpfHmac) {
        return new RegistrationProperties(enabled, null, null, digest, cpf, cpfHmac);
    }

    private static String key(String text, int bytes) {
        String padded = (text + "-".repeat(bytes)).substring(0, bytes);
        return Base64.getEncoder().encodeToString(padded.getBytes(StandardCharsets.US_ASCII));
    }
}
