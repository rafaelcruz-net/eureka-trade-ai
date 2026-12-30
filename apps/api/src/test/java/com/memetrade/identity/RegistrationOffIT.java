package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.infra.cpf.CpfVault;
import com.memetrade.identity.web.RegistrationCheckIpLimiter;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U1 (BR5.1, BR4.7; NFR10.1): with the switch off, the entrance by invitation is the one of
 * before, no route of the registration answers and nothing of it is written.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class RegistrationOffIT extends AbstractU3IT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RegistrationCheckIpLimiter limiter;

    @Test
    void theCheckIsNotFoundAndCountsNothing() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        for (int i = 0; i < 12; i++) {
            MockHttpServletResponse response = mvc.perform(
                            post("/api/v1/invites/" + invite.code() + "/registration-check")
                                    .contentType("application/json")
                                    .content("x".repeat(5000)))
                    .andReturn()
                    .getResponse();
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(json.readTree(response.getContentAsString()).get("code").asText())
                    .isEqualTo("NOT_FOUND");
        }
        assertThat(limiter.trackedOrigins()).isZero();
    }

    @Test
    void anInvitationWithoutAnEmailStillServesAndAsksForNothing() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).email(null).insert();

        JsonNode lookup = json.readTree(mvc.perform(get("/api/v1/invites/" + invite.code()))
                .andReturn()
                .getResponse()
                .getContentAsString());

        assertThat(lookup.get("status").asText()).isEqualTo("PENDING");
        assertThat(lookup.get("registrationRequired").asBoolean()).isFalse();
    }

    /** NFR8.5, AC8.2.4: what was written with the switch on stays as it is, and the same keys read it afterwards. */
    @Test
    void aStoredRegistrationSurvivesTheSwitchOffAndIsStillReadableByTheSameKeys() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded account = TestAccounts.betaUser(jdbc, wallet.address());
        ProtectedCpf cpf = vaultOfOneStart()
                .protect(account.userId(), Cpf.parse(TestCpfs.number(85)).orElseThrow());
        jdbc.sql("update user_registration set country = 'BR', cpf_encrypted = :value, cpf_key_version = :version,"
                        + " cpf_fingerprint = :mark where user_id = :id")
                .param("value", cpf.encrypted())
                .param("version", cpf.keyVersion())
                .param("mark", cpf.fingerprint())
                .param("id", account.userId())
                .update();

        assertThat(new AuthFlow(mvc, json).login(wallet).getStatus()).isEqualTo(200);

        byte[] kept = jdbc.sql("select cpf_encrypted from user_registration where user_id = :id")
                .param("id", account.userId())
                .query(byte[].class)
                .single();
        assertThat(kept).isEqualTo(cpf.encrypted());
        assertThat(vaultOfOneStart().masked(account.userId(), kept, cpf.keyVersion()))
                .isEqualTo("***." + TestCpfs.punctuated(85).substring(4, 11) + "-**");
    }

    /** A new vault with the same two keys, as each start of the api with the switch on builds one. */
    private static CpfVault vaultOfOneStart() {
        byte[] encryption = "a".repeat(32).getBytes(StandardCharsets.UTF_8);
        byte[] fingerprint = "f".repeat(32).getBytes(StandardCharsets.UTF_8);
        return new CpfVault(encryption, fingerprint, new SecureRandom(), () -> {});
    }

    @Test
    void theEntranceWorksWithoutARegistrationAndRefusesOneThatCame() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        TestWallet wallet = TestWallet.generate();
        AuthFlow flow = new AuthFlow(mvc, json);
        String message = flow.challenge(wallet).get("message").asText();
        String signature = wallet.sign(message);

        MockHttpServletResponse sent = flow.verifyWithRegistration(
                wallet,
                message,
                signature,
                invite.code(),
                "v1",
                TestRegistrations.json(json, TestRegistrations.portugal()));
        assertThat(sent.getStatus()).isEqualTo(400);
        assertThat(json.readTree(sent.getContentAsString())
                        .get("fields")
                        .get(0)
                        .get("field")
                        .asText())
                .isEqualTo("registration");

        assertThat(flow.verifyWithRegistration(wallet, message, signature, invite.code(), "v1", null)
                        .getStatus())
                .isEqualTo(200);
        assertThat(jdbc.sql("select count(*) from user_registration r join wallet w on w.user_id = r.user_id"
                                + " where w.address = :address")
                        .param("address", wallet.address())
                        .query(Long.class)
                        .single())
                .isZero();
        assertThat(jdbc.sql("select count(*) from invite where invite_id = :id and email is not null")
                        .param("id", invite.inviteId())
                        .query(Long.class)
                        .single())
                .as("the use of the invitation erases the e-mail with the switch off too")
                .isZero();
    }
}
