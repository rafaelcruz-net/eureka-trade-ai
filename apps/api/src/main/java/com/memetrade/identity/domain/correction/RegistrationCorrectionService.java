package com.memetrade.identity.domain.correction;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.identity.api.RegistrationView;
import com.memetrade.identity.domain.registration.CheckedRegistration;
import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationReading;
import com.memetrade.identity.domain.registration.RegistrationRewrite;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.registration.StoredRegistration;
import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.AccountHold;
import com.memetrade.identity.domain.standing.GuestDirectory;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link RegistrationCorrections} (261229-cadastro-usuario U6, RD-2). The caller guides the transactions, because the
 * reason of the administrator is of another module; the hold of the account, the checks, the write and the events are
 * here. A correction never changes the standing of the account (NFR5.1).
 */
public class RegistrationCorrectionService implements RegistrationCorrections {

    /** What exists only with the registration on. */
    public record WhenOn(RegistrationRewrite rewrite, BodyMark digest) {}

    /** The mark of a body with the key of the module. */
    @FunctionalInterface
    public interface BodyMark {
        String of(byte[] body);
    }

    private final AdminAccess admins;
    private final GuestDirectory guests;
    private final AccountHold accounts;
    private final RegistrationReading reading;
    private final RegistrationStore registrations;
    private final RegistrationChecks checks;
    private final Optional<WhenOn> on;
    private final AuditEventPublisher audit;
    private final Clock clock;

    public RegistrationCorrectionService(
            AdminAccess admins,
            GuestDirectory guests,
            AccountHold accounts,
            RegistrationReading reading,
            RegistrationStore registrations,
            RegistrationChecks checks,
            Optional<WhenOn> on,
            AuditEventPublisher audit,
            Clock clock) {
        this.admins = admins;
        this.guests = guests;
        this.accounts = accounts;
        this.reading = reading;
        this.registrations = registrations;
        this.checks = checks;
        this.on = on;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public boolean enabled() {
        return on.isPresent();
    }

    @Override
    public Optional<RegistrationView> read(UUID userId, Principal administrator) {
        requireAdministrator(administrator);
        return on.flatMap(present -> guests.tenantOf(userId)).flatMap(tenant -> reading.find(tenant, userId));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Outcome correct(
            UUID userId,
            Correction correction,
            List<WrongField> alsoWrong,
            Principal administrator,
            String correlationId) {
        requireAdministrator(administrator);
        Optional<StoredRegistration> held =
                on.flatMap(present -> guests.tenantOf(userId)).flatMap(tenant -> held(tenant, userId));
        if (held.isEmpty()) {
            return new Outcome.NotFound();
        }
        StoredRegistration stored = held.get();
        if (stored.version() != correction.version()) {
            return new Outcome.Stale();
        }
        RegistrationChecks.Result checked = checks.checkCorrection(input(correction), stored);
        List<WrongField> wrong = new ArrayList<>();
        if (checked instanceof RegistrationChecks.Result.Invalid invalid) {
            for (FieldProblem problem : invalid.fields()) {
                wrong.add(new WrongField(problem.field(), problem.message()));
            }
        }
        wrong.addAll(alsoWrong);
        if (!wrong.isEmpty()) {
            return new Outcome.Invalid(wrong);
        }
        return switch (checked) {
            case RegistrationChecks.Result.Valid valid ->
                write(stored, valid.registration(), administrator, correlationId);
            case RegistrationChecks.Result.Underage underage -> new Outcome.Refused(Refusal.UNDERAGE);
            case RegistrationChecks.Result.Invalid impossible ->
                throw new IllegalStateException("A wrong field was not told");
            case RegistrationChecks.Result.EmailMismatch impossible ->
                throw new IllegalStateException("A correction compares no e-mail of an invitation");
        };
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordRefusal(UUID userId, Refusal reason, Principal administrator, String correlationId) {
        requireAdministrator(administrator);
        publish(
                userId,
                AuditActions.REGISTRATION_CORRECTION_REFUSED,
                Map.of("reason", reason.name()),
                administrator,
                correlationId);
    }

    @Override
    public String digestOf(byte[] body) {
        return on.orElseThrow(() -> new IllegalStateException("The registration is off"))
                .digest()
                .of(body);
    }

    /** The registration, read only after the account is held. */
    private Optional<StoredRegistration> held(UUID tenantId, UUID userId) {
        return accounts.holdExclusively(tenantId, userId)
                .filter(AccountFacts::inUse)
                .flatMap(account -> registrations.find(tenantId, userId));
    }

    private Outcome write(
            StoredRegistration stored, CheckedRegistration checked, Principal administrator, String correlationId) {
        return switch (on.orElseThrow().rewrite().write(stored, checked)) {
            case RegistrationRewrite.Outcome.Changed changed -> {
                publish(
                        stored.accountId(),
                        AuditActions.REGISTRATION_CORRECTED,
                        Map.of("fields", String.join(",", changed.fields())),
                        administrator,
                        correlationId);
                yield new Outcome.Corrected(stored.tenantId());
            }
            case RegistrationRewrite.Outcome.NothingChanged nothing -> new Outcome.NothingChanged();
            case RegistrationRewrite.Outcome.CpfInUse inUse -> new Outcome.Refused(Refusal.CPF_IN_USE);
        };
    }

    private void publish(
            UUID userId, String action, Map<String, String> details, Principal administrator, String correlationId) {
        audit.publish(AuditEventCommand.admin(
                administrator.userId(),
                action,
                "user:" + userId,
                correlationId,
                clock.instant().truncatedTo(ChronoUnit.MICROS),
                details));
    }

    private void requireAdministrator(Principal principal) {
        if (principal == null || !admins.isAdministrator(principal)) {
            throw new ApiException(ErrorCode.FORBIDDEN_ROLE, "Only an administrator can correct a registration.");
        }
    }

    private static RegistrationInput input(Correction correction) {
        return new RegistrationInput(
                correction.fullName(),
                correction.email(),
                correction.country(),
                correction.birthDate(),
                correction.cpf());
    }
}
