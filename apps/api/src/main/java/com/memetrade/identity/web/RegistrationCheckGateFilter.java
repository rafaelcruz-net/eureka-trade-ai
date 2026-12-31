package com.memetrade.identity.web;

import com.memetrade.identity.infra.RegistrationProperties;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.ClientOrigin;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.RequestPaths;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The one entry of {@code POST /api/v1/invites/{code}/registration-check} (261229-cadastro-usuario SD-1), after CORS and
 * before authentication; what it does is in {@link RegistrationGateFilter}.
 */
@Component
@Order(FilterOrder.REGISTRATION_CHECK_GATE)
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationCheckGateFilter extends RegistrationGateFilter {

    static final String ROUTE = "/api/v1/invites/{code}/registration-check";

    public RegistrationCheckGateFilter(
            RegistrationProperties properties,
            RegistrationCheckIpLimiter limiter,
            ClientOrigin origins,
            LoginMetrics metrics,
            ProblemWriter problems) {
        super("Registration check", ROUTE, properties, limiter, origins, metrics, problems);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !AuthenticationFilter.isRegistrationCheck(request.getMethod(), RequestPaths.normalized(request));
    }
}
