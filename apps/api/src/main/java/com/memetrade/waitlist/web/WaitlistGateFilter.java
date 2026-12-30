package com.memetrade.waitlist.web;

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
import com.memetrade.waitlist.infra.WaitlistProperties;
import com.memetrade.waitlist.web.WaitlistRouteMetrics.Outcome;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

/**
 * The one entry of {@code POST /api/v1/waitlist/requests} (SD-1, BR2.10), after CORS and before authentication. In this
 * order: a path that is not written in its normal form is {@code 404}, the switch off is {@code 404} without reading,
 * counting or keeping anything, the limit of the origin is {@code 429}, and a body above 1 KiB is {@code 400}, refused
 * without reading it when it declares its size and at the first byte beyond the limit when it does not.
 *
 * <p>Refusing the other spellings matters: the check of the Idempotency-Key reads the path as it was received, and a
 * spelling the dispatcher accepts would escape it.
 *
 * <p>After the rest of the chain, each call that passed the switch is counted once and leaves one line of log, with the
 * template of the route, the result and the duration; never the e-mail, the origin or the body (BR2.7).
 */
@Component
@Order(FilterOrder.WAITLIST_GATE)
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistGateFilter extends OncePerRequestFilter {

    static final String ROUTE = "/api/v1/waitlist/requests";
    static final int MAX_BODY_BYTES = 1024;

    private static final Logger log = LoggerFactory.getLogger(WaitlistGateFilter.class);

    private final boolean enabled;
    private final WaitlistIpLimiter limiter;
    private final ClientOrigin origins;
    private final WaitlistRouteMetrics metrics;
    private final ProblemWriter problems;

    public WaitlistGateFilter(
            WaitlistProperties properties,
            WaitlistIpLimiter limiter,
            ClientOrigin origins,
            WaitlistRouteMetrics metrics,
            ProblemWriter problems) {
        this.enabled = properties.enabled();
        this.limiter = limiter;
        this.origins = origins;
        this.metrics = metrics;
        this.problems = problems;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !ROUTE.equals(RequestPaths.normalized(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!enabled || !ROUTE.equals(request.getRequestURI())) {
            problems.write(response, new ApiException(ErrorCode.NOT_FOUND, "Resource not found."));
            return;
        }
        long startedNanos = System.nanoTime();
        Outcome outcome = Outcome.FAILURE;
        try {
            outcome = answer(request, response, chain);
        } finally {
            metrics.count(outcome);
            log(
                    request,
                    outcome,
                    Duration.ofNanos(System.nanoTime() - startedNanos).toMillis());
        }
    }

    private Outcome answer(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<Duration> wait = limiter.acquire(origins.resolve(request));
        if (wait.isPresent()) {
            problems.write(response, tooManyRequests(wait.get()));
            return Outcome.IP_LIMIT;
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
            // Tomcat already closed the answer as a 400 for a broken body, so what is written here may be ignored.
            return refuseBody(response);
        }
        return outcomeOf(request, response.getStatus());
    }

    private static Outcome outcomeOf(HttpServletRequest request, int status) {
        if (status == HttpServletResponse.SC_ACCEPTED) {
            return Outcome.ACCEPTED;
        }
        if (status >= 500) {
            return Outcome.FAILURE;
        }
        // The dispatcher sets this attribute when it hands the request to the controller; before that, only the mode
        // guard (403) and the check of the Idempotency-Key (400) answer.
        boolean reachedTheController = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE) != null;
        if (!reachedTheController && status == HttpServletResponse.SC_FORBIDDEN) {
            return Outcome.MODE;
        }
        if (!reachedTheController && status == HttpServletResponse.SC_BAD_REQUEST) {
            return Outcome.KEY;
        }
        return Outcome.FORMAT;
    }

    /**
     * A body of the wrong type, or one that the caller cut or sent broken. The caller may already be gone, and that is
     * not a failure of the api either: five of those would fire an alarm that anyone could cause.
     */
    private Outcome refuseBody(HttpServletResponse response) {
        try {
            problems.write(
                    response, ApiException.validation("body", "Request body must be a JSON object with only email."));
        } catch (IOException callerGone) {
            log.debug("Waitlist request: route={}, the caller left before the refusal", ROUTE);
        }
        return Outcome.FORMAT;
    }

    private Outcome refuseSize(HttpServletResponse response) throws IOException {
        problems.write(response, ApiException.validation("body", "Request body is too large."));
        return Outcome.FORMAT;
    }

    private static ApiException tooManyRequests(Duration wait) {
        long seconds = Math.max(1, (long) Math.ceil(wait.toMillis() / 1000.0));
        return new ApiException(
                ErrorCode.RATE_LIMITED,
                "Too many requests; try again later.",
                List.of(),
                "IP_LIMIT",
                Map.of("Retry-After", Long.toString(seconds)));
    }

    private static void log(HttpServletRequest request, Outcome outcome, long durationMs) {
        switch (outcome) {
            case IP_LIMIT ->
                log.warn("Waitlist request: route={}, outcome={}, durationMs={}", ROUTE, outcome.label(), durationMs);
            case FAILURE ->
                log.error(
                        "Waitlist request: route={}, outcome={}, durationMs={}, sqlState={}",
                        ROUTE,
                        outcome.label(),
                        durationMs,
                        request.getAttribute(WaitlistController.FAILURE_STATE));
            default ->
                log.info("Waitlist request: route={}, outcome={}, durationMs={}", ROUTE, outcome.label(), durationMs);
        }
    }
}
