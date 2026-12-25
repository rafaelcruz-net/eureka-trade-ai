package com.memetrade.sitevisits.web;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.web.ClientOrigin;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.ModeGuardFilter;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.RequestPaths;
import com.memetrade.sitevisits.web.SiteVisitMetrics.Outcome;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

/**
 * The one entry of {@code POST /api/v1/site/visits} (SD-1, BR2.3), after CORS and before authentication. In this order:
 * a path that is not written in its normal form is {@code 404}, the limit of the origin is {@code 429}, any body is
 * {@code 400} (without reading it when it declares its size, at its first byte when it does not) and a mode other than
 * PAPER in the query is {@code 403}. None of these refusals uses a connection of the database.
 *
 * <p>The mode is refused here, with the reading and the answer of the common guard, because the common guard writes an
 * audit event: on a route without a session, anyone could fill the table of the audit with it.
 *
 * <p>After the rest of the chain, each call is counted once and leaves one line of log, with the template of the route,
 * the result and the duration; never the origin, the browser header, the key or the body (BR1.2).
 */
@Component
@Order(FilterOrder.SITE_VISITS_GATE)
@ProcessRole(ProcessRole.Kind.API)
public class VisitGateFilter extends OncePerRequestFilter {

    static final String ROUTE = "/api/v1/site/visits";

    private static final Logger log = LoggerFactory.getLogger(VisitGateFilter.class);

    private final VisitIpLimiter limiter;
    private final ClientOrigin origins;
    private final SiteVisitMetrics metrics;
    private final ProblemWriter problems;

    public VisitGateFilter(
            VisitIpLimiter limiter, ClientOrigin origins, SiteVisitMetrics metrics, ProblemWriter problems) {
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
        if (!ROUTE.equals(request.getRequestURI())) {
            // The check of the Idempotency-Key reads the path as received: another spelling would escape it.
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
            return refuse(response, tooManyRequests(wait.get()), Outcome.IP_LIMIT);
        }
        if (hasBody(request)) {
            return refuse(response, ApiException.validation("body", "Must be empty."), Outcome.BODY);
        }
        if (ModeGuardFilter.queryDeclaresNonPaperMode(request)) {
            return refuse(
                    response,
                    new ApiException(
                            ErrorCode.REAL_MODE_UNAVAILABLE, "Only PAPER mode exists; REAL mode is unavailable."),
                    Outcome.MODE);
        }
        chain.doFilter(request, response);
        return outcomeOf(request, response.getStatus());
    }

    /** A refusal keeps its result even when the caller is already gone: only the api itself causes a failure. */
    private Outcome refuse(HttpServletResponse response, ApiException refusal, Outcome outcome) {
        try {
            problems.write(response, refusal);
        } catch (IOException callerGone) {
            log.debug("Site visit: route={}, the caller left before the refusal", ROUTE);
        }
        return outcome;
    }

    /**
     * A call that announces a form with parts, or whose body breaks or stops before its first byte, was sending a body:
     * passed on, both would end as a server error that anyone could cause.
     */
    private static boolean hasBody(HttpServletRequest request) {
        String type = request.getContentType();
        if (type != null && type.toLowerCase(Locale.ROOT).startsWith("multipart/")) {
            return true;
        }
        long declared = request.getContentLengthLong();
        if (declared >= 0) {
            return declared > 0;
        }
        try {
            return request.getInputStream().read() >= 0;
        } catch (IOException brokenBody) {
            return true;
        }
    }

    private static Outcome outcomeOf(HttpServletRequest request, int status) {
        if (status == HttpServletResponse.SC_NO_CONTENT
                && request.getAttribute(SiteVisitController.OUTCOME) instanceof Outcome told) {
            return told;
        }
        // The dispatcher sets this attribute when it hands the request to the controller; before that, only the
        // check of the Idempotency-Key answers 400.
        boolean reachedTheController = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE) != null;
        if (status == HttpServletResponse.SC_BAD_REQUEST && !reachedTheController) {
            return Outcome.KEY;
        }
        return Outcome.FAILURE;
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
                log.warn("Site visit: route={}, outcome={}, durationMs={}", ROUTE, outcome.label(), durationMs);
            case FAILURE ->
                log.error(
                        "Site visit: route={}, outcome={}, durationMs={}, sqlState={}",
                        ROUTE,
                        outcome.label(),
                        durationMs,
                        request.getAttribute(SiteVisitController.FAILURE_STATE));
            default -> log.info("Site visit: route={}, outcome={}, durationMs={}", ROUTE, outcome.label(), durationMs);
        }
    }
}
