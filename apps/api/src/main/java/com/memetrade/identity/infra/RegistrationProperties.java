package com.memetrade.identity.infra;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the registration of a person ({@code memetrade.registration}, 261229-cadastro-usuario U1; BR4.3, BR4.4,
 * BR5.1, SD-2, SD-4). The limits are checked here, in every process; the three keys are only carried, because the worker
 * starts without them: {@link RegistrationKeys} checks them in the api process.
 *
 * @param enabled the switch of the registration, off by default ({@code MEMETRADE_REGISTRATION_ENABLED})
 * @param checkRateLimitPerMinute checks of one origin in a minute (10; raised only by the test and load environments)
 * @param inviteAttemptsPerHour creations of one invitation in an hour that reach the CPF (5)
 * @param requestDigestHmacKey key of the digest of a request body ({@code MEMETRADE_REQUEST_DIGEST_HMAC_KEY}, Base64)
 * @param cpfKey key of the encryption of the CPF ({@code MEMETRADE_REGISTRATION_CPF_KEY}, Base64)
 * @param cpfHmacKey key of the fingerprint of the CPF ({@code MEMETRADE_REGISTRATION_CPF_HMAC_KEY}, Base64)
 */
@ConfigurationProperties(prefix = "memetrade.registration")
public record RegistrationProperties(
        Boolean enabled,
        Integer checkRateLimitPerMinute,
        Integer inviteAttemptsPerHour,
        String requestDigestHmacKey,
        String cpfKey,
        String cpfHmacKey) {

    public static final int DEFAULT_CHECK_RATE_LIMIT_PER_MINUTE = 10;
    public static final int DEFAULT_INVITE_ATTEMPTS_PER_HOUR = 5;

    /** Upper bound of the two limits, like the other limiters. */
    public static final int MAX_LIMIT = 100_000;

    public RegistrationProperties {
        enabled = enabled != null && enabled;
        checkRateLimitPerMinute =
                checkRateLimitPerMinute == null ? DEFAULT_CHECK_RATE_LIMIT_PER_MINUTE : checkRateLimitPerMinute;
        inviteAttemptsPerHour =
                inviteAttemptsPerHour == null ? DEFAULT_INVITE_ATTEMPTS_PER_HOUR : inviteAttemptsPerHour;
        requireLimit(
                checkRateLimitPerMinute,
                "memetrade.registration.check-rate-limit-per-minute (REGISTRATION_CHECK_RATE_LIMIT_PER_MINUTE)");
        requireLimit(inviteAttemptsPerHour, "memetrade.registration.invite-attempts-per-hour");
    }

    private static void requireLimit(int value, String name) {
        if (value < 1 || value > MAX_LIMIT) {
            throw new IllegalArgumentException(name + " must be between 1 and " + MAX_LIMIT);
        }
    }

    /** Never the keys. */
    @Override
    public String toString() {
        return "RegistrationProperties[enabled=" + enabled + ", checkRateLimitPerMinute=" + checkRateLimitPerMinute
                + ", inviteAttemptsPerHour=" + inviteAttemptsPerHour + ", keys=******]";
    }
}
