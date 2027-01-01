package com.memetrade.identity.domain.change;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountStandingProblems;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.domain.ratelimit.AccountAttemptWindows;
import com.memetrade.identity.domain.registration.CheckedRegistration;
import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationRewrite;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.registration.StoredRegistration;
import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.AccountHold;
import java.time.Clock;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.support.TransactionOperations;

/**
 * The person changes the own registration (261229-cadastro-usuario U6, F2, RD-1), in at most two transactions:
 *
 * <ol>
 *   <li>the first claims the key, holds the account, reads the registration, compares the version and writes the new
 *       data, the event and the empty answer together. Everything that is not an acceptance undoes it, the claim of the
 *       key included;
 *   <li>only for the CPF of another account, the second writes the event of the refusal and nothing else: the
 *       registration of before is still the one that counts (BR1.5).
 * </ol>
 *
 * It never changes the standing of the account, and the counters of the completed and refused registrations never move
 * for it (NFR5.1, NFR10.4).
 */
public class RegistrationChange {

    /**
     * One submission. The birth date is not part of a change, so {@code input} has none (BR1.2).
     *
     * @param version the one the person was looking at
     * @param bodyDigest the mark of the body with a key, never a plain digest (ADR-009)
     */
    public record Submission(
            Principal person,
            RegistrationInput input,
            int version,
            IdempotencyKey key,
            String bodyDigest,
            String correlationId) {

        public Submission {
            Objects.requireNonNull(person, "person");
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(bodyDigest, "bodyDigest");
            Objects.requireNonNull(correlationId, "correlationId");
        }
    }

    /** What the person is told. */
    public sealed interface Result {

        /** Written, repeated or with nothing new to write. */
        record Saved() implements Result {}

        /** No account in use with a registration. */
        record NotFound() implements Result {}

        /** The data changed after the person opened them (BR1.3). */
        record Stale() implements Result {}

        record Invalid(List<FieldProblem> fields) implements Result {
            public Invalid {
                fields = List.copyOf(fields);
            }
        }

        /** The account used its attempts of the hour (BR1.7). */
        record Limited(Duration retryAfter) implements Result {}

        /** Told to the person with the neutral text: never that the CPF has an account (BR1.5). */
        record CpfInUse() implements Result {}
    }

    private static final IdempotentResponse EMPTY_ANSWER = IdempotentResponse.fresh(204, null);

    private final TransactionOperations transactions;
    private final AccountHold accounts;
    private final RegistrationStore registrations;
    private final RegistrationChecks checks;
    private final RegistrationRewrite rewrite;
    private final AccountAttemptWindows attempts;
    private final IdempotencyGuard idempotency;
    private final AuditEventPublisher audit;
    private final Clock clock;

    public RegistrationChange(
            TransactionOperations transactions,
            AccountHold accounts,
            RegistrationStore registrations,
            RegistrationChecks checks,
            RegistrationRewrite rewrite,
            AccountAttemptWindows attempts,
            IdempotencyGuard idempotency,
            AuditEventPublisher audit,
            Clock clock) {
        this.transactions = transactions;
        this.accounts = accounts;
        this.registrations = registrations;
        this.checks = checks;
        this.rewrite = rewrite;
        this.attempts = attempts;
        this.idempotency = idempotency;
        this.audit = audit;
        this.clock = clock;
    }

    public Result change(Submission submission) {
        try {
            transactions.executeWithoutResult(status -> idempotency.execute(request(submission), () -> {
                accept(submission);
                return IdempotentOutcome.of(EMPTY_ANSWER);
            }));
            return new Result.Saved();
        } catch (NotAccepted undone) {
            if (undone.result instanceof Result.CpfInUse) {
                transactions.executeWithoutResult(status ->
                        publish(submission, AuditActions.REGISTRATION_CHANGE_REFUSED, Map.of("reason", "CPF_IN_USE")));
            }
            return undone.result;
        }
    }

    private void accept(Submission submission) {
        Principal person = submission.person();
        StoredRegistration stored = held(person);
        if (stored.version() != submission.version()) {
            throw new NotAccepted(new Result.Stale());
        }
        CheckedRegistration checked =
                switch (checks.checkChange(submission.input(), stored)) {
                    case RegistrationChecks.Result.Valid valid -> valid.registration();
                    case RegistrationChecks.Result.Invalid invalid ->
                        throw new NotAccepted(new Result.Invalid(invalid.fields()));
                    case RegistrationChecks.Result.Underage underage -> throw notPartOfAChange();
                    case RegistrationChecks.Result.EmailMismatch mismatch -> throw notPartOfAChange();
                };
        // BR1.7: every submission with the right fields and version counts, an undone or useless one too.
        attempts.acquire(person.userId()).ifPresent(wait -> {
            throw new NotAccepted(new Result.Limited(wait));
        });
        switch (rewrite.write(stored, checked)) {
            case RegistrationRewrite.Outcome.Changed changed ->
                publish(
                        submission,
                        AuditActions.REGISTRATION_CHANGED,
                        Map.of("fields", String.join(",", changed.fields())));
            case RegistrationRewrite.Outcome.NothingChanged nothing -> {
                // BR2.2: right, and there is nothing to write.
            }
            case RegistrationRewrite.Outcome.CpfInUse inUse -> throw new NotAccepted(new Result.CpfInUse());
        }
    }

    /** The registration, read only after the account is held, so nobody writes between the version and the write. */
    private StoredRegistration held(Principal person) {
        Optional<AccountFacts> held =
                accounts.holdExclusively(person.tenantId(), person.userId()).filter(AccountFacts::inUse);
        // U7 (BR4.2): the gate asked before the account was held, and a block may have come in between.
        if (held.filter(AccountFacts::blocked).isPresent()) {
            throw AccountStandingProblems.blocked();
        }
        return held.flatMap(account -> registrations.find(person.tenantId(), person.userId()))
                .orElseThrow(() -> new NotAccepted(new Result.NotFound()));
    }

    private void publish(Submission submission, String action, Map<String, String> details) {
        Principal person = submission.person();
        audit.publish(AuditEventCommand.person(
                person.tenantId(),
                person.userId(),
                action,
                "user:" + person.userId(),
                submission.correlationId(),
                clock.instant().truncatedTo(ChronoUnit.MICROS),
                details));
    }

    private static IdempotencyRequest request(Submission submission) {
        return new IdempotencyRequest(
                IdempotentOperation.REGISTRATION_CHANGE,
                IdempotencyScope.authenticated(submission.person(), IdempotentOperation.REGISTRATION_CHANGE),
                submission.key(),
                submission.bodyDigest());
    }

    private static IllegalStateException notPartOfAChange() {
        return new IllegalStateException("A change compares neither the age nor the e-mail of an invitation");
    }

    /** Undoes the transaction and carries the answer out of it; it is no failure, so it has no stack trace. */
    private static final class NotAccepted extends RuntimeException {

        private final transient Result result;

        private NotAccepted(Result result) {
            super("The change was not accepted", null, false, false);
            this.result = result;
        }
    }
}
