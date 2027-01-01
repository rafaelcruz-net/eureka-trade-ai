package com.memetrade.identity.domain.completion;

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
import com.memetrade.identity.api.UnauthenticatedException;
import com.memetrade.identity.domain.ratelimit.AccountAttemptWindows;
import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.registration.RefusalStore;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationEvents;
import com.memetrade.identity.domain.registration.RegistrationInput;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.AccountHold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.support.TransactionOperations;

/**
 * The registration of a person who already has an account (261229-cadastro-usuario U4, F1, RD-1), in at most two
 * transactions:
 *
 * <ol>
 *   <li>the first claims the key, holds the account, and writes the registration, the end of the refusal, the event and
 *       the empty answer together. Everything that is not an acceptance undoes it, the claim of the key included;
 *   <li>only for an age or a CPF refused, the second holds the account again, looks at it again and writes the refusal
 *       and its event.
 * </ol>
 *
 * The rules of the fields, of the age and of the CPF are the ones of the entrance by invitation (BR1.2). The metrics
 * move only after the commit.
 */
public class RegistrationCompletion {

    /** One submission; {@code bodyDigest} is the mark of the body with a key, never a plain digest (ADR-009). */
    public record Submission(
            Principal person, RegistrationInput input, IdempotencyKey key, String bodyDigest, String correlationId) {

        public Submission {
            Objects.requireNonNull(person, "person");
            Objects.requireNonNull(input, "input");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(bodyDigest, "bodyDigest");
            Objects.requireNonNull(correlationId, "correlationId");
        }
    }

    /** What the person is told; only {@link Completed} and {@link Refused} wrote something. */
    public sealed interface Result {

        record Completed() implements Result {}

        record AlreadyComplete() implements Result {}

        record Invalid(List<FieldProblem> fields) implements Result {
            public Invalid {
                fields = List.copyOf(fields);
            }
        }

        /** The account used its attempts of the hour (BR1.5). */
        record Limited(Duration retryAfter) implements Result {}

        record Refused(RegistrationRefusal reason) implements Result {}
    }

    private static final IdempotentResponse EMPTY_ANSWER = IdempotentResponse.fresh(204, null);

    private final TransactionOperations transactions;
    private final AccountHold accounts;
    private final RegistrationService registrations;
    private final RefusalStore refusals;
    private final AccountAttemptWindows attempts;
    private final IdempotencyGuard idempotency;
    private final AuditEventPublisher audit;
    private final RegistrationEvents events;
    private final Clock clock;

