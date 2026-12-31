package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.domain.legal.ActiveLegalDocuments;
import com.memetrade.identity.domain.legal.DeploymentFields;
import com.memetrade.identity.domain.legal.LegalText;
import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.domain.ratelimit.AccountAttemptWindows;
import com.memetrade.identity.domain.registration.CpfProtector;
import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationEvents;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.standing.AccountHold;
import com.memetrade.testsupport.AbstractPostgresIT;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U1, Step 7, written before the code (BR5.1, BR5.2; NFR1.6 to NFR1.8; SD-4, F6): the start of
 * the api with the registration on and off, the policy in force and the worker without the keys.
 */
class RegistrationStartupTest {

    private static final String DIGEST = "dGVzdC1vbmx5LXJlcXVlc3QtZGlnZXN0LWtleS0wMDAx";
    private static final String CPF = "dGVzdC1vbmx5LWNwZi1lbmNyeXB0aW9uLWtleS0wMDI=";
    private static final String CPF_HMAC = "dGVzdC1vbmx5LWNwZi1maW5nZXJwcmludC1rZXktMDAz";

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RegistrationProperties.class)
    static class Settings {}

    @Test
    void offTheApiStartsWithTheDigestKeyOnlyAndHasNoVault() {
        api("v5")
                .withPropertyValues("memetrade.registration.request-digest-hmac-key=" + DIGEST)
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(RequestDigest.class);
                    assertThat(context).doesNotHaveBean(CpfProtector.class);
                });
    }

    @Test
    void offWithoutTheDigestKeyTheApiDoesNotStart() {
        api("v5").run(context -> assertThat(context)
                .hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageStartingWith("MEMETRADE_REQUEST_DIGEST_HMAC_KEY "));
    }

    @Test
    void onWithoutAKeyOfTheCpfTheApiDoesNotStart() {
        api("v6")
                .withPropertyValues(
                        "memetrade.registration.enabled=true",
                        "memetrade.registration.request-digest-hmac-key=" + DIGEST,
                        "memetrade.registration.cpf-key=" + CPF)
                .run(context -> assertThat(context)
                        .hasFailed()
                        .getFailure()
                        .rootCause()
                        .hasMessageStartingWith("MEMETRADE_REGISTRATION_CPF_HMAC_KEY ")
                        .hasMessageNotContaining(CPF));
    }

    @Test
    void onOutsideTheTestEnvironmentThePolicyV6OrLaterMustBeInForce() {
        on("v1", "v5").run(context -> assertThat(context)
                .hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageStartingWith("MEMETRADE_REGISTRATION_ENABLED ")
                .hasMessageContaining("v6")
                .hasMessageContaining("v5"));
        on("v5", "v6").run(context -> assertThat(context).hasNotFailed().hasSingleBean(CpfProtector.class));
        // The order is the one of the catalog, not the one of the name: v10 came after v6.
        on("v5", "v6", "v10").run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void onInTheTestEnvironmentAnyPolicyIsAccepted() {
        on("v5").withPropertyValues("spring.profiles.active=test")
                .run(context -> assertThat(context).hasNotFailed());
    }

    /** NFR1.8: the worker receives none of the keys and checks nothing. */
    @Test
    void theWorkerStartsWithTheRegistrationOnAndNoKey() {
        api("v5")
                .withPropertyValues("memetrade.process=worker", "memetrade.registration.enabled=true")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(RegistrationKeys.class);
                    assertThat(context).doesNotHaveBean(RequestDigest.class);
                    assertThat(context).doesNotHaveBean(CpfProtector.class);
                });
    }

    private static ApplicationContextRunner on(String... versions) {
        return api(versions)
                .withPropertyValues(
                        "memetrade.registration.enabled=true",
                        "memetrade.registration.request-digest-hmac-key=" + DIGEST,
                        "memetrade.registration.cpf-key=" + CPF,
                        "memetrade.registration.cpf-hmac-key=" + CPF_HMAC);
    }

    /** @param versions the history in force, oldest first; the last one is the current one */
    private static ApplicationContextRunner api(String... versions) {
        List<LegalVersion> history = new ArrayList<>();
        for (int i = 0; i < versions.length; i++) {
            history.add(
                    version(versions[i], Instant.parse("2026-01-01T00:00:00Z").plusSeconds(i)));
        }
        Collections.reverse(history);
        TermsCatalog catalog = mock(TermsCatalog.class);
        when(catalog.active())
                .thenReturn(new ActiveLegalDocuments(
                        history.getFirst(), true, mock(DeploymentFields.class), history, List.of()));
        return withWhatTheCompletionNeeds(new ApplicationContextRunner())
                .withUserConfiguration(Settings.class, RegistrationConfig.class)
                .withBean(TermsCatalog.class, () -> catalog)
                .withBean(Clock.class, Clock::systemUTC)
                .withBean(SecureRandom.class, SecureRandom::new)
                .withBean(RegistrationEvents.class, () -> mock(RegistrationEvents.class))
                .withBean(RegistrationStore.class, () -> mock(RegistrationStore.class))
                .withPropertyValues(
                        "memetrade.auth.access-token-signing-key=" + AbstractPostgresIT.TEST_SIGNING_KEY,
                        "memetrade.audit.wallet-hmac-key=test-only-wallet-hmac-key-not-a-secret-0000");
    }

    /** U4: the completion of who already has an account needs these with the registration on; none is under test here. */
    static ApplicationContextRunner withWhatTheCompletionNeeds(ApplicationContextRunner runner) {
        return runner.withBean(PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class))
                .withBean(AccountHold.class, () -> mock(AccountHold.class))
                .withBean(RefusalStore.class, () -> mock(RefusalStore.class))
                .withBean(AccountAttemptWindows.class, () -> mock(AccountAttemptWindows.class))
                .withBean(IdempotencyGuard.class, () -> mock(IdempotencyGuard.class))
                .withBean(AuditEventPublisher.class, () -> mock(AuditEventPublisher.class));
    }

    private static LegalVersion version(String name, Instant effectiveAt) {
        LegalText text = mock(LegalText.class);
        return new LegalVersion(name, effectiveAt, false, false, null, null, text, text, text, List.of());
    }
}
