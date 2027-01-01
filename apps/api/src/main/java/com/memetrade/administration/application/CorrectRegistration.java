package com.memetrade.administration.application;

import com.memetrade.administration.domain.ActionReasonStore;
import com.memetrade.administration.domain.ActionReasonStore.Action;
import com.memetrade.administration.domain.ActionReasonStore.ActionReason;
import com.memetrade.administration.domain.ActionReasonText;
import com.memetrade.identity.api.CpfDigits;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.identity.api.RegistrationCorrections.Correction;
import com.memetrade.identity.api.RegistrationCorrections.Outcome;
import com.memetrade.identity.api.RegistrationCorrections.WrongField;
import com.memetrade.shared.config.ProcessRole;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The correction of a registration by an administrator (261229-cadastro-usuario U6, F4, RD-2), in at most two
 * transactions:
 *
 * <ol>
 *   <li>the first claims the key; the identity module holds the account, checks and writes the registration and its
 *       event; this module writes the reason; and the empty answer is stored. Anything else undoes it all, the claim of
 *       the key included;
 *   <li>only for an age or a CPF refused, the second writes the event of the refusal.
 * </ol>
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class CorrectRegistration {

    /**
     * What the administrator sent; {@code reason} is still raw. The standard text shows neither the reason nor a value
     * of the person.
     *
     * @param bodyDigest the mark of the body, from {@link RegistrationCorrections#digestOf}
     */
    public record Command(
            Principal administrator,
            UUID userId,
            Correction correction,
            String reason,
            IdempotencyKey key,
            String bodyDigest,
            String correlationId) {

        public Command {
            Objects.requireNonNull(administrator, "administrator");
            Objects.requireNonNull(userId, "userId");
            Objects.requireNonNull(correction, "correction");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(bodyDigest, "bodyDigest");
            Objects.requireNonNull(correlationId, "correlationId");
        }

        @Override
        public String toString() {
            return "Command[userId=" + userId + "]";
        }
    }

    private static final IdempotentResponse EMPTY_ANSWER = IdempotentResponse.fresh(204, null);

    private final TransactionTemplate transactions;
    private final RegistrationCorrections registrations;
    private final CpfDigits cpfs;
    private final ActionReasonStore reasons;
    private final IdempotencyGuard idempotency;
    private final Clock clock;

    public CorrectRegistration(
            TransactionTemplate transactions,
            RegistrationCorrections registrations,
            CpfDigits cpfs,
            ActionReasonStore reasons,
            IdempotencyGuard idempotency,
            Clock clock) {
        this.transactions = transactions;
        this.registrations = registrations;
        this.cpfs = cpfs;
        this.reasons = reasons;
        this.idempotency = idempotency;
        this.clock = clock;
    }

    /** @return the outcome; a repetition of an accepted call wrote nothing, so it is {@link Outcome.NothingChanged} */
    public Outcome correct(Command command) {
        // Written by the action below, which does not run when the key was already used.
        Outcome[] written = {new Outcome.NothingChanged()};
        try {
            transactions.executeWithoutResult(status -> idempotency.execute(request(command), () -> {
                written[0] = write(command);
                return IdempotentOutcome.of(EMPTY_ANSWER);
            }));
            return written[0];
        } catch (NotAccepted undone) {
            if (undone.outcome instanceof Outcome.Refused refused) {
                transactions.executeWithoutResult(status -> registrations.recordRefusal(
                        command.userId(), refused.reason(), command.administrator(), command.correlationId()));
            }
            return undone.outcome;
        }
    }

    private Outcome write(Command command) {
        ActionReasonText.Check reason = ActionReasonText.check(command.reason(), cpfs);
        List<WrongField> wrong = reason instanceof ActionReasonText.Check.Wrong problem
                ? List.of(new WrongField("reason", problem.message()))
                : List.of();
        Outcome outcome = registrations.correct(
                command.userId(), command.correction(), wrong, command.administrator(), command.correlationId());
        switch (outcome) {
            case Outcome.Corrected corrected -> record(command, corrected.tenantId(), reason);
            case Outcome.NothingChanged nothing -> {
                // BR2.2: there is nothing to give a reason for.
            }
            default -> throw new NotAccepted(outcome);
        }
        return outcome;
    }

    private void record(Command command, UUID tenantId, ActionReasonText.Check reason) {
        if (!(reason instanceof ActionReasonText.Check.Right right)) {
            throw new IllegalStateException("A correction was written without a reason");
        }
        reasons.record(new ActionReason(
                tenantId,
                command.userId(),
                Action.REGISTRATION_CORRECTED,
                right.reason(),
                command.administrator().userId(),
                clock.instant().truncatedTo(ChronoUnit.MICROS)));
    }

    private static IdempotencyRequest request(Command command) {
        return new IdempotencyRequest(
                IdempotentOperation.REGISTRATION_CORRECT,
                IdempotencyScope.authenticated(command.administrator(), IdempotentOperation.REGISTRATION_CORRECT),
                command.key(),
                command.bodyDigest());
    }

    /** Undoes the transaction and carries the outcome out of it; it is no failure, so it has no stack trace. */
    private static final class NotAccepted extends RuntimeException {

        private final transient Outcome outcome;

        private NotAccepted(Outcome outcome) {
            super("The correction was not accepted", null, false, false);
            this.outcome = outcome;
        }
    }
}
