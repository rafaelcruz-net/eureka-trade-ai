package com.memetrade.administration.web;

import com.memetrade.administration.application.AffectedCountChanged;
import com.memetrade.administration.application.AffectedCountUnavailable;
import com.memetrade.administration.web.DefaultFilterDtos.AffectedBotsDto;
import com.memetrade.administration.web.DefaultFilterDtos.ProblemDto;
import com.memetrade.administration.web.DefaultFilterDtos.ViolationDto;
import com.memetrade.discovery.api.DefaultFilterAuditUnavailable;
import com.memetrade.discovery.api.DefaultFilterRefused;
import com.memetrade.riskassessment.api.RiskWeightsUnavailable;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.ProblemDetailsHandler;
import com.memetrade.shared.error.ProblemResponse;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.shared.web.ProblemWriter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 261201-bot-delete-discovery U5 (functional-spec.md F4, team.md "Erros da API"): the refusals of the default filter
 * become RFC 7807 answers with their stable code and the correlation id. The domain refusals (422 and 409) carry the
 * extensions the screen needs ({@code violations}, {@code currentVersion}, {@code affected}) and were already audited
 * after their rollback; the technical failures are 503 and nothing was written.
 */
@RestControllerAdvice(assignableTypes = {AdminDiscoveryController.class, AdminBetaGoalsController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
@ProcessRole(ProcessRole.Kind.API)
public class AdminDiscoveryErrors {

    private static final Logger log = LoggerFactory.getLogger(AdminDiscoveryErrors.class);

    private final ProblemDetailsHandler problems;

    public AdminDiscoveryErrors(ProblemDetailsHandler problems) {
        this.problems = problems;
    }

    @ExceptionHandler(DefaultFilterRefused.class)
    public ResponseEntity<ProblemDto> refused(DefaultFilterRefused refused) {
        ErrorCode code = ErrorCode.valueOf(refused.code().name());
        String detail =
                switch (refused.code()) {
                    case FILTER_INVALID -> "One or more rules of the default filter are invalid.";
                    case FILTER_BELOW_MINIMUM -> "One or more rules are below their minimum.";
                    case FILTER_UNCHANGED -> "The five values equal the version in force.";
                    case FILTER_VERSION_CONFLICT -> "Another version was created first.";
                };
        return problem(
                code,
                detail,
                refused.violations().isEmpty()
                        ? null
                        : refused.violations().stream().map(ViolationDto::of).toList(),
                refused.code() == DefaultFilterRefused.Code.FILTER_VERSION_CONFLICT ? refused.currentVersion() : null,
                null);
    }

    @ExceptionHandler(AffectedCountChanged.class)
    public ResponseEntity<ProblemDto> countChanged(AffectedCountChanged changed) {
        return problem(
                ErrorCode.AFFECTED_COUNT_CHANGED,
                "The number of affected bots changed; confirm the new numbers.",
                null,
                null,
                new AffectedBotsDto(changed.paper(), changed.real()));
    }

    @ExceptionHandler(AffectedCountUnavailable.class)
    public ResponseEntity<ProblemResponse> countUnavailable(
            AffectedCountUnavailable unavailable, HttpServletRequest request) {
        log.error("Affected bots could not be counted: {}", causeOf(unavailable));
        return problems.handleApi(
                new ApiException(ErrorCode.AFFECTED_COUNT_UNAVAILABLE, "The affected bots could not be counted."),
                request);
    }

    @ExceptionHandler(RiskWeightsUnavailable.class)
    public ResponseEntity<ProblemResponse> weightsUnavailable(
            RiskWeightsUnavailable unavailable, HttpServletRequest request) {
        log.error("Active risk weights unavailable: {}", causeOf(unavailable));
        return problems.handleApi(
                new ApiException(ErrorCode.RISK_WEIGHTS_UNAVAILABLE, "The active risk weights could not be read."),
                request);
    }

    @ExceptionHandler(DefaultFilterAuditUnavailable.class)
    public ResponseEntity<ProblemResponse> auditUnavailable(
            DefaultFilterAuditUnavailable unavailable, HttpServletRequest request) {
        log.error("Default filter version not created, audit unavailable: {}", causeOf(unavailable));
        return problems.handleApi(
                new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable."), request);
    }

    private static ResponseEntity<ProblemDto> problem(
            ErrorCode code,
            String detail,
            java.util.List<ViolationDto> violations,
            Integer currentVersion,
            AffectedBotsDto affected) {
        return ResponseEntity.status(code.status())
                .contentType(MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON))
                .body(new ProblemDto(
                        code.type(),
                        code.title(),
                        code.status(),
                        detail,
                        code.code(),
                        CorrelationId.current(),
                        violations,
                        currentVersion,
                        affected));
    }

    /** The type of the cause only: messages may carry SQL and never reach a log. */
    private static String causeOf(Throwable failure) {
        return failure.getCause() == null
                ? failure.getClass().getSimpleName()
                : failure.getCause().getClass().getSimpleName();
    }
}
