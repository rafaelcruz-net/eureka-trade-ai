package com.memetrade.administration.web;

import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.RegistrationCorrections;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.web.BrokenBodyException;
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
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The one entry of the routes of the people (261229-cadastro-usuario U6, SD-2, SD-3, F4), after the role and before
 * anything reads the body. In this order: another spelling of the path is {@code 404}; a registration with the switch
 * off is {@code 404} without reading the body, while the block (U7) goes on; a body above 8 KiB is {@code 400}, without reading it when it declares its
 * size and at the first byte beyond the limit when it does not.
 *
 * <p>Each call leaves one line of log (NFR4.6): the template of the route, the result, the duration, who asked, and
 * either how many rows came or which account it was; never the term, the reason or a value of the person.
 */
@Component
@Order(FilterOrder.SELECTION_BODY_LIMIT)
@ProcessRole(ProcessRole.Kind.API)
public class AdminUsersEntryFilter extends OncePerRequestFilter {

    static final String SEARCH = "/api/v1/admin/users/search";
    static final String REGISTRATION = "/api/v1/admin/users/{userId}/registration";

    static final String BLOCK = "/api/v1/admin/users/{userId}/block";
    static final String UNBLOCK = "/api/v1/admin/users/{userId}/unblock";

    static final int MAX_BODY_BYTES = 8 * 1024;

    /** One account: its id, as it came, and what is done to it. */
    private static final Pattern ONE_ACCOUNT =
            Pattern.compile("/api/v1/admin/users/([^/]+)/(registration|block|unblock)");

    private static final Map<String, String> TEMPLATES =
            Map.of("registration", REGISTRATION, "block", BLOCK, "unblock", UNBLOCK);
    private static final String OUTCOME = AdminUsersEntryFilter.class.getName() + ".outcome";
    private static final String ROWS = AdminUsersEntryFilter.class.getName() + ".rows";

    private static final Logger log = LoggerFactory.getLogger(AdminUsersEntryFilter.class);

    private final RegistrationCorrections registrations;
    private final AuthContext auth;
    private final ProblemWriter problems;

    public AdminUsersEntryFilter(RegistrationCorrections registrations, AuthContext auth, ProblemWriter problems) {
        this.registrations = registrations;
        this.auth = auth;
        this.problems = problems;
    }

    /** Called by the controller with the fixed name of the result; the line of log reads it. */
    static void outcome(HttpServletRequest request, String outcome) {
        request.setAttribute(OUTCOME, outcome);
    }

    static void rows(HttpServletRequest request, int rows) {
        request.setAttribute(ROWS, rows);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = RequestPaths.normalized(request);
        return !SEARCH.equals(path) && !ONE_ACCOUNT.matcher(path).matches();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = RequestPaths.normalized(request);
        long startedNanos = System.nanoTime();
        String outcome = "failure";
        try {
            outcome = answer(request, response, chain, path);
        } finally {
            log(
                    request,
                    path,
                    outcome,
                    Duration.ofNanos(System.nanoTime() - startedNanos).toMillis());
        }
    }

    private String answer(HttpServletRequest request, HttpServletResponse response, FilterChain chain, String path)
            throws ServletException, IOException {
        if (!path.equals(request.getRequestURI()) || (isRegistration(path) && !registrations.enabled())) {
            problems.write(response, AdminUserErrors.notFound());
            return "not_found";
        }
        if (request.getContentLengthLong() > MAX_BODY_BYTES) {
            return refuse(response, AdminUserErrors.tooLarge());
        }
        if (LimitedBodyRequest.announcesParts(request)) {
            return refuse(response, AdminUserErrors.invalidBody());
        }
        try {
            chain.doFilter(new LimitedBodyRequest(request, MAX_BODY_BYTES), response);
        } catch (PayloadTooLargeException tooLarge) {
            if (response.isCommitted()) {
                throw tooLarge;
            }
            return refuse(response, AdminUserErrors.tooLarge());
        } catch (BrokenBodyException broken) {
            return refuse(response, AdminUserErrors.invalidBody());
        }
        if (response.getStatus() >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR) {
            return "failure";
        }
        // Without it, a common part of the api answered: the mode guard, the Idempotency-Key or its conflict.
        return request.getAttribute(OUTCOME) instanceof String told ? told : "refused_" + response.getStatus();
    }

    private static boolean isRegistration(String path) {
        Matcher account = ONE_ACCOUNT.matcher(path);
        return account.matches() && account.group(2).equals("registration");
    }

    private String refuse(HttpServletResponse response, ApiException problem) throws IOException {
        problems.write(response, problem);
        return "invalid_body";
    }

    private void log(HttpServletRequest request, String path, String outcome, long durationMs) {
        String administrator =
                auth.optional().map(principal -> principal.userId().toString()).orElse("none");
        String about = "";
        String route = SEARCH;
        Matcher account = ONE_ACCOUNT.matcher(path);
        if (account.matches()) {
            route = TEMPLATES.get(account.group(2));
            about = ", accountId=" + idOf(account.group(1));
        } else if (request.getAttribute(ROWS) instanceof Integer rows) {
            about = ", rows=" + rows;
        }
        String line = "Admin users: route={}, outcome={}, adminId={}{}, durationMs={}";
        Object[] values = {route, outcome, administrator, about, durationMs};
        if (outcome.equals("failure")) {
            log.error(line, values);
        } else {
            log.info(line, values);
        }
    }

    /** Only an id is logged: anything else in its place was typed by somebody. */
    private static String idOf(String segment) {
        try {
            return UUID.fromString(segment).toString();
        } catch (IllegalArgumentException notAnId) {
            return "none";
        }
    }
}
