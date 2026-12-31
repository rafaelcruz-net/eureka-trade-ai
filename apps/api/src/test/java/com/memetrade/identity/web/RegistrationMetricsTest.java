package com.memetrade.identity.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.login.InviteAccountCreation;
import com.memetrade.identity.domain.login.LoginVerificationService.VerifyCommand;
import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationEvents.Refusal;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.StoredRegistration;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.testsupport.TestCpfs;
import io.micrometer.core.instrument.Meter;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261229-cadastro-usuario U1, Step 17 (BR3.4, BR6.3, OD-1; NFR4.1, NFR10.1): the counters exist with zero from the start
 * with closed labels, and no object that carries a registration shows a value of the person as text.
 */
class RegistrationMetricsTest {

    private final PrometheusMeterRegistry registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

    @Test
    void everySeriesExistsWithZeroFromTheStart() {
        new RegistrationMetrics(registry);

        assertThat(registry.scrape())
                .contains("memetrade_registrations_completed_total{path=\"invite\"} 0.0")
                .contains("memetrade_registrations_completed_total{path=\"existing\"} 0.0")
                .contains("memetrade_registrations_refused_total{reason=\"validation\"} 0.0")
                .contains("memetrade_registrations_refused_total{reason=\"underage\"} 0.0")
                .contains("memetrade_registrations_refused_total{reason=\"email_mismatch\"} 0.0")
                .contains("memetrade_registrations_refused_total{reason=\"cpf_in_use\"} 0.0")
                .contains("memetrade_registration_cpf_decrypt_failures_total 0.0");
    }

    @Test
    void eachEventMovesOnlyItsSeriesAndCreatesNoLabel() {
        RegistrationMetrics metrics = new RegistrationMetrics(registry);
        List<Meter.Id> before = registry.getMeters().stream().map(Meter::getId).toList();

        metrics.completedByInvitation();
        metrics.refused(Refusal.UNDERAGE);
        metrics.refused(Refusal.UNDERAGE);
        metrics.cpfUnreadable();

        assertThat(registry.scrape())
                .contains("memetrade_registrations_completed_total{path=\"invite\"} 1.0")
                .contains("memetrade_registrations_refused_total{reason=\"underage\"} 2.0")
                .contains("memetrade_registrations_refused_total{reason=\"cpf_in_use\"} 0.0")
                .contains("memetrade_registration_cpf_decrypt_failures_total 1.0");
        assertThat(registry.getMeters().stream().map(Meter::getId))
                .containsExactlyInAnyOrderElementsOf(before)
                .allSatisfy(id -> assertThat(id.getTags()).hasSizeLessThanOrEqualTo(1));
    }

    @Test
    void noObjectThatCarriesARegistrationShowsAValue() {
        String name = "Sondagem Inventada";
        String email = "sondagem8213@example.test";
        String cpf = TestCpfs.number(77);
        RegistrationInput input = new RegistrationInput(name, email, "BR", "1987-04-13", cpf);
        RegistrationChecks checks =
                new RegistrationChecks(Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC));
        Instant now = Instant.parse("2026-12-29T12:00:00Z");
        ProtectedCpf hidden = new ProtectedCpf(new byte[] {77, 78, 79}, 1, "ab".repeat(32));

        List<Object> carriers = List.of(
                input,
                new RegistrationBody(name, email, "BR", "1987-04-13", cpf),
                checks.check(input, EmailAddress.parse(email)),
                hidden,
                new StoredRegistration(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        name,
                        email,
                        "BR",
                        LocalDate.parse("1987-04-13"),
                        Optional.of(hidden),
                        1,
                        now,
                        now),
                new VerifyCommand("wallet", "message", "signature", "PHANTOM", "corr", "code", "v1", input),
                new InviteAccountCreation.Request("wallet", "PHANTOM", "code", "v1", "corr", input));

        assertThat(carriers).allSatisfy(carrier -> assertThat(carrier.toString())
                .doesNotContain(name, "Sondagem", email, cpf, "1987", "abab", "77, 78"));
        assertThat(Cpf.parse(cpf).orElseThrow().toString()).doesNotContain(cpf).doesNotContain(cpf.substring(0, 3));
    }
}
