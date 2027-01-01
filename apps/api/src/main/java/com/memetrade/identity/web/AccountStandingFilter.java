package com.memetrade.identity.web;

import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandingProblems;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.web.AccountStandingRoutes.Access;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The gate of the routes of a guest whose account is not ACTIVE (261229-cadastro-usuario U4, BR4.1 to BR4.5; SD-2).
 *
 * <p>Right after the gate of the new acceptance, and before the limit per person, the body and the key of the
 * repetition, so a refused request spends none of them. Outside {@link AccountStandingRoutes} the answer is {@code 403}
 * and says the state, never the reason. Without an answer about the standing it is {@code 503}, never a pass. The open
 * routes answer the same in every standing, so they do not even ask: a failed read never holds a stop, a sale or a
 * withdrawal. The sending of the registration is the exception (U7, SD-4): it asks, and only a block closes it. The gate
 * writes no log line per refusal.
 */
@Component
@Order(FilterOrder.ACCOUNT_STANDING)
@ProcessRole(ProcessRole.Kind.API)
public class AccountStandingFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api/v1/";

    private final AuthContext auth;
    private final AccountStandings standings;
    private final ProblemWriter problemWriter;

    public AccountStandingFilter(AuthContext auth, AccountStandings standings, ProblemWriter problemWriter) {
        this.auth = auth;
        this.standings = standings;
        this.problemWriter = problemWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equals(request.getMethod())
                || !RequestPaths.normalized(request).startsWith(API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<Principal> person = auth.optional().filter(principal -> principal.role() == Role.BETA_USER);
        Access access = AccountStandingRoutes.of(request.getMethod(), RequestPaths.normalized(request));
        if (person.isEmpty() || access == Access.OPEN) {
            chain.doFilter(request, response);
            return;
        }
        Optional<ApiException> refusal = refusal(person.get(), access);
        if (refusal.isPresent()) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            problemWriter.write(response, refusal.get());
            return;
        }
        chain.doFilter(request, response);
    }

    private Optional<ApiException> refusal(Principal person, Access access) {
        AccountStanding standing;
        try {
            standing = standings.standing(person.tenantId(), person.userId());
        } catch (AccountStandingUnavailable unavailable) {
            return Optional.of(AccountStandingProblems.unreadable());
        }
        boolean open =
                switch (access) {
                    case OPEN -> true;
                    case CLOSED_WHEN_BLOCKED -> standing.state() != AccountStanding.State.BLOCKED;
                    case CLOSED -> standing.state() == AccountStanding.State.ACTIVE;
                };
        return open ? Optional.empty() : Optional.of(AccountStandingProblems.closed(standing));
    }
}
