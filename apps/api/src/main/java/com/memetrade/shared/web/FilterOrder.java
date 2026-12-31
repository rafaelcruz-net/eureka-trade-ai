package com.memetrade.shared.web;

import org.springframework.core.Ordered;

/** Single place that fixes the servlet filter order of the API process. */
public final class FilterOrder {

    public static final int CORRELATION = Ordered.HIGHEST_PRECEDENCE;
    public static final int SECURITY_HEADERS = Ordered.HIGHEST_PRECEDENCE + 1;
    public static final int CORS = Ordered.HIGHEST_PRECEDENCE + 2;

    /**
     * u1-legal-documents (NFR6.3): per-IP limit of the public legal documents, after the security headers and CORS
     * (a 429 carries them) and before authentication (the routes need no session).
     */
    public static final int LEGAL_RATE_LIMIT = Ordered.HIGHEST_PRECEDENCE + 3;

    /**
     * 261221-site-comercial U1 (SD-1): the entry of the public request for an invite (normal path, switch, limit per
     * origin and body size), after CORS and before authentication (the route needs no session).
     */
    public static final int WAITLIST_GATE = Ordered.HIGHEST_PRECEDENCE + 4;

    /**
     * 261221-site-comercial U6 (SD-1): the entry of the public count of visits (normal path, limit per origin, no body,
     * no mode), after CORS and before authentication (the route needs no session).
     */
    public static final int SITE_VISITS_GATE = Ordered.HIGHEST_PRECEDENCE + 5;

    /**
     * 261229-cadastro-usuario U1 (SD-1): the entry of the public check of a registration (normal path, switch, limit
     * per origin and body size), after CORS and before authentication (the route needs no session).
     */
    public static final int REGISTRATION_CHECK_GATE = Ordered.HIGHEST_PRECEDENCE + 6;

    public static final int AUTHENTICATION = Ordered.HIGHEST_PRECEDENCE + 10;
    /** U2: only an administrator passes {@code /api/v1/admin/**}, right after authentication (C8). */
    public static final int ADMIN_ROUTE = Ordered.HIGHEST_PRECEDENCE + 15;

    /**
     * u3-reacceptance (BR3.1, L3): a guest without an acceptance of the effective current terms only reaches the
     * allowed prefixes; after authentication and the role rule (an administrator token never gets here on a guest
     * route) and before the per-person limits, the mode guard and the idempotency key.
     */
    public static final int TERMS_REACCEPTANCE = Ordered.HIGHEST_PRECEDENCE + 16;

    /**
     * 261229-cadastro-usuario U4 (SD-2): a guest whose registration is pending or refused only reaches the way to
     * finish it and the way out; right after the new acceptance, which answers first, and before everything a request
     * can spend.
     */
    public static final int ACCOUNT_STANDING = Ordered.HIGHEST_PRECEDENCE + 17;

    /** U4: per person and route limit of the scanner routes, after authentication and the role rule (NFR6.3). */
    public static final int RATE_LIMIT = Ordered.HIGHEST_PRECEDENCE + 18;

    /**
     * 261201-bot-delete-discovery U1 (security-design.md SD-3): the byte limit of the selection and draft bodies, after
     * authentication (a call without a session is 401 first) and BEFORE the mode guard, the first filter that reads a
     * body, so no body above the limit is ever read whole.
     */
    public static final int SELECTION_BODY_LIMIT = Ordered.HIGHEST_PRECEDENCE + 19;

    /**
     * 261229-cadastro-usuario U4 (SD-3): the switch, the limit per origin and the byte limit of the registration of a
     * person who already has an account. The same place of {@link #SELECTION_BODY_LIMIT}: each one has its own routes.
     */
    public static final int REGISTRATION_ENTRY = SELECTION_BODY_LIMIT;

    public static final int MODE_GUARD = Ordered.HIGHEST_PRECEDENCE + 20;
    public static final int IDEMPOTENCY_KEY = Ordered.HIGHEST_PRECEDENCE + 30;

    private FilterOrder() {}
}
