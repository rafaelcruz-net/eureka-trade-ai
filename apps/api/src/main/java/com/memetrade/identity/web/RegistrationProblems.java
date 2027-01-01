package com.memetrade.identity.web;

import com.memetrade.identity.domain.registration.FieldProblem;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.shared.web.ProblemWriter;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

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

    static ApiException invalidBody() {
        return ApiException.validation("body", "Request body must be a JSON object with only the registration fields.");
    }

    /**
     * BR1.1: a body that is missing, is not a JSON object, has another field or a value of another type. The common
     * handler names the unknown field in the answer; here that name could be a value of the person.
     */
    static ResponseEntity<ProblemResponse> invalidBodyAnswer() {
        ApiException refused = invalidBody();
        return ResponseEntity.status(refused.code().status())
                .contentType(MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON))
                .body(ProblemResponse.of(refused, CorrelationId.current()));
    }

    static ApiException alreadyComplete() {
        return new ApiException(ErrorCode.REGISTRATION_ALREADY_COMPLETE, "The registration is already complete.");
    }

    /** U6: the registration is off, or the person has none. */
    static ApiException notFound() {
        return new ApiException(ErrorCode.NOT_FOUND, "Resource not found.");
    }

    /** U6 (BR1.3): the version sent is not the stored one. */
    static ApiException changed() {
        return new ApiException(ErrorCode.REGISTRATION_CHANGED, "The registration changed; read it again.");
    }

    static ApiException notRead() {
        return new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "The registration could not be read; try again.");
    }

    static ApiException notSaved() {
        return new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "The registration could not be saved; try again.");
    }

    /** {@code reason} says which limit it was: {@code INVITE_LIMIT}, {@code ACCOUNT_LIMIT} or {@code IP_LIMIT}. */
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