    public RegistrationCompletion(
            TransactionOperations transactions,
            AccountHold accounts,
            RegistrationService registrations,
            RefusalStore refusals,
            AccountAttemptWindows attempts,
            IdempotencyGuard idempotency,
            AuditEventPublisher audit,
            RegistrationEvents events,
            Clock clock) {
        this.transactions = transactions;
        this.accounts = accounts;
        this.registrations = registrations;
        this.refusals = refusals;
        this.attempts = attempts;
        this.idempotency = idempotency;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    /** @throws UnauthenticatedException when the account is out of use, as any other route answers to its session */
    public Result complete(Submission submission) {
        IdempotentResponse answer;
        try {
            answer = transactions.execute(status -> idempotency.execute(request(submission), () -> {
                accept(submission);
                return IdempotentOutcome.of(EMPTY_ANSWER);
            }));
        } catch (NotAccepted undone) {
            return settle(submission, undone.result);
        }
        if (!answer.replayed()) {
            events.completedByExistingAccount();
        }
        return new Result.Completed();
    }

    private void accept(Submission submission) {
        requireUnregistered(submission.person());
        switch (registrations.check(submission.input(), Optional.empty())) {
            case RegistrationChecks.Result.Invalid invalid ->
                throw new NotAccepted(new Result.Invalid(invalid.fields()));
            case RegistrationChecks.Result.Underage underage -> {
                countAttempt(submission.person());
                throw refused(RegistrationRefusal.UNDERAGE);
            }
            case RegistrationChecks.Result.EmailMismatch impossible -> throw comparedWithNothing();
            case RegistrationChecks.Result.Valid valid -> {
                countAttempt(submission.person());
                write(submission);
            }
        }
    }

    /** BR1.5: after the fields and before the age is told; an attempt undone afterwards still counts. */
    private void countAttempt(Principal person) {
        attempts.acquire(person.userId()).ifPresent(wait -> {
            throw new NotAccepted(new Result.Limited(wait));
        });
    }

    private void write(Submission submission) {
        Principal person = submission.person();
        switch (registrations.create(person.tenantId(), person.userId(), submission.input(), Optional.empty())) {
            case RegistrationService.Creation.Created created -> {
                refusals.erase(person.tenantId(), person.userId());
                publish(submission, AuditActions.REGISTRATION_COMPLETED, Map.of());
            }
            case RegistrationService.Creation.CpfInUse inUse -> throw refused(RegistrationRefusal.CPF_IN_USE);
            case RegistrationService.Creation.AlreadyComplete already -> throw alreadyComplete();
            // The clock may pass midnight, or a birthday, between the two checks.
            case RegistrationService.Creation.Underage underage -> throw refused(RegistrationRefusal.UNDERAGE);
            case RegistrationService.Creation.Invalid invalid ->
                throw new NotAccepted(new Result.Invalid(invalid.fields()));
            case RegistrationService.Creation.EmailMismatch impossible -> throw comparedWithNothing();
        }
    }

    /** After the first transaction was undone. */
    private Result settle(Submission submission, Result result) {
        if (result instanceof Result.Invalid) {
            events.refused(RegistrationEvents.Refusal.VALIDATION);
        }
        if (!(result instanceof Result.Refused refused)) {
            return result;
        }
        try {
            transactions.executeWithoutResult(status -> refuse(submission, refused.reason()));
        } catch (NotAccepted completedMeanwhile) {
            return completedMeanwhile.result;
        }
        events.refused(
                switch (refused.reason()) {
                    case UNDERAGE -> RegistrationEvents.Refusal.UNDERAGE;
                    case CPF_IN_USE -> RegistrationEvents.Refusal.CPF_IN_USE;
                });
        return refused;
    }

    private void refuse(Submission submission, RegistrationRefusal reason) {
        Principal person = submission.person();
        requireUnregistered(person);
        refusals.save(person.tenantId(), person.userId(), reason, now());
        publish(submission, AuditActions.REGISTRATION_REFUSED, Map.of("reason", reason.name()));
    }

    private void requireUnregistered(Principal person) {
        AccountFacts account = accounts.holdExclusively(person.tenantId(), person.userId())
                .filter(AccountFacts::inUse)
                .orElseThrow(UnauthenticatedException::new);
        // U7 (BR4.2): the gate asked before the account was held, and a block may have come in between.
        if (account.blocked()) {
            throw AccountStandingProblems.blocked();
        }
        if (account.registered()) {
            throw alreadyComplete();
        }
    }

    private void publish(Submission submission, String action, Map<String, String> details) {
        Principal person = submission.person();
        audit.publish(AuditEventCommand.person(
                person.tenantId(),
                person.userId(),
                action,
                "user:" + person.userId(),
                submission.correlationId(),
                now(),
                details));
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private static IdempotencyRequest request(Submission submission) {
        return new IdempotencyRequest(
                IdempotentOperation.REGISTRATION_COMPLETE,
                IdempotencyScope.authenticated(submission.person(), IdempotentOperation.REGISTRATION_COMPLETE),
                submission.key(),
                submission.bodyDigest());
    }

    private static NotAccepted refused(RegistrationRefusal reason) {
        return new NotAccepted(new Result.Refused(reason));
    }

    private static NotAccepted alreadyComplete() {
        return new NotAccepted(new Result.AlreadyComplete());
    }

    private static IllegalStateException comparedWithNothing() {
        return new IllegalStateException("No e-mail was given to compare with");
    }

    /** Undoes the transaction and carries the answer out of it; it is no failure, so it has no stack trace. */
    private static final class NotAccepted extends RuntimeException {

        private final transient Result result;

        private NotAccepted(Result result) {
            super("The registration was not accepted", null, false, false);
            this.result = result;
        }
    }
}
