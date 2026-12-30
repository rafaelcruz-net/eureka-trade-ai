package com.memetrade.identity.domain.login;

import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.identity.domain.session.OpenedSession;
import java.time.Duration;
import java.util.List;

/** Result of a verification; a refusal is an outcome of the operation, not a rollback (BR1.6). */
public sealed interface VerificationOutcome {

    record Accepted(OpenedSession session) implements VerificationOutcome {}

    record Rejected(RejectionReason reason) implements VerificationOutcome {

        /** The administrator wallet gets 403 FORBIDDEN_ROLE; every other refusal is 401. */
        public boolean forbiddenRole() {
            return reason == RejectionReason.ADMIN_WALLET;
        }
    }

    /**
     * 261229-cadastro-usuario (F3 step c): the registration is missing or has wrong fields, named as in the body of the
     * route. The message was not touched and there is no event, so the person corrects without signing again.
     */
    record InvalidRegistration(List<FieldProblem> fields) implements VerificationOutcome {
        public InvalidRegistration {
            fields = List.copyOf(fields);
        }
    }

    /** 261229-cadastro-usuario (F3 step j): too many creations with this invitation; the message is spent, no event. */
    record AttemptsExhausted(Duration retryAfter) implements VerificationOutcome {}
}
