package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.web.RegistrationCheckIpLimiter;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestStandings;
import com.memetrade.testsupport.TestWallet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U4, Step 8, written before the code (BR1.1, BR7.2, C2): with the registration off nobody
 * completes one and nothing is counted, and the standing is ACTIVE for everybody.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class RegistrationEntryOffIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RegistrationCheckIpLimiter limiter;

    @Test
    void theRouteIsNotFoundWithoutReadingAndTheStandingIsActive() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        String token = auth.accessToken(auth.login(wallet));
        TestStandings.makeRefused(jdbc, person.tenantId(), person.userId());

        for (int call = 0; call < 12; call++) {
            MockHttpServletResponse response = mvc.perform(post("/api/v1/registration")
                            .header("Authorization", "Bearer " + token)
                            .contentType("application/json")
                            .content("x".repeat(5000)))
                    .andReturn()
                    .getResponse();
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(json.readTree(response.getContentAsString()).get("code").asText())
                    .isEqualTo("NOT_FOUND");
        }
        assertThat(limiter.trackedOrigins()).isZero();

        assertThat(json.readTree(mvc.perform(get("/api/v1/account-standing").header("Authorization", "Bearer " + token))
                        .andReturn()
                        .getResponse()
                        .getContentAsString()))
                .isEqualTo(json.readTree("{\"state\":\"ACTIVE\",\"refusalReason\":null}"));
    }
}
