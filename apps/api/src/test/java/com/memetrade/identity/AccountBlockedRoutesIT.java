package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.AccountStandingUnavailable;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.TestWallet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U7, Step 7, written before the code (BR3.5, BR4.1, BR4.2; NFR2.1, NFR4.2, NFR4.3, NFR5.3,
 * NFR6.2; SD-4): every guest route of {@code tenancy/route-registry.yml} with the account blocked. What is open is what
 * the U4 opened, less the sending of the registration. Here with the registration on; {@link AccountBlockedRoutesOffIT}
 * repeats everything with it off.
 */
class AccountBlockedRoutesIT extends AbstractPostgresIT {

    private static final String SEND_THE_REGISTRATION = "POST /api/v1/registration";
    private static final String OWN_STANDING = "GET /api/v1/account-standing";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoSpyBean
    private AccountStandings standings;

    private record Guest(UUID tenantId, UUID userId, TestWallet wallet, String token) {}

    @AfterEach
    void noBlocks() {
        reset(standings);
        TestStandings.noBlocks(jdbc);
    }

    /** The reason, who blocked and when are in no answer, open or closed. */
    @Test
    void everyRouteAnswersAsItsListSaysAndNoneTellsTheReason() throws Exception {
        Guest guest = guest();
        block(guest);

        List<String> wrong = new ArrayList<>();
        for (String route : AccountStandingRoutesIT.guestRoutes()) {
            MockHttpServletResponse response = call(route, guest.token());
            String answer = response.getContentAsString();
            boolean refused = response.getStatus() == 403 && codeOf(response).equals("ACCOUNT_BLOCKED");
            if (refused != closed(route)
                    || response.getStatus() >= 500
                    || refused && !"no-store".equals(response.getHeader("Cache-Control"))
                    || answer.contains(TestStandings.BLOCK_REASON)
                    || answer.contains("blockedAt")
                    || answer.contains("adminId")) {
                wrong.add(route + " -> " + response.getStatus() + " " + answer);
            }
        }

        assertThat(wrong).isEmpty();
    }

    /** NFR4.3: the next request of the same token; the person still enters, and reads that the account is blocked. */
    @Test
    void theBlockCountsFromTheNextRequestUntilItsEnd() throws Exception {
        Guest guest = guest();
        assertThat(call("GET /api/v1/account", guest.token()).getStatus()).isEqualTo(200);

        block(guest);
        assertThat(codeOf(call("GET /api/v1/account", guest.token()))).isEqualTo("ACCOUNT_BLOCKED");
        AuthFlow auth = new AuthFlow(mvc, json);
        String entered = auth.accessToken(auth.login(guest.wallet()));
        assertThat(json.readTree(call(OWN_STANDING, entered).getContentAsString()))
                .isEqualTo(json.createObjectNode().put("state", "BLOCKED").putNull("refusalReason"));

        TestStandings.unblock(jdbc, guest.userId());
        assertThat(call("GET /api/v1/account", guest.token()).getStatus()).isEqualTo(200);
    }

    /** NFR6.2: before the limit per person, the limit per address, the size of the body and the key. */
    @Test
    void aRefusalSpendsNoLimitNoBodyAndNoKey() throws Exception {
        Guest guest = guest();
        block(guest);

        for (int call = 0; call < 200; call++) {
            assertThat(codeOf(call("GET /api/v1/scanner/tokens", guest.token())))
                    .isEqualTo("ACCOUNT_BLOCKED");
        }
        for (int call = 0; call < 12; call++) {
            assertThat(codeOf(call(SEND_THE_REGISTRATION, guest.token()))).isEqualTo("ACCOUNT_BLOCKED");
        }
        for (String path : new String[] {"/api/v1/bots", "/api/v1/registration"}) {
            MockHttpServletResponse hugeWithoutAKey = mvc.perform(request(HttpMethod.POST, path)
                            .header("Authorization", "Bearer " + guest.token())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("x".repeat(200_000)))
                    .andReturn()
                    .getResponse();
            assertThat(codeOf(hugeWithoutAKey)).as(path).isEqualTo("ACCOUNT_BLOCKED");
        }
        UUID key = UUID.randomUUID();
        assertThat(codeOf(call("POST /api/v1/feedback", guest.token(), key))).isEqualTo("ACCOUNT_BLOCKED");
        assertThat(codeOf(call("PUT /api/v1/registration", guest.token(), key))).isEqualTo("ACCOUNT_BLOCKED");
        assertThat(jdbc.sql("select count(*) from idempotency_record where idempotency_key = :key")
                        .param("key", key)
                        .query(Long.class)
                        .single())
                .isZero();

        TestStandings.unblock(jdbc, guest.userId());
        assertThat(call("GET /api/v1/scanner/tokens", guest.token()).getStatus())
                .isEqualTo(200);
    }

    /** NFR5.3: the sending of the registration asks, so it stops too; no way out does. */
    @Test
    void whenTheStandingCannotBeReadOnlyWhatAsksStops() throws Exception {
        Guest guest = guest();
        block(guest);
        doThrow(new AccountStandingUnavailable("synthetic")).when(standings).standing(any(), any());

        List<String> wrong = new ArrayList<>();
        for (String route : AccountStandingRoutesIT.guestRoutes()) {
            MockHttpServletResponse response = call(route, guest.token());
            boolean stopped = response.getStatus() == 503 && "SERVICE_UNAVAILABLE".equals(codeOf(response));
            if (stopped != (closed(route) || route.equals(OWN_STANDING))) {
                wrong.add(route + " -> " + response.getStatus() + " " + codeOf(response));
            }
        }

        assertThat(wrong).isEmpty();
    }

    /** BR4.1: before the new acceptance, its gate answers, and lets through only the wallet and the withdrawal. */
    @Test
    void anExpiredAcceptanceComesFirst() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUserWithoutAcceptance(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        String token = auth.accessToken(auth.login(wallet));
        TestStandings.block(jdbc, seeded.tenantId(), seeded.userId());

        assertThat(codeOf(call("GET /api/v1/bots", token))).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
        assertThat(codeOf(call(SEND_THE_REGISTRATION, token))).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
        assertThat(codeOf(call("GET /api/v1/account", token))).isEqualTo("ACCOUNT_BLOCKED");
        assertThat(codeOf(call("GET /api/v1/real/bot-wallet", token))).isEqualTo("NOT_FOUND");
    }

    // ----- helpers -----

    private static boolean closed(String route) {
        return AccountStandingRoutesIT.CLOSED.contains(route) || route.equals(SEND_THE_REGISTRATION);
    }

    private void block(Guest guest) {
        TestStandings.block(jdbc, guest.tenantId(), guest.userId());
    }

    private Guest guest() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        return new Guest(seeded.tenantId(), seeded.userId(), wallet, auth.accessToken(auth.login(wallet)));
    }

    private String codeOf(MockHttpServletResponse response) throws Exception {
        String type = response.getContentType();
        return type != null && type.contains("problem+json")
                ? json.readTree(response.getContentAsString()).path("code").asText()
                : "";
    }

    private MockHttpServletResponse call(String key, String token) throws Exception {
        return call(key, token, UUID.randomUUID());
    }

    private MockHttpServletResponse call(String key, String token, UUID idempotencyKey) throws Exception {
        String[] route = key.split(" ");
        return mvc.perform(request(HttpMethod.valueOf(route[0]), AccountStandingRoutesIT.concrete(route[1]))
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", idempotencyKey.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn()
                .getResponse();
    }
}
