package com.memetrade.identity.infra;

import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.CpfDigits;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.identity.domain.change.RegistrationChange;
import com.memetrade.identity.domain.completion.RegistrationCompletion;
import com.memetrade.identity.domain.correction.RegistrationCorrectionService;
import com.memetrade.identity.domain.ratelimit.AccountAttemptWindows;
import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationEvents;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.domain.registration.RegistrationRewrite;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.standing.AccountBlockService;
import com.memetrade.identity.domain.standing.AccountBlockStore;
import com.memetrade.identity.domain.standing.AccountHold;
import com.memetrade.identity.domain.standing.GuestDirectory;
import com.memetrade.identity.infra.cpf.CpfVault;
import com.memetrade.identity.infra.cpf.KeyOnlyCpfMasker;
import com.memetrade.identity.infra.cpf.VaultCpfMasker;
import com.memetrade.shared.config.ProcessRole;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wires the registration of a person, only in the api process, and refuses to start with an incomplete configuration
 * (261229-cadastro-usuario BR5.1, BR5.2, SD-4, F6). The worker and the migration start without any of the keys.
 */
@Configuration(proxyBeanMethods = false)
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationConfig {

    /** The first version of the privacy policy that covers the registration. */
    static final String FIRST_POLICY_VERSION = "v6";

    /** The policy in force was checked by the start; a bean of its own so the integration tests can leave it out. */
    public record CheckedPolicy() {}

    /**
     * SD-4: outside the {@code test} profile the api does not start with the registration on and an earlier policy. The
     * history has the version in force and the earlier ones, by the date of the catalog, never by name: with v6 there,
     * the policy in force is v6 or a later one.
     */
    @Bean
    public CheckedPolicy registrationPolicyCheck(
            RegistrationProperties properties, TermsCatalog catalog, Environment environment) {
        if (properties.enabled() && !environment.acceptsProfiles(Profiles.of("test"))) {
            requirePolicy(catalog);
        }
        return new CheckedPolicy();
    }

    private static void requirePolicy(TermsCatalog catalog) {
        if (catalog.active().find(FIRST_POLICY_VERSION).isEmpty()) {
            throw new IllegalStateException("MEMETRADE_REGISTRATION_ENABLED needs the privacy policy "
                    + FIRST_POLICY_VERSION + " or later in force; the version in force is "
                    + catalog.active().current().version());
        }
    }

    @Bean
    public RegistrationKeys registrationKeys(
            RegistrationProperties properties,
            @Value("${memetrade.auth.access-token-signing-key:}") String accessTokenKey,
            @Value("${memetrade.audit.wallet-hmac-key:}") String auditKey) {
        return RegistrationKeys.read(properties, accessTokenKey, auditKey);
    }

    @Bean
    public RequestDigest requestDigest(RegistrationKeys keys) {
        return new RequestDigest(keys.requestDigestKey());
    }

    @Bean
    public RegistrationKeySanitizer registrationKeySanitizer() {
        return new RegistrationKeySanitizer();
    }

    @Bean
    public RegistrationChecks registrationChecks(Clock clock) {
        return new RegistrationChecks(clock);
    }

    /** SD-3: the vault exists only with the registration on. */
    @Bean
    @Conditional(WhenEnabled.class)
    public CpfVault cpfVault(RegistrationKeys keys, SecureRandom secureRandom, RegistrationEvents events) {
        return new CpfVault(keys.cpfKey(), keys.cpfHmacKey(), secureRandom, events::cpfUnreadable);
    }

    /** SD-4 of the U6: a mask in both states; with the registration off it knows only the key of the encryption. */
    @Bean
    public CpfMasker cpfMasker(ObjectProvider<CpfVault> vault, RegistrationKeys keys, RegistrationEvents events) {
        CpfVault on = vault.getIfAvailable();
        return on != null ? new VaultCpfMasker(on) : new KeyOnlyCpfMasker(keys.keyToMask(), events::cpfUnreadable);
    }

    @Bean
    public RegistrationReading registrationReading(RegistrationStore store, CpfMasker masker) {
        return new RegistrationReading(store, masker);
    }

    /** The creation of a registration, used by the entrance by invitation; it exists only with the registration on. */
    @Bean
    @Conditional(WhenEnabled.class)
    public RegistrationService registrationService(
            RegistrationChecks checks, RegistrationStore store, CpfVault vault, Clock clock) {
        return new RegistrationService(checks, store, vault, clock);
    }

    /** The registration of a person who already has an account (U4); it exists only with the registration on. */
    @Bean
    @Conditional(WhenEnabled.class)
    public RegistrationCompletion registrationCompletion(
            PlatformTransactionManager transactions,
            AccountHold accounts,
            RegistrationService registrations,
            RefusalStore refusals,
            AccountAttemptWindows attempts,
            IdempotencyGuard idempotency,
            AuditEventPublisher audit,
            RegistrationEvents events,
            Clock clock) {
        return new RegistrationCompletion(
                new TransactionTemplate(transactions),
                accounts,
                registrations,
                refusals,
                attempts,
                idempotency,
                audit,
                events,
                clock);
    }

    /** U6: the write of who changes or corrects a registration; it exists only with the registration on. */
    @Bean
    @Conditional(WhenEnabled.class)
    public RegistrationRewrite registrationRewrite(
            RegistrationStore store, CpfVault vault, CpfMasker masker, Clock clock) {
        return new RegistrationRewrite(store, vault, masker, clock);
    }

    /** The change of the registration by the person (U6); it exists only with the registration on. */
    @Bean
    @Conditional(WhenEnabled.class)
    public RegistrationChange registrationChange(
            PlatformTransactionManager transactions,
            AccountHold accounts,
            RegistrationStore registrations,
            RegistrationChecks checks,
            RegistrationRewrite rewrite,
            AccountAttemptWindows attempts,
            IdempotencyGuard idempotency,
            AuditEventPublisher audit,
            Clock clock) {
        return new RegistrationChange(
                new TransactionTemplate(transactions),
                accounts,
                registrations,
                checks,
                rewrite,
                attempts,
                idempotency,
                audit,
                clock);
    }

    /** The correction by an administrator (U6); with the registration off it answers that nobody has one. */
    @Bean
    public RegistrationCorrections registrationCorrections(
            AdminAccess admins,
            GuestDirectory guests,
            AccountHold accounts,
            RegistrationReading reading,
            RegistrationStore registrations,
            RegistrationChecks checks,
            ObjectProvider<RegistrationRewrite> rewrite,
            ObjectProvider<RequestDigest> digest,
            AuditEventPublisher audit,
            Clock clock) {
        return new RegistrationCorrectionService(
                admins,
                guests,
                accounts,
                reading,
                registrations,
                checks,
                Optional.ofNullable(rewrite.getIfAvailable())
                        .map(on -> new RegistrationCorrectionService.WhenOn(on, digest.getObject()::ofJson)),
                audit,
                clock);
    }

    /** U7: the block of an account; it works with the registration on and off. */
    @Bean
    public AccountBlocks accountBlocks(
            AdminAccess admins,
            AccountHold accounts,
            AccountBlockStore blocks,
            RequestDigest digest,
            AuditEventPublisher audit,
            Clock clock) {
        return new AccountBlockService(admins, accounts, blocks, digest::ofJson, audit, clock);
    }

    /** U6: the digits of a CPF, asked by a module that keeps free text. */
    @Bean
    public CpfDigits cpfDigits() {
        return text -> Cpf.parse(text).isPresent();
    }

    /** The switch, read with the same conversion of {@link RegistrationProperties}. */
    static class WhenEnabled implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return context.getEnvironment().getProperty("memetrade.registration.enabled", Boolean.class, false);
        }
    }
}
