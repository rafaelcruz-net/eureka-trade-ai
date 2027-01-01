package com.memetrade.identity.web;

import com.memetrade.identity.domain.realterms.RealTermsRoutes;
import java.util.List;
import java.util.regex.Pattern;

/**
 * What an account that is not ACTIVE still reaches (261229-cadastro-usuario U4, BR4.2, BR4.3; SD-2): the way to finish
 * the registration and the way out, with the money. Method and path, over the normalised path. Everything that is not
 * here is closed, so a new route is born closed; the test walks {@code tenancy/route-registry.yml}.
 */
final class AccountStandingRoutes {

    enum Access {
        /** Answers as today in every standing, so the gate does not read it and its failure closes no way out. */
        OPEN,
        /** Open while there is no block (U7, SD-4): the gate asks, and without an answer it is closed. */
        CLOSED_WHEN_BLOCKED,
        /** Only for an active account. */
        CLOSED
    }

    private static final String API = "/api/v1/";
    private static final String LEGAL_TREE = API + "legal/";
    private static final String UUID = "[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}";

    private static final List<Route> WALLET_AND_SESSION = List.of(
            route("GET", "real/bot-wallet"),
            route("GET", "real/bot-wallet/withdrawals"),
            route("POST", "real/bot-wallet/withdrawals"),
            route("GET", "real/bot-wallet/withdrawals/{any}"),
            route("POST", "auth/logout"),
            route("POST", "auth/refresh"));

    private static final List<Route> OPEN = List.of(
            // What any account has.
            route("POST", "terms/acceptances"),
            route("GET", "privacy/requests"),
            route("POST", "privacy/requests"),
            route("GET", "privacy/requests/{id}"),
            route("GET", "account-standing"),
            // To see what there is to leave.
            route("GET", "bots"),
            route("GET", "bots/{id}"),
            route("GET", "bots/{id}/positions"),
            route("GET", "bots/{id}/trades"),
            route("GET", "real/positions"),
            route("GET", "real/orders"),
            route("GET", "real/orders/{id}"),
            route("GET", "real/conditional-orders"),
            // To leave.
            route("POST", "bots/{id}/commands/stop"),
            route("GET", "bots/{id}/position-close-requests/preview"),
            route("POST", "bots/{id}/position-close-requests"),
            route("GET", "bots/{id}/position-close-requests/{id}"),
            route("GET", "real/orders/{id}/signing-session"),
            route("POST", "real/orders/{id}/signing-session"),
            route("POST", "real/orders/{id}/reject"),
            route("POST", "real/liquidations"),
            route("DELETE", "real/conditional-orders/{id}"));

    /** Who has to send the registration does; who is blocked changes nothing. */
    private static final List<Route> OPEN_UNLESS_BLOCKED = List.of(route("POST", "registration"));

    private AccountStandingRoutes() {}

    static Access of(String method, String path) {
        if ("GET".equals(method) && path.startsWith(LEGAL_TREE)) {
            return Access.OPEN;
        }
        if (matches(WALLET_AND_SESSION, method, path)) {
            // The wallet is free here only while it is also free of the new acceptance: one rule for both gates.
            return path.startsWith(API + "auth/") || RealTermsRoutes.isReachableWithoutNewAcceptance(method, path)
                    ? Access.OPEN
                    : Access.CLOSED;
        }
        if (matches(OPEN_UNLESS_BLOCKED, method, path)) {
            return Access.CLOSED_WHEN_BLOCKED;
        }
        return matches(OPEN, method, path) ? Access.OPEN : Access.CLOSED;
    }

    private static boolean matches(List<Route> routes, String method, String path) {
        return routes.stream()
                .anyMatch(route -> route.method().equals(method)
                        && route.path().matcher(path).matches());
    }

    /** {@code {id}} is one UUID, so a literal route such as {@code bots/real-eligibility} never passes as a bot. */
    private static Route route(String method, String template) {
        String path = template.replace("{id}", UUID).replace("{any}", "[^/]+");
        return new Route(method, Pattern.compile(API + path));
    }

    private record Route(String method, Pattern path) {}
}
