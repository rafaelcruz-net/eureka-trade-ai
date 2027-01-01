package com.memetrade.identity.web;

import com.memetrade.identity.infra.RegistrationProperties;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.ClientOrigin;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.RequestPaths;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The one entry of {@code POST} and, since the U6 (SD-1), {@code PUT /api/v1/registration} (261229-cadastro-usuario U4,
 * SD-3), after the session, the new
 * acceptance and the standing, and before anything reads the body; what it does is in {@link RegistrationGateFilter}.
 */
@Component
@Order(FilterOrder.REGISTRATION_ENTRY)
@ProcessRole(ProcessRole.Kind.API)
public class RegistrationEntryFilter extends RegistrationGateFilter {

    static final String ROUTE = "/api/v1/registration";

    private static final Set<String> WRITES = Set.of("POST", "PUT");

    public RegistrationEntryFilter(
            RegistrationProperties properties,
            RegistrationCheckIpLimiter limiter,
            ClientOrigin origins,
            LoginMetrics metrics,
            ProblemWriter problems) {
        super("Registration entry", ROUTE, properties, limiter, origins, metrics, problems);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !WRITES.contains(request.getMethod()) || !ROUTE.equals(RequestPaths.normalized(request));
    }
}
