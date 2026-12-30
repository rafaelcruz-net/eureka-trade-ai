package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U1, Step 15 (F1, F3; BR2.3, BR4.2, BR4.4, BR4.8; contract C1): the invitation says whether the
 * registration is asked for, and the entrance repeats every check over HTTP.
 */
@TestPropertySource(properties = "memetrade.registration.enabled=true")
class RegistrationVerifyRouteIT extends AbstractU3IT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private AuthFlow flow;

    @BeforeEach
    void flow() {
        flow = new AuthFlow(mvc, json);
        jdbc.sql("delete from user_registration").update();
    }

    @Test
    void theInvitationAsksForTheRegistrationAndNeverShowsTheEmail() throws Exception {
        TestInvites.Created open = TestInvites.pending(jdbc).insert();
        TestInvites.Created noEmail = TestInvites.pending(jdbc).email(null).insert();
        TestInvites.Created revoked =
                TestInvites.pending(jdbc).email(null).revokedAt(clock.instant()).insert();

        String answer = lookup(open.code());
        assertThat(json.readTree(answer).get("status").asText()).isEqualTo("PENDING");
        assertThat(json.readTree(answer).get("registrationRequired").asBoolean())
                .isTrue();
        assertThat(answer).doesNotContain(TestRegistrations.EMAIL);
        assertThat(json.readTree(lookup(noEmail.code())).get("status").asText()).isEqualTo("EMAIL_MISSING");
        assertThat(json.readTree(lookup(revoked.code())).get("status").asText()).isEqualTo("REVOKED");
    }

    @Test
    void aRightRegistrationOpensTheSessionWithoutAnyValueInTheAnswer() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();

        MockHttpServletResponse response = enter(invite, TestRegistrations.json(json, TestRegistrations.brazil(3)));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(json.readTree(response.getContentAsString()).fieldNames())
                .toIterable()
                .containsExactlyInAnyOrder("accessToken", "accessTokenExpiresAt", "sessionExpiresAt", "role");
    }

    @Test
    void aMissingOrWrongRegistrationIsRefusedWithThePrefixAndTheMessageIsNotSpent() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        TestWallet wallet = TestWallet.generate();
        String message = flow.challenge(wallet).get("message").asText();
        String signature = wallet.sign(message);

        JsonNode missing = problem(
                flow.verifyWithRegistration(wallet, message, signature, invite.code(), "v1", null),
                422,
                "VALIDATION_FAILED");
        assertThat(missing.get("fields").get(0).get("field").asText()).isEqualTo("registration");
        JsonNode wrong = problem(
                flow.verifyWithRegistration(
                        wallet, message, signature, invite.code(), "v1", changed(r -> r.put("email", "x"))),
                422,
                "VALIDATION_FAILED");
        assertThat(wrong.get("fields").get(0).get("field").asText()).isEqualTo("registration.email");
        JsonNode number = problem(
                flow.verifyWithRegistration(
                        wallet, message, signature, invite.code(), "v1", changed(r -> r.put("cpf", 12345))),
                400,
                "VALIDATION_FAILED");
        assertThat(number.get("fields").get(0).get("field").asText()).isEqualTo("registration.cpf");
        assertThat(number.toString()).doesNotContain("12345");
        problem(
                flow.verifyWithRegistration(
                        wallet, message, signature, invite.code(), "v1", changed(r -> r.put("other", "x"))),
                400,
                "VALIDATION_FAILED");

        assertThat(flow.verifyWithRegistration(wallet, message, signature, invite.code(), "v1", changed(r -> {}))
                        .getStatus())
                .as("the same signed message still serves")
                .isEqualTo(200);
    }

    @Test
    void theAgeTheEmailAndTheCpfAreRefusedWithTheirCodesAndTheInvitationStaysOpen() throws Exception {
        TestInvites.Created first = TestInvites.pending(jdbc).insert();
        TestInvites.Created second = TestInvites.pending(jdbc).insert();
        TestInvites.Created noEmail = TestInvites.pending(jdbc).email(null).insert();
        assertThat(enter(first, TestRegistrations.json(json, TestRegistrations.brazil(5)))
                        .getStatus())
                .isEqualTo(200);

        problem(enter(second, changed(r -> r.put("birthDate", "2015-04-13"))), 422, "UNDERAGE");
        problem(enter(second, changed(r -> r.put("email", "outra@example.test"))), 422, "INVITE_EMAIL_MISMATCH");
        JsonNode repeated = problem(
                enter(second, TestRegistrations.json(json, TestRegistrations.brazil(5))),
                409,
                "REGISTRATION_NOT_ACCEPTED");
        assertThat(repeated.has("fields") && !repeated.get("fields").isEmpty()).isFalse();
        assertThat(repeated.toString().toLowerCase()).doesNotContain("cpf");
        assertThat(problem(enter(noEmail, changed(r -> {})), 422, "INVITE_INVALID")
                        .get("reason")
                        .asText())
                .isEqualTo("EMAIL_MISSING");
        assertThat(enter(second, changed(r -> {})).getStatus()).isEqualTo(200);
    }

    /** BR4.4: five attempts of one invitation in an hour, answered with the wait. */
    @Test
    void theSixthAttemptOfAnInvitationWaits() throws Exception {
        TestInvites.Created taken = TestInvites.pending(jdbc).insert();
        enter(taken, TestRegistrations.json(json, TestRegistrations.brazil(6)));
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        ObjectNode repeated = TestRegistrations.json(json, TestRegistrations.brazil(6));
        for (int i = 0; i < 5; i++) {
            problem(enter(invite, repeated), 409, "REGISTRATION_NOT_ACCEPTED");
            clock.advance(java.time.Duration.ofMinutes(1));
        }

        MockHttpServletResponse sixth = enter(invite, changed(r -> {}));

        assertThat(problem(sixth, 429, "RATE_LIMITED").get("reason").asText()).isEqualTo("INVITE_LIMIT");
        assertThat(Integer.parseInt(sixth.getHeader("Retry-After"))).isBetween(1, 3600);
    }

    /** NFR8.3: the answer was lost and the person tries again, with the same signature and with a new one. */
    @Test
    void anotherAttemptAfterALostAnswerNeverCreatesASecondAccount() throws Exception {
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();
        TestWallet wallet = TestWallet.generate();
        String message = flow.challenge(wallet).get("message").asText();
        String signature = wallet.sign(message);
        ObjectNode registration = TestRegistrations.json(json, TestRegistrations.brazil(7));
        assertThat(flow.verifyWithRegistration(wallet, message, signature, invite.code(), "v1", registration)
                        .getStatus())
                .isEqualTo(200);

        assertThat(flow.verifyWithRegistration(wallet, message, signature, invite.code(), "v1", registration)
                        .getStatus())
                .as("the message was spent")
                .isBetween(400, 499);
        clock.advance(java.time.Duration.ofSeconds(20));
        String again = flow.challenge(wallet).get("message").asText();
        assertThat(flow.verifyWithRegistration(wallet, again, wallet.sign(again), invite.code(), "v1", registration)
                        .getStatus())
                .isBetween(400, 499);

        assertThat(jdbc.sql("select count(*) from user_registration")
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
        assertThat(jdbc.sql("select count(*) from wallet where address = :address")
                        .param("address", wallet.address())
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
        assertThat(flow.login(wallet).getStatus())
                .as("the account of the first attempt")
                .isEqualTo(200);
    }

    /** BR4.8: without an invitation nobody asks for a registration, so nothing is spent, counted or recorded. */
    @Test
    void aRegistrationWithoutAnInvitationIsRefusedBeforeAnythingElse() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        String message = flow.challenge(wallet).get("message").asText();
        long rejected = rejectedEvents();

        for (int i = 0; i < 12; i++) {
            JsonNode refused = problem(
                    flow.verifyWithRegistration(
                            wallet, message, wallet.sign(message), null, null, changed(r -> r.put("email", "x"))),
                    400,
                    "VALIDATION_FAILED");
            assertThat(refused.get("fields").get(0).get("field").asText()).isEqualTo("registration");
        }

        assertThat(rejectedEvents()).isEqualTo(rejected);
        assertThat(flow.verify(wallet, message, wallet.sign(message)).getStatus())
                .as("neither the limit nor the message was spent")
                .isEqualTo(200);
    }

    private long rejectedEvents() {
        return OutboxEvents.payloads(jdbc, AuditActions.LOGIN_REJECTED).size();
    }

    private ObjectNode changed(Consumer<ObjectNode> change) {
        ObjectNode registration = TestRegistrations.json(json, TestRegistrations.portugal());
        change.accept(registration);
        return registration;
    }

    private MockHttpServletResponse enter(TestInvites.Created invite, ObjectNode registration) throws Exception {
        TestWallet wallet = TestWallet.generate();
        String message = flow.challenge(wallet).get("message").asText();
        clock.advance(java.time.Duration.ofSeconds(20));
        return flow.verifyWithRegistration(wallet, message, wallet.sign(message), invite.code(), "v1", registration);
    }

    private String lookup(String code) throws Exception {
        return mvc.perform(get("/api/v1/invites/" + code))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private JsonNode problem(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        JsonNode problem = json.readTree(response.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo(code);
        return problem;
    }
}
