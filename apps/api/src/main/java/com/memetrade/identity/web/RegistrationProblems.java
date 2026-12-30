package com.memetrade.identity.web;

import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * The refusals of a registration, the same in the check and in the creation (261229-cadastro-usuario C1). Every text is
 * fixed: no answer repeats a value, shows the e-mail of the invitation or says that a CPF has an account.
 */
final class RegistrationProblems {

    private RegistrationProblems() {}

    static List<FieldViolation> violations(List<FieldProblem> fields) {
        return fields.stream()
                .map(problem -> new FieldViolation(problem.field(), problem.message()))
                .toList();
    }

    static ApiException invalidFields(List<FieldProblem> fields) {
        return new ApiException(
                ErrorCode.UNPROCESSABLE_FIELDS,
                "Some fields of the registration are not valid.",
                violations(fields),
                null,
                Map.of());
    }

    static ApiException underage() {
        return new ApiException(ErrorCode.UNDERAGE, "The minimum age is 18 years.");
    }

    static ApiException emailMismatch() {
        return new ApiException(ErrorCode.INVITE_EMAIL_MISMATCH, "Use the e-mail that received the invitation.");
    }

    static ApiException notAccepted() {
        return new ApiException(ErrorCode.REGISTRATION_NOT_ACCEPTED, "The registration could not be completed.");
    }

    /** {@code reason} says which limit it was: {@code INVITE_LIMIT} or {@code IP_LIMIT}. */
    static ApiException tooManyAttempts(Duration retryAfter, String reason) {
        return new ApiException(
                ErrorCode.RATE_LIMITED,
                "Too many attempts; try again later.",
                List.of(),
                reason,
                Map.of("Retry-After", seconds(retryAfter)));
    }

    static String seconds(Duration wait) {
        return Long.toString(Math.max(1, (long) Math.ceil(wait.toMillis() / 1000.0)));
    }
}
