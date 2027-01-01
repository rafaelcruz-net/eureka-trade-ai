package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 261229-cadastro-usuario U6, Step 10, written before the code (BR4.6, BR1.1, BR3.1; NFR8.8): with the registration off,
 * the list goes on with the account only, and reading, changing and correcting are 404 before the body is read.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class AdminUsersOffIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions sessions;

    @Test
    void theListGoesOnWithTheAccountOnly() throws Exception {
        TestAccounts.Seeded person =
                TestAccounts.betaUser(jdbc, TestWallet.generate().address());

        JsonNode page = json.readTree(as(
                        sessions.openAdminSession().bearer(),
                        post("/api/v1/admin/users/search"),
                        "{\"term\":\"" + person.walletAddress() + "\"}")
                .getContentAsString());

        JsonNode row = page.get("items").get(0);
        assertThat(row.get("userId").asText()).isEqualTo(person.userId().toString());
        assertThat(row.get("state").asText()).isEqualTo("ACTIVE");
        assertThat(row.has("registration")).isTrue();
        assertThat(row.get("registration").isNull()).isTrue();
        assertThat(page.toString()).doesNotContain(TestRegistrations.FULL_NAME, TestRegistrations.EMAIL);
    }

    /** U7, Step 9 (BR1.1, BR6.1): the block needs no registration. */
    @Test
    void theBlockAndTheUnblockWorkTheSame() throws Exception {
        TestAccounts.Seeded person =
                TestAccounts.betaUser(jdbc, TestWallet.generate().address());
        // The row of the block points to the account of who blocked.
        TestAccounts.Seeded administrator =
                TestAccounts.betaUser(jdbc, TestWallet.generate().address());
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :u")
                .param("u", administrator.userId())
                .update();
        String admin = sessions.openAdminSessionFor(administrator.tenantId(), administrator.userId())
                .bearer();
        String account = "/api/v1/admin/users/" + person.userId();
        String search = "{\"state\":\"BLOCKED\",\"term\":\"" + person.walletAddress() + "\"}";

        assertThat(as(admin, post(account + "/block"), "{\"reason\":\"Motivo de teste\"}")
                        .getStatus())
                .isEqualTo(204);
        JsonNode blocked = json.readTree(
                as(admin, post("/api/v1/admin/users/search"), search).getContentAsString());
        assertThat(blocked.get("items")).singleElement().satisfies(row -> {
            assertThat(row.get("state").asText()).isEqualTo("BLOCKED");
            assertThat(row.get("registration").isNull()).isTrue();
        });
        assertThat(as(admin, post(account + "/unblock"), "{\"reason\":\"Motivo de teste\"}")
                        .getStatus())
                .isEqualTo(204);
        assertThat(json.readTree(as(admin, post("/api/v1/admin/users/search"), search)
                                .getContentAsString())
                        .get("items"))
                .isEmpty();
    }

    @Test
    void readingChangingAndCorrectingAre404BeforeTheBody() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded person = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        String guest = "Bearer " + auth.accessToken(auth.login(wallet));
        String admin = sessions.openAdminSession().bearer();
        String ofThePerson = "/api/v1/admin/users/" + person.userId() + "/registration";

        for (int call = 0; call < 12; call++) {
            assertIs404(as(guest, put("/api/v1/registration"), "not json " + "a".repeat(5000)));
        }
        assertIs404(as(guest, get("/api/v1/registration"), null));
        assertIs404(as(admin, get(ofThePerson), null));
        assertIs404(as(admin, put(ofThePerson), "not json " + "a".repeat(9000)));
    }

    private void assertIs404(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(404);
        assertThat(json.readTree(response.getContentAsString()).get("code").asText())
                .isEqualTo("NOT_FOUND");
    }

    private MockHttpServletResponse as(String bearer, MockHttpServletRequestBuilder request, String body)
            throws Exception {
        request.header("Authorization", bearer)
                .header("Idempotency-Key", UUID.randomUUID().toString());
        if (body != null) {
            request.contentType("application/json").content(body);
        }
        return mvc.perform(request).andReturn().getResponse();
    }
}
