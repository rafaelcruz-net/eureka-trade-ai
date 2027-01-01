package com.memetrade.identity.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.api.UnauthenticatedException;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.ProblemWriter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261229-cadastro-usuario U4, Step 7, written before the code (BR4.1 to BR4.5; NFR3.1, NFR4.2, NFR5.1; SD-2): the
 * decision of the gate of the routes, without the database.
 */
class AccountStandingFilterTest {

    private static final String ID = "0b8f0d4e-6d7e-4a43-9a3c-2a8f51f0c001";
    private static final AccountStanding PENDING = new AccountStanding(State.REGISTRATION_PENDING, Optional.empty());
    private static final AccountStanding REFUSED =
            new AccountStanding(State.REGISTRATION_REFUSED, Optional.of(AccountStanding.RefusalReason.UNDERAGE));

    private final ObjectMapper json = new ObjectMapper();
    private final Principal guest = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);
    private final Standings standings = new Standings();
    private Optional<Principal> principal = Optional.of(guest);
    private final AccountStandingFilter filter = new AccountStandingFilter(
            new AuthContext() {
                @Override
                public Principal current() {
                    return principal.orElseThrow(UnauthenticatedException::new);
                }

                @Override
                public Optional<Principal> optional() {
                    return principal;
                }
            },
            standings,
            new ProblemWriter(json));

    @Test
    void aClosedRouteSaysOnlyTheStateNeverTheReason() throws Exception {
        standings.answer = PENDING;
        assertRefused(run("GET", "/api/v1/pnl"), 403, "REGISTRATION_REQUIRED");

        standings.answer = REFUSED;
        MockHttpServletResponse refused = run("GET", "/api/v1/pnl").response();
        assertRefused(new Outcome(false, refused), 403, "REGISTRATION_REFUSED");
        assertThat(refused.getContentAsString()).doesNotContain("UNDERAGE");
        assertThat(json.readTree(refused.getContentAsString()).get("reason").isNull())
                .isTrue();
    }

    /** U7 (BR4.1): the code is its own, and the answer says nothing else. */
    @Test
    void aBlockedAccountHasItsOwnCodeAndNoReason() throws Exception {
        standings.answer = AccountStanding.BLOCKED;

        Outcome outcome = run("GET", "/api/v1/pnl");

        assertRefused(outcome, 403, "ACCOUNT_BLOCKED");
        assertThat(json.readTree(outcome.response().getContentAsString())
                        .get("reason")
                        .isNull())
                .isTrue();
    }

    /** U7 (SD-4): the third kind of access closes only for a block, and not for who has to send the registration. */
    @Test
    void theSendingOfTheRegistrationIsClosedOnlyForABlockedAccount() throws Exception {
        for (AccountStanding open : List.of(AccountStanding.ACTIVE, PENDING, REFUSED)) {
            standings.answer = open;
            assertThat(run("POST", "/api/v1/registration").reached()).isTrue();
        }
        standings.answer = AccountStanding.BLOCKED;
        assertRefused(run("POST", "/api/v1/registration"), 403, "ACCOUNT_BLOCKED");
        assertRefused(run("POST", "/api/v1//registration;x=1"), 403, "ACCOUNT_BLOCKED");
        assertThat(run("GET", "/api/v1/real/bot-wallet").reached()).isTrue();

        standings.unavailable = true;
        assertRefused(run("POST", "/api/v1/registration"), 503, "SERVICE_UNAVAILABLE");
    }

    @Test
    void anActiveAccountPassesEveryRouteWithOneQuestion() throws Exception {
        standings.answer = AccountStanding.ACTIVE;

        assertThat(run("GET", "/api/v1/pnl").reached()).isTrue();
        assertThat(run("GET", "/api/v1/scanner/tokens").reached()).isTrue();
        assertThat(standings.asked).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({
        "GET,/api/v1/real/bot-wallet",
        "GET,/api/v1/real/bot-wallet/withdrawals",
        "POST,/api/v1/real/bot-wallet/withdrawals",
        "GET,/api/v1/real/bot-wallet/withdrawals/" + ID,
        "POST,/api/v1/auth/logout",
        "POST,/api/v1/auth/refresh",
        "GET,/api/v1/legal/current",
        "GET,/api/v1/legal/versions/v5",
        "GET,/api/v1/bots",
        "GET,/api/v1/bots/" + ID + "/positions",
        "GET,/api/v1/real/positions",
        "POST,/api/v1/bots/" + ID + "/commands/stop",
        "POST,/api/v1/bots/" + ID + "/position-close-requests",
        "POST,/api/v1/real/liquidations",
        "POST,/api/v1/real/orders/" + ID + "/signing-session",
        "POST,/api/v1/real/orders/" + ID + "/reject",
        "DELETE,/api/v1/real/conditional-orders/" + ID,
        "GET,/api/v1/account-standing",
        "POST,/api/v1/privacy/requests"
    })
    void anOpenRouteNeverAsksForTheStanding(String method, String path) throws Exception {
        standings.unavailable = true;

        assertThat(run(method, path).reached()).isTrue();
        assertThat(standings.asked).isZero();
    }

    @ParameterizedTest
    @CsvSource({
        "GET,/api/v1/pnl",
        "GET,/api/v1/account",
        "POST,/api/v1/bots",
        "POST,/api/v1/bots/" + ID + "/commands/resume",
        "GET,/api/v1/a-route-of-tomorrow"
    })
    void withoutAnAnswerAClosedRouteIs503WithoutTheCause(String method, String path) throws Exception {
        standings.unavailable = true;

        Outcome outcome = run(method, path);

        assertRefused(outcome, 503, "SERVICE_UNAVAILABLE");
        assertThat(outcome.response().getContentAsString()).doesNotContainIgnoringCase("standing", "registration");
    }

    /** SD-2: an identifier is one piece of the path, and a literal route never passes as an identifier. */
    @ParameterizedTest
    @CsvSource({
        "GET,/api/v1/bots/" + ID,
        "GET,/api/v1//bots///" + ID,
        "GET,/api/v1/%62ots",
        "GET,/api/v1/bots;x=1",
        "GET,/api/v1/scanner/../bots",
        "POST,/api/v1/bots/" + ID + "/commands/stop",
        "DELETE,/api/v1/real/conditional-orders/" + ID
    })
    void anOpenRouteWrittenInAnotherWayIsTheSameRoute(String method, String path) throws Exception {
        standings.answer = REFUSED;

        assertThat(run(method, path).reached()).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        "GET,/api/v1/bots/",
        "POST,/api/v1/bots",
        "HEAD,/api/v1/bots",
        "DELETE,/api/v1/bots/" + ID,
        "GET,/api/v1/bots/real-eligibility",
        "GET,/api/v1/bots/" + ID + "/pnl/lines",
        "POST,/api/v1/bots/" + ID + "/commands/resume",
        "POST,/api/v1/bots/" + ID + "/commands/%72esume",
        "POST,/api/v1/bots/" + ID + "/commands/stop/x",
        "POST,/api/v1/real/bot-wallet",
        "GET,/api/v1/real/bot-wallet/",
        "GET,/api/v1/real/bot-wallet/deposits",
        "DELETE,/api/v1/real/bot-wallet/withdrawals",
        "POST,/api/v1/real/bot-wallet/withdrawals/" + ID,
        "GET,/api/v1/real/bot-wallet/withdrawals/" + ID + "/x",
        "POST,/api/v1/legal/current",
        "GET,/api/v1/legalx",
        "GET,/api/v1/account",
        "GET,/api/v1/account-standing/x",
        "GET,/api/v1/BOTS",
        "GET,/api/v1/a-route-of-tomorrow"
    })
    void anythingElseIsClosed(String method, String path) throws Exception {
        standings.answer = REFUSED;

        assertRefused(run(method, path), 403, "REGISTRATION_REFUSED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health/readiness", "/", "/api/v2/bots"})
    void aPathOutsideTheApiIsNotOfThisGate(String path) throws Exception {
        standings.answer = REFUSED;

        assertThat(run("GET", path).reached()).isTrue();
        assertThat(standings.asked).isZero();
    }

    @Test
    void aRequestWithoutASessionAnAdministratorAndAPreflightAreNotOfThisGate() throws Exception {
        standings.answer = REFUSED;
        assertThat(run("OPTIONS", "/api/v1/pnl").reached()).isTrue();

        principal = Optional.empty();
        assertThat(run("GET", "/api/v1/pnl").reached()).isTrue();

        principal = Optional.of(new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.ADMIN));
        assertThat(run("GET", "/api/v1/admin/tenants").reached()).isTrue();
        assertThat(standings.asked).isZero();
    }

    /** BR4.1, NFR4.2: after the new acceptance and before the limit, the body and the key of the repetition. */
    @Test
    void theGateComesRightAfterTheNewAcceptanceAndBeforeWhatSpendsSomething() {
        assertThat(FilterOrder.ACCOUNT_STANDING)
                .isGreaterThan(FilterOrder.TERMS_REACCEPTANCE)
                .isLessThan(FilterOrder.RATE_LIMIT)
                .isLessThan(FilterOrder.SELECTION_BODY_LIMIT)
                .isLessThan(FilterOrder.MODE_GUARD)
                .isLessThan(FilterOrder.IDEMPOTENCY_KEY);
        assertThat(FilterOrder.RATE_LIMIT).isLessThan(FilterOrder.SELECTION_BODY_LIMIT);
    }

    private void assertRefused(Outcome outcome, int status, String code) throws Exception {
        assertThat(outcome.reached()).isFalse();
        MockHttpServletResponse response = outcome.response();
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        assertThat(problem.get("correlationId").asText()).isNotBlank();
    }

    private Outcome run(String method, String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        return new Outcome(chain.getRequest() != null, response);
    }

    private record Outcome(boolean reached, MockHttpServletResponse response) {}

    private final class Standings implements AccountStandings {
        private AccountStanding answer;
        private boolean unavailable;
        private int asked;

        @Override
        public AccountStanding standing(UUID tenantId, UUID userId) {
            assertThat(tenantId).isEqualTo(guest.tenantId());
            assertThat(userId).isEqualTo(guest.userId());
            asked++;
            if (unavailable) {
                throw new AccountStandingUnavailable("synthetic");
            }
            return answer;
        }

        @Override
        public AccountStanding standingLocked(UUID tenantId, UUID userId) {
            throw new AssertionError("A route never locks the account");
        }

        @Override
        public void lockForBuyer(UUID tenantId, UUID userId) {
            throw new AssertionError("A route never locks the account");
        }
    }
}
