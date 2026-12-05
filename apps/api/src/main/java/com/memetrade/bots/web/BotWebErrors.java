package com.memetrade.bots.web;

import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.memetrade.bots.application.BotNotFoundException;
import com.memetrade.bots.application.BotTechnicalFailure;
import com.memetrade.bots.application.BotValidationException;
import com.memetrade.bots.application.EligibilitySourceUnavailable;
import com.memetrade.bots.application.RealNotEligibleException;
import com.memetrade.bots.application.SelectionEditRefused;
import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.bots.domain.Violation;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.decision.infra.JdbcDecisionRepository;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import com.memetrade.shared.error.ProblemDetailsHandler;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.PayloadTooLargeException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps the refusals of U5 to the problems of C4 (contract-summary.md "Códigos de erro de domínio") through the common
 * handler, so every answer has the stable type, the code and the correlation id, and never SQL nor a stack trace:
 * not found 404, validation 422 with the fields (LIMIT_INCOHERENT, VIRTUAL_BALANCE_ABOVE_CAP or VALIDATION_FAILED), a
 * refused transition 409 with its code, a technical failure 503 "tentar de novo".
 */
@RestControllerAdvice(basePackageClasses = BotController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
@ProcessRole(ProcessRole.Kind.API)
public class BotWebErrors {

    private final ProblemDetailsHandler problems;

    public BotWebErrors(ProblemDetailsHandler problems) {
        this.problems = problems;
    }

    @ExceptionHandler(BotNotFoundException.class)
    public ResponseEntity<ProblemResponse> notFound(BotNotFoundException failure, HttpServletRequest request) {
        return problems.handleApi(new ApiException(ErrorCode.NOT_FOUND, "Resource not found."), request);
    }

    @ExceptionHandler(BotValidationException.class)
    public ResponseEntity<ProblemResponse> invalid(BotValidationException failure, HttpServletRequest request) {
        List<Violation> violations = failure.violations();
        ErrorCode code = com.memetrade.bots.domain.SelectionValidator.errorCode(violations)
                .orElseGet(() -> legacyCode(violations));
        List<FieldViolation> fields = violations.stream()
                .map(v -> new FieldViolation(v.field(), v.message()))
                .toList();
        return problems.handleApi(
                new ApiException(code, "One or more fields are invalid.", fields, null, Map.of()), request);
    }

    private static ErrorCode legacyCode(List<Violation> violations) {
        return violations.stream().anyMatch(v -> v.code() == Violation.Code.LIMIT_INCOHERENT)
                ? ErrorCode.LIMIT_INCOHERENT
                : violations.stream().anyMatch(v -> v.code() == Violation.Code.VIRTUAL_BALANCE_ABOVE_CAP)
                        ? ErrorCode.VIRTUAL_BALANCE_ABOVE_CAP
                        : ErrorCode.BOT_VALIDATION_FAILED;
    }

    @ExceptionHandler(BotRuleViolation.class)
    public ResponseEntity<ProblemResponse> refused(BotRuleViolation failure, HttpServletRequest request) {
        ErrorCode code =
                switch (failure.code()) {
                    case INVALID_TRANSITION -> ErrorCode.INVALID_TRANSITION;
                    case ACTIVE_BOT_LIMIT -> ErrorCode.ACTIVE_BOT_LIMIT;
                    case PAUSED_BY_SYSTEM -> ErrorCode.PAUSED_BY_SYSTEM;
                    case DAILY_LOSS_LIMIT_REACHED -> ErrorCode.DAILY_LOSS_LIMIT_REACHED;
                    case CONFLICT -> ErrorCode.BOT_CONFLICT;
                };
        return problems.handleApi(
                new ApiException(
                        code, code.title() + ".", List.of(), failure.value().orElse(null), Map.of()),
                request);
    }

    /**
     * 261201-bot-delete-discovery U1 (BR4.3, NFR5.10): {@code 409 BOT_STATE_FORBIDS_EDIT} ("Pause o bot para editar a
     * seleção.") or {@code 409 BOT_CONFLICT}; nothing was written.
     */
    @ExceptionHandler(SelectionEditRefused.class)
    public ResponseEntity<ProblemResponse> selectionRefused(SelectionEditRefused failure, HttpServletRequest request) {
        ErrorCode code =
                switch (failure.reason()) {
                    case STATE -> ErrorCode.BOT_STATE_FORBIDS_EDIT;
                    case CONFLICT -> ErrorCode.BOT_CONFLICT;
                };
        return problems.handleApi(new ApiException(code, failure.getMessage()), request);
    }

    /**
     * 261201-bot-delete-discovery U1 (SD-1, SD-3, NFR3.1, NFR3.7): on {@code PUT /bots/{botId}/selection} a field the
     * selection does not declare (a {@code tenantId}, for one) is {@code 422 BOT_SELECTION_INVALID} with its name; a
     * body past the limit is {@code 413}; every other unreadable body keeps the common answer.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemResponse> unreadable(
            HttpMessageNotReadableException failure, HttpServletRequest request) {
        if (PayloadTooLargeException.in(failure) == null
                && failure.getCause() instanceof UnrecognizedPropertyException unknown
                && request.getRequestURI().endsWith("/selection")) {
            return problems.handleApi(
                    new ApiException(
                            ErrorCode.BOT_SELECTION_INVALID,
                            "One or more fields are invalid.",
                            List.of(new FieldViolation(unknown.getPropertyName(), "Campo não aceito.")),
                            null,
                            Map.of()),
                    request);
        }
        return problems.handleUnreadable(failure);
    }

    /**
     * 261201-bot-delete-discovery U2 (BR1.2, BR1.4; functional-spec.md section 5): {@code 409 BOT_DELETE_NOT_ALLOWED} or
     * {@code 409 REAL_DELETE_NOT_AVAILABLE} with the extensions {@code reason}, {@code state} and {@code openPositions};
     * already handed to the limited audit by the service, after its rollback.
     */
    @ExceptionHandler(com.memetrade.bots.application.BotDeletionRefused.class)
    public ResponseEntity<BotDtos.DeletionRefusedProblemDto> deletionRefused(
            com.memetrade.bots.application.BotDeletionRefused failure) {
        com.memetrade.bots.domain.DeletionRefusal refusal = failure.refusal();
        ErrorCode code =
                switch (refusal.code()) {
                    case BOT_DELETE_NOT_ALLOWED -> ErrorCode.BOT_DELETE_NOT_ALLOWED;
                    case REAL_DELETE_NOT_AVAILABLE -> ErrorCode.REAL_DELETE_NOT_AVAILABLE;
                };
        String detail = refusal.code() == com.memetrade.bots.domain.DeletionRefusal.Code.REAL_DELETE_NOT_AVAILABLE
                ? "The deletion of a REAL bot is not available yet."
                : "The bot cannot be deleted in its current state.";
        return ResponseEntity.status(code.status())
                .contentType(org.springframework.http.MediaType.parseMediaType(
                        com.memetrade.shared.web.ProblemWriter.PROBLEM_JSON))
                .body(new BotDtos.DeletionRefusedProblemDto(
                        code.type(),
                        code.title(),
                        code.status(),
                        detail,
                        code.code(),
                        com.memetrade.shared.web.CorrelationId.current(),
                        refusal.reason().name(),
                        refusal.state().name(),
                        refusal.openPositions()));
    }

    /**
     * 261201-bot-delete-discovery U3 (BR1.1, BR1.2, BR1.9; Q1 of the NFR Design): always
     * {@code 422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED}; nothing was written, and the service already handed the refusal to
     * the limited audit after its rollback (a lost audit never changes this answer).
     */
    @ExceptionHandler(com.memetrade.bots.application.RealDiscoveryAcceptanceRequired.class)
    public ResponseEntity<ProblemResponse> acceptanceRequired(
            com.memetrade.bots.application.RealDiscoveryAcceptanceRequired failure, HttpServletRequest request) {
        return problems.handleApi(
                new ApiException(
                        ErrorCode.REAL_DISCOVERY_ACCEPTANCE_REQUIRED,
                        "Confirm that the bot chooses alone the tokens it buys with your SOL."),
                request);
    }

    /** 261201-bot-delete-discovery U2 (BR3.1): {@code 409 UNDO_WINDOW_EXPIRED}; the bot stays deleted. */
    @ExceptionHandler(com.memetrade.bots.application.UndoWindowExpired.class)
    public ResponseEntity<ProblemResponse> undoExpired(
            com.memetrade.bots.application.UndoWindowExpired failure, HttpServletRequest request) {
        return problems.handleApi(
                new ApiException(ErrorCode.UNDO_WINDOW_EXPIRED, "The undo window of the deletion has passed."),
                request);
    }

    /**
     * 261201-bot-delete-discovery U4 (BR1.1 to BR1.5; C4): the 409 of a close request, with its machine code; already
     * handed to the limited audit by the service, after its rollback.
     */
    @ExceptionHandler(com.memetrade.bots.application.CloseRequestRefused.class)
    public ResponseEntity<BotDtos.CloseRefusedProblemDto> closeRefused(
            com.memetrade.bots.application.CloseRequestRefused failure, HttpServletRequest request) {
        ErrorCode code =
                switch (failure.reason()) {
                    case BOT_STATE_FORBIDS_CLOSE -> ErrorCode.BOT_STATE_FORBIDS_CLOSE;
                    case REAL_DISABLED -> ErrorCode.CLOSE_REAL_DISABLED;
                    case CLOSE_REQUEST_ALREADY_OPEN -> ErrorCode.CLOSE_REQUEST_ALREADY_OPEN;
                    case ORDER_IN_PROGRESS -> ErrorCode.ORDER_IN_PROGRESS;
                    case NO_OPEN_POSITIONS -> ErrorCode.NO_OPEN_POSITIONS;
                };
        String detail =
                switch (failure.reason()) {
                    case REAL_DISABLED -> "The REAL is disabled; use the withdrawal to take the SOL out.";
                    case ORDER_IN_PROGRESS -> "The bot still has an order in progress. Try again in a few minutes.";
                    default -> code.title() + ".";
                };
        // Review iteration 1, finding 3: CLOSE_REQUEST_ALREADY_OPEN names the open request, which the screen follows.
        return ResponseEntity.status(code.status())
                .contentType(org.springframework.http.MediaType.parseMediaType(
                        com.memetrade.shared.web.ProblemWriter.PROBLEM_JSON))
                .body(new BotDtos.CloseRefusedProblemDto(
                        code.type(),
                        code.title(),
                        code.status(),
                        detail,
                        code.code(),
                        com.memetrade.shared.web.CorrelationId.current(),
                        failure.openRequestId().orElse(null)));
    }

    /** 261201-bot-delete-discovery U4 (BR2.1, NFR4.3): the REAL positions could not be read; nothing was written. */
    @ExceptionHandler(com.memetrade.bots.application.PositionsUnavailable.class)
    public ResponseEntity<ProblemResponse> positionsUnavailable(
            com.memetrade.bots.application.PositionsUnavailable failure, HttpServletRequest request) {
        return problems.handleApi(
                new ApiException(ErrorCode.POSITIONS_UNAVAILABLE, "The positions of the bot could not be read."),
                request);
    }

    @ExceptionHandler(BotTechnicalFailure.class)
    public ResponseEntity<ProblemResponse> technical(BotTechnicalFailure failure, HttpServletRequest request) {
        return problems.handleApi(
                new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable."), request);
    }

    /**
     * 261121-paper-real-unico U1 (BR2.4, C1): {@code 409 REAL_NOT_ELIGIBLE} with the strongest reason in
     * {@code reason}; already audited by the command (after its rollback).
     */
    @ExceptionHandler(RealNotEligibleException.class)
    public ResponseEntity<ProblemResponse> notEligible(RealNotEligibleException failure, HttpServletRequest request) {
        return problems.handleApi(
                new ApiException(
                        ErrorCode.REAL_NOT_ELIGIBLE,
                        "The REAL is not available for this account now.",
                        List.of(),
                        failure.reason().name(),
                        Map.of()),
                request);
    }

    /** 261121-paper-real-unico U1 (BR2.5, C1, C2): the eligibility could not be read; fails closed with 503. */
    @ExceptionHandler(EligibilitySourceUnavailable.class)
    public ResponseEntity<ProblemResponse> eligibilityUnavailable(
            EligibilitySourceUnavailable failure, HttpServletRequest request) {
        return problems.handleApi(
                new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable."), request);
    }

    @ExceptionHandler({
        JdbcBotRepository.InvalidCursorException.class,
        JdbcDecisionRepository.InvalidDecisionCursorException.class
    })
    public ResponseEntity<ProblemResponse> cursor(RuntimeException failure, HttpServletRequest request) {
        return problems.handleApi(ApiException.validation("cursor", "Cursor inválido."), request);
    }
}
