package com.memetrade.identity.web;

import com.memetrade.identity.infra.RegistrationProperties;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.web.BrokenBodyException;
import com.memetrade.shared.web.ClientOrigin;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.LimitedBodyRequest;
import com.memetrade.shared.web.PayloadTooLargeException;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The one entry of {@code POST /api/v1/invites/{code}/registration-check} (261229-cadastro-usuario SD-1), after CORS and
 * before authentication. In this order: a path that is not written in its normal form is {@code 404}, the switch off is
 * {@code 404} without reading or counting anything, the limit of the origin is {@code 429}, and a body above 4 KiB is
 * {@code 400}, refused without reading it when it declares its size and at the first byte beyond the limit when it does
 * not.
 *
 * <p>Each call that passed the switch leaves one line of log, with the template of the route, the result and the
 * duration; never the code of the invitation nor a value of the person (OD-2).
 */
@Component
@Order(FilterOrder.REGISTRATION_CHECK_GATE)
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationCheckGateFilter extends OncePerRequestFilter {

    static final String ROUTE = "/api/v1/invites/{code}/registration-check";
    static final int MAX_BODY_BYTES = 4 * 1024;

    /** Set by the controller with the fixed name of what it refused; the log reads it. */
    static final String REFUSAL = RegistrationCheckGateFilter.class.getName() + ".refusal";

    private static final Logger log = LoggerFactory.getLogger(RegistrationCheckGateFilter.class);

    private final boolean enabled;
    private final RegistrationCheckIpLimiter limiter;
    private final ClientOrigin origins;
    private final LoginMetrics metrics;
    private final ProblemWriter problems;

    public RegistrationCheckGateFilter(
            RegistrationProperties properties,
            RegistrationCheckIpLimiter limiter,
            ClientOrigin origins,
            LoginMetrics metrics,
            ProblemWriter problems) {
        this.enabled = properties.enabled();
        this.limiter = limiter;
        this.origins = origins;
        this.metrics = metrics;
        this.problems = problems;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !AuthenticationFilter.isRegistrationCheck(request.getMethod(), RequestPaths.normalized(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!enabled || !RequestPaths.normalized(request).equals(request.getRequestURI())) {
            problems.write(response, new ApiException(ErrorCode.NOT_FOUND, "Resource not found."));
            return;
        }
        long startedNanos = System.nanoTime();
        String outcome = "failure";
        try {
            outcome = answer(request, response, chain);
        } finally {
            log(outcome, Duration.ofNanos(System.nanoTime() - startedNanos).toMillis());
        }
    }

    private String answer(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<Duration> wait = limiter.acquire(origins.resolve(request));
        if (wait.isPresent()) {
            metrics.rateLimited("registration_check_ip");
            problems.write(response, RegistrationProblems.tooManyAttempts(wait.get(), "IP_LIMIT"));
            return "ip_limit";
        }
        if (request.getContentLengthLong() > MAX_BODY_BYTES) {
            return refuseSize(response);
        }
        if (LimitedBodyRequest.announcesParts(request)) {
            return refuseBody(response);
        }
        try {
            chain.doFilter(new LimitedBodyRequest(request, MAX_BODY_BYTES), response);
        } catch (PayloadTooLargeException tooLarge) {
            if (response.isCommitted()) {
                throw tooLarge;
            }
            return refuseSize(response);
        } catch (BrokenBodyException broken) {
            return refuseBody(response);
        }
        return outcomeOf(request, response.getStatus());
    }

    private static String outcomeOf(HttpServletRequest request, int status) {
        if (status == HttpServletResponse.SC_NO_CONTENT) {
            return "accepted";
        }
        if (status >= 500) {
            return "failure";
        }
        // Without it, only the mode guard (403) and the check of the Idempotency-Key (400) answered.
        return request.getAttribute(REFUSAL) instanceof String refusal ? refusal : "refused_" + status;
    }

    /** A body of the wrong type, or one that the caller cut; the caller may already be gone, and that is no failure. */
    private String refuseBody(HttpServletResponse response) {
        try {
            problems.write(response, RegistrationCheckController.invalidBody());
        } catch (IOException callerGone) {
            log.debug("Registration check: route={}, the caller left before the refusal", ROUTE);
        }
        return "invalid_body";
    }

    private String refuseSize(HttpServletResponse response) throws IOException {
        problems.write(response, ApiException.validation("body", "Request body is too large."));
        return "invalid_body";
    }

    private static void log(String outcome, long durationMs) {
        String line = "Registration check: route={}, outcome={}, durationMs={}";
        switch (outcome) {
            case "ip_limit" -> log.warn(line, ROUTE, outcome, durationMs);
            case "failure" -> log.error(line, ROUTE, outcome, durationMs);
            default -> log.info(line, ROUTE, outcome, durationMs);
        }
    }
}
