package com.memetrade.identity.web;

import com.memetrade.identity.domain.registration.RegistrationEvents;
import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * The counters of the registration (261229-cadastro-usuario BR6.3, OD-1; NFR10.1 to NFR10.3). Every label exists with
 * zero from the start, with the registration on or off, so an alert never waits for the first value. No label carries a
 * person, a tenant or a value.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationMetrics implements RegistrationEvents {

    static final String COMPLETED = "memetrade.registrations.completed";
    static final String REFUSED = "memetrade.registrations.refused";
    static final String DECRYPT_FAILURES = "memetrade.registration.cpf.decrypt.failures";

    private final Counter completedByInvitation;
    private final Counter completedByExistingAccount;
    private final Map<Refusal, Counter> refusals = new EnumMap<>(Refusal.class);
    private final Counter decryptFailures;

    public RegistrationMetrics(MeterRegistry registry) {
        this.completedByInvitation = completed(registry, "invite");
        this.completedByExistingAccount = completed(registry, "existing");
        for (Refusal reason : Refusal.values()) {
            refusals.put(
                    reason,
                    Counter.builder(REFUSED)
                            .description("Registrations refused, by reason")
                            .tag("reason", reason.name().toLowerCase(Locale.ROOT))
                            .register(registry));
        }
        this.decryptFailures = Counter.builder(DECRYPT_FAILURES)
                .description("Stored CPFs that could not be read")
                .register(registry);
    }

    private static Counter completed(MeterRegistry registry, String path) {
        return Counter.builder(COMPLETED)
                .description("Registrations stored, by path")
                .tag("path", path)
                .register(registry);
    }

    @Override
    public void completedByInvitation() {
        completedByInvitation.increment();
    }

    @Override
    public void completedByExistingAccount() {
        completedByExistingAccount.increment();
    }

    @Override
    public void refused(Refusal reason) {
        refusals.get(reason).increment();
    }

    @Override
    public void cpfUnreadable() {
        decryptFailures.increment();
    }
}
