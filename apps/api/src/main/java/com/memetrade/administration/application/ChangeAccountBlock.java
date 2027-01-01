package com.memetrade.administration.application;

import com.memetrade.administration.domain.ActionReasonStore;
import com.memetrade.administration.domain.ActionReasonStore.Action;
import com.memetrade.administration.domain.ActionReasonStore.ActionReason;
import com.memetrade.administration.domain.ActionReasonText;
import com.memetrade.bots.api.AccountBotRelease;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.CpfDigits;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.jdbc.LockTimeouts;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * An administrator blocks an account or takes the block away (261229-cadastro-usuario U7, F2, F3; RD-1, RD-2), in one
 * transaction: the key, the reason, the account with its row and event, the bots of an unblock, and the empty answer.
 * Anything that is not accepted undoes it all, the claim of the key included.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class ChangeAccountBlock {

    /**
     * What the administrator sent; {@code reason} is still raw and the standard text never shows it.
     *
     * @param bodyDigest the mark of the body with the id of the account, from {@code AccountBlocks.digestOf}
     */
    public record Command(
            Principal administrator,
            UUID userId,
            String reason,
            IdempotencyKey key,
            String bodyDigest,
            String correlationId) {

        public Command {
            Objects.requireNonNull(administrator, "administrator");
            Objects.requireNonNull(userId, "userId");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(bodyDigest, "bodyDigest");
            Objects.requireNonNull(correlationId, "correlationId");
        }

        @Override
        public String toString() {
            return "Command[userId=" + userId + "]";
        }
    }

    public sealed interface Outcome {

        record Changed() implements Outcome {}

        /** The account was already so, or the key was already used: nothing was written but the answer. */
        record NothingChanged() implements Outcome {}

        /** @param message what is wrong with the reason, never with a part of it */
        record WrongReason(String message) implements Outcome {}

        record NotFound() implements Outcome {}

        record AdministratorAccount() implements Outcome {}
    }

    private static final IdempotentResponse EMPTY_ANSWER = IdempotentResponse.fresh(204, null);

    private final TransactionTemplate transactions;
    private final AccountBlocks blocks;
    private final CpfDigits cpfs;
    private final AccountBotRelease bots;
    private final ActionReasonStore reasons;
    private final IdempotencyGuard idempotency;
    private final Clock clock;

    public ChangeAccountBlock(
            TransactionTemplate transactions,
            AccountBlocks blocks,
            CpfDigits cpfs,
            AccountBotRelease bots,
            ActionReasonStore reasons,
            IdempotencyGuard idempotency,
            Clock clock) {
        this.transactions = transactions;
        this.blocks = blocks;
        this.cpfs = cpfs;
        this.bots = bots;
        this.reasons = reasons;
        this.idempotency = idempotency;
        this.clock = clock;
    }

    /** The bots are neither stopped nor paused: what they may do is asked at each decision (BR1.7). */
    public Outcome block(Command command) {
        return change(
                command,
                IdempotentOperation.ADMIN_ACCOUNT_BLOCK,
                reason -> accepted(blocks.block(
                        command.userId(), reason.text(), command.administrator(), command.correlationId())));
    }

    /** BR2.4: the bots that ran come back paused, and only the person resumes them. */
    public Outcome unblock(Command command) {
        return change(command, IdempotentOperation.ADMIN_ACCOUNT_UNBLOCK, reason -> {
            AccountBlocks.Outcome outcome =
                    blocks.unblock(command.userId(), command.administrator(), command.correlationId());
            if (outcome instanceof AccountBlocks.Outcome.Changed changed) {
                bots.pauseForRelease(changed.tenantId(), command.userId());
                reasons.record(new ActionReason(
                        changed.tenantId(),
                        command.userId(),
                        Action.ACCOUNT_UNBLOCKED,
                        reason,
                        command.administrator().userId(),
                        clock.instant().truncatedTo(ChronoUnit.MICROS)));
            }
            return accepted(outcome);
        });
    }

    private Outcome change(Command command, IdempotentOperation operation, Function<ActionReasonText, Outcome> write) {
        // Written by the action below, which does not run when the key was already used.
        Outcome[] written = {new Outcome.NothingChanged()};
        IdempotencyRequest request = new IdempotencyRequest(
                operation,
                IdempotencyScope.authenticated(command.administrator(), operation),
                command.key(),
                command.bodyDigest());
        try {
            transactions.executeWithoutResult(status -> idempotency.execute(request, () -> {
                written[0] = write.apply(reasonOf(command));
                return IdempotentOutcome.of(EMPTY_ANSWER);
            }));
            return written[0];
        } catch (NotAccepted undone) {
            return undone.outcome;
        } catch (RuntimeException failure) {
            if (LockTimeouts.isLockTimeout(failure)) {
                throw new ApiException(
                        ErrorCode.LOCK_TIMEOUT, "The account is in use at this moment; nothing changed. Try again.");
            }
            throw failure;
        }
    }

    /** BR1.3: before the account is looked for, and also for one already in the state asked for. */
    private ActionReasonText reasonOf(Command command) {
        return switch (ActionReasonText.check(command.reason(), cpfs)) {
            case ActionReasonText.Check.Right right -> right.reason();
            case ActionReasonText.Check.Wrong wrong -> throw new NotAccepted(new Outcome.WrongReason(wrong.message()));
        };
    }

    private static Outcome accepted(AccountBlocks.Outcome outcome) {
        return switch (outcome) {
            case AccountBlocks.Outcome.Changed changed -> new Outcome.Changed();
            case AccountBlocks.Outcome.AlreadySo already -> new Outcome.NothingChanged();
            case AccountBlocks.Outcome.NotFound nobody -> throw new NotAccepted(new Outcome.NotFound());
            case AccountBlocks.Outcome.AdministratorAccount refused ->
                throw new NotAccepted(new Outcome.AdministratorAccount());
        };
    }

    /** Undoes the transaction and carries the outcome out of it; it is no failure, so it has no stack trace. */
    private static final class NotAccepted extends RuntimeException {

        private final transient Outcome outcome;

        private NotAccepted(Outcome outcome) {
            super("The change of the block was not accepted", null, false, false);
            this.outcome = outcome;
        }
    }
}
