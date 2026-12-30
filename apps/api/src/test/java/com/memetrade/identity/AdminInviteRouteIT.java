package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.identity.infra.RequestDigest;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestRegistrations;
import com.memetrade.testsupport.TestWallet;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Passo 13 (C8; BR1.1 to BR1.5, BR1.8; NFR2.2, NFR4.5, NFR6.3, NFR6.10, NFR9.4): the administrative invitation
 * routes over HTTP. The code is in the first 201 only; a replay with the same key returns the same invitation without
 * it and the idempotency record never holds it.
 */
class AdminInviteRouteIT extends AbstractU3IT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions adminSessions;

    @Autowired
    private RequestDigest requestDigest;

    private AdminSessions.AdminSession admin;

    @BeforeEach
    void setUp() {
        admin = adminSessions.openAdminSession();
    }

    /** Registered negative test of the three ADMIN routes (NFR6.10, AC7.1.4). */
    @Test
    void aGuestTokenIsRefusedWith403AndOneRequestForbiddenEvent() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        String guest = "Bearer " + new AuthFlow(mvc, json).accessToken(new AuthFlow(mvc, json).login(wallet));
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();

        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
            get("/api/v1/admin/invites"),
            issueRequest(tenant, clock.instant().plus(Duration.ofDays(1)), UUID.randomUUID()),
            post("/api/v1/admin/invites/" + invite.inviteId() + "/revoke")
                    .header("Idempotency-Key", UUID.randomUUID().toString())
        }) {
            String correlationId = UUID.randomUUID().toString();
            MockHttpServletResponse response = mvc.perform(
                            request.header("Authorization", guest).header("X-Correlation-Id", correlationId))
                    .andReturn()
                    .getResponse();

            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(json.readTree(response.getContentAsString()).get("code").asText())
                    .isEqualTo("FORBIDDEN_ROLE");
            assertThat(jdbc.sql("""
                                    select count(*) from audit_outbox
                                    where payload->>'correlationId' = :c and payload->>'action' = 'REQUEST_FORBIDDEN'
                                    """).param("c", correlationId).query(Long.class).single())
                    .isEqualTo(1);
        }
        assertThat(invitesOf(tenant)).isZero();
        assertThat(status(invite.inviteId())).isEqualTo("PENDING");
    }

    @Test
    void withoutATokenEveryInvitationRouteIs401() throws Exception {
        assertThat(mvc.perform(get("/api/v1/admin/invites"))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(401);
        assertThat(mvc.perform(issueRequest(UUID.randomUUID(), clock.instant(), UUID.randomUUID()))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(401);
    }

    @Test
    void theIssuanceAnswers201WithTheCodeOnceAndTheReplayReturnsTheSameInvitationWithoutIt() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        UUID key = UUID.randomUUID();

        MockHttpServletResponse first = issue(tenant, clock.instant().plus(Duration.ofDays(2)), key);
        MockHttpServletResponse replay = issue(tenant, clock.instant().plus(Duration.ofDays(2)), key);

        assertThat(first.getStatus()).isEqualTo(201);
        assertThat(first.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode issued = json.readTree(first.getContentAsString());
        String code = issued.get("code").asText();
        assertThat(code).hasSize(43).endsWith(issued.get("codeSuffix").asText());
        assertThat(issued.get("status").asText()).isEqualTo("PENDING");
        assertThat(issued.has("issuedBy")).isFalse();
        assertThat(replay.getStatus()).isEqualTo(201);
        JsonNode replayed = json.readTree(replay.getContentAsString());
        assertThat(replayed.get("inviteId")).isEqualTo(issued.get("inviteId"));
        assertThat(replayed.has("code")).as("never in a replay").isFalse();
        assertThat(replay.getContentAsString()).doesNotContain(code);
        assertThat(invitesOf(tenant)).isEqualTo(1);
        assertThat(OutboxEvents.count(
                        jdbc,
                        AuditActions.INVITE_ISSUED,
                        "invite:" + issued.get("inviteId").asText()))
                .isEqualTo(1);
        String stored = jdbc.sql("select response_body::text from idempotency_record where idempotency_key = :k")
                .param("k", key)
                .query(String.class)
                .single();
        assertThat(stored).doesNotContain(code).contains(issued.get("inviteId").asText());
    }

    @Test
    void theSameKeyWithAnotherBodyIs409AndNothingNewIsCreated() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        UUID key = UUID.randomUUID();
        issue(tenant, clock.instant().plus(Duration.ofDays(2)), key);

        MockHttpServletResponse conflict = issue(tenant, clock.instant().plus(Duration.ofDays(3)), key);

        assertThat(conflict.getStatus()).isEqualTo(409);
        assertThat(json.readTree(conflict.getContentAsString()).get("code").asText())
                .isEqualTo("IDEMPOTENCY_CONFLICT");
        assertThat(invitesOf(tenant)).isEqualTo(1);
    }

    @Test
    void withoutAnIdempotencyKeyTheIssuanceAndTheRevocationAre400AndNothingIsWritten() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        TestInvites.Created invite = TestInvites.pending(jdbc).insert();

        MockHttpServletResponse issuance = mvc.perform(post("/api/v1/admin/invites")
                        .header("Authorization", admin.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tenant, clock.instant().plus(Duration.ofDays(1)))))
                .andReturn()
                .getResponse();
        MockHttpServletResponse revocation = mvc.perform(post("/api/v1/admin/invites/" + invite.inviteId() + "/revoke")
                        .header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();

        assertThat(issuance.getStatus()).isEqualTo(400);
        assertThat(issuance.getContentAsString()).contains("Idempotency-Key");
        assertThat(revocation.getStatus()).isEqualTo(400);
        assertThat(invitesOf(tenant)).isZero();
        assertThat(status(invite.inviteId())).isEqualTo("PENDING");
    }

    @Test
    void aSuspendedTenantOrAValidityOutOfRangeIs422ValidationFailedOnTheField() throws Exception {
        UUID suspended = TestInvites.tenant(jdbc, "SUSPENDED");
        UUID active = TestInvites.tenant(jdbc, "ACTIVE");

        JsonNode tenant = problem(issue(suspended, clock.instant().plus(Duration.ofDays(1)), UUID.randomUUID()), 422);
        JsonNode tooLong = problem(issue(active, clock.instant().plus(Duration.ofDays(31)), UUID.randomUUID()), 422);
        JsonNode tooShort =
                problem(issue(active, clock.instant().plus(Duration.ofMinutes(59)), UUID.randomUUID()), 422);

        assertThat(tenant.get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(tenant.get("fields").get(0).get("field").asText()).isEqualTo("tenantId");
        assertThat(tooLong.get("fields").get(0).get("field").asText()).isEqualTo("expiresAt");
        assertThat(tooShort.get("fields").get(0).get("field").asText()).isEqualTo("expiresAt");
        assertThat(invitesOf(active)).isZero();
        MockHttpServletResponse missing = mvc.perform(post("/api/v1/admin/invites")
                        .header("Authorization", admin.bearer())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenantId\":\"" + active + "\",\"email\":\"" + TestRegistrations.EMAIL + "\"}"))
                .andReturn()
                .getResponse();
        assertThat(missing.getStatus()).isEqualTo(400);
    }

    @Test
    void theListShowsStateValidityAndSuffixButNeverTheCodeNorWhoIssuedIt() throws Exception {
        clock.set(java.time.Instant.parse("2260-01-01T00:00:00Z"));
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        String code = json.readTree(issue(tenant, clock.instant().plus(Duration.ofDays(1)), UUID.randomUUID())
                        .getContentAsString())
                .get("code")
                .asText();

        MockHttpServletResponse response = mvc.perform(
                        get("/api/v1/admin/invites?limit=100").header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();

        assertThat(response.getStatus()).isEqualTo(200);
        String body = response.getContentAsString();
        assertThat(body).doesNotContain(code).doesNotContain("issuedBy").doesNotContain("\"code\"");
        JsonNode page = json.readTree(body);
        assertThat(page.has("nextCursor")).isTrue();
        // Other test classes issue invitations in the same shared database (some at this same clock instant), so the
        // invitation of this test is found by its suffix instead of by its position in the list.
        JsonNode issued = null;
        for (JsonNode item : page.get("items")) {
            if (item.get("codeSuffix").asText().equals(code.substring(39))) {
                issued = item;
            }
        }
        assertThat(issued).as("the invitation of this test is in the list").isNotNull();
        assertThat(issued.get("status").asText()).isEqualTo("PENDING");
        assertThat(issued.has("revokedAt")).isTrue();
    }

    @Test
    void aLimitOutside1To100Is400AndTheDefaultPageIs20() throws Exception {
        for (String limit : new String[] {"0", "101", "abc"}) {
            assertThat(mvc.perform(get("/api/v1/admin/invites?limit=" + limit).header("Authorization", admin.bearer()))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .as(limit)
                    .isEqualTo(400);
        }
        for (int i = 0; i < 21; i++) {
            TestInvites.pending(jdbc).insert();
        }
        JsonNode page = json.readTree(mvc.perform(get("/api/v1/admin/invites").header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse()
                .getContentAsString());
        assertThat(page.get("items")).hasSize(20);
        assertThat(page.get("nextCursor").isNull()).isFalse();
    }

    @Test
    void revocationAnswers200ThenTheSameInvitationAnd404Or409WhenItCannotBeRevoked() throws Exception {
        TestInvites.Created pending = TestInvites.pending(jdbc).insert();
        TestInvites.Created expired = TestInvites.pending(jdbc)
                .expiresAt(clock.instant().minusSeconds(1))
                .insert();
        UUID key = UUID.randomUUID();

        MockHttpServletResponse revoked = revoke(pending.inviteId(), key);
        MockHttpServletResponse replay = revoke(pending.inviteId(), key);
        MockHttpServletResponse again = revoke(pending.inviteId(), UUID.randomUUID());

        assertThat(revoked.getStatus()).isEqualTo(200);
        assertThat(json.readTree(revoked.getContentAsString()).get("status").asText())
                .isEqualTo("REVOKED");
        assertThat(replay.getContentAsString()).isEqualTo(revoked.getContentAsString());
        assertThat(again.getStatus()).isEqualTo(200);
        assertThat(OutboxEvents.count(jdbc, AuditActions.INVITE_REVOKED, "invite:" + pending.inviteId()))
                .isEqualTo(1);
        JsonNode notRevocable = problem(revoke(expired.inviteId(), UUID.randomUUID()), 409);
        assertThat(notRevocable.get("code").asText()).isEqualTo("INVITE_NOT_REVOCABLE");
        assertThat(notRevocable.get("reason").asText()).isEqualTo("EXPIRED");
        assertThat(problem(revoke(UUID.randomUUID(), UUID.randomUUID()), 404)
                        .get("code")
                        .asText())
                .isEqualTo("NOT_FOUND");
        assertThat(mvc.perform(post("/api/v1/admin/invites/not-a-uuid/revoke")
                                .header("Authorization", admin.bearer())
                                .header("Idempotency-Key", UUID.randomUUID().toString()))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(400);
    }

    @Test
    void anIssuedCodeCreatesAnAccountThroughTheGuestEntry() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        String code = json.readTree(issue(tenant, clock.instant().plus(Duration.ofDays(1)), UUID.randomUUID())
                        .getContentAsString())
                .get("code")
                .asText();

        assertThat(new AuthFlow(mvc, json)
                        .createAccount(TestWallet.generate(), code)
                        .getStatus())
                .isEqualTo(200);
    }

    // ----- 261229-cadastro-usuario U2, Step 5, written before the code (BR4.1, BR4.2) -----

    @Test
    void theStoredAnswersOfTheIssuanceAndTheRevocationHoldNeitherTheEmailNorTheCode() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        UUID issuance = UUID.randomUUID();
        UUID revocation = UUID.randomUUID();

        JsonNode issued = created(issue(tenant, clock.instant().plus(Duration.ofDays(1)), issuance));
        revoke(UUID.fromString(issued.get("inviteId").asText()), revocation);

        for (UUID key : new UUID[] {issuance, revocation}) {
            assertThat(storedAnswer(key))
                    .contains(issued.get("inviteId").asText())
                    .doesNotContain(
                            "email", TestRegistrations.EMAIL, issued.get("code").asText());
        }
    }

    @Test
    void theRepetitionShowsTheEmailWhileTheInvitationIsOpenAndThePresentStateAfterwards() throws Exception {
        for (String ended : new String[] {"USED", "REVOKED", "EXPIRED"}) {
            UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
            java.time.Instant expiresAt = clock.instant().plus(Duration.ofDays(1));
            UUID key = UUID.randomUUID();
            UUID invite = UUID.fromString(
                    created(issue(tenant, expiresAt, key)).get("inviteId").asText());

            JsonNode open = created(issue(tenant, expiresAt, key));
            end(invite, ended);
            JsonNode afterwards = created(issue(tenant, expiresAt, key));

            assertThat(open.get("status").asText()).isEqualTo("PENDING");
            assertThat(open.get("email").asText()).isEqualTo(TestRegistrations.EMAIL);
            assertThat(afterwards.get("inviteId").asText()).isEqualTo(invite.toString());
            assertThat(afterwards.get("status").asText()).isEqualTo(ended);
            assertThat(afterwards.get("email").isNull()).as(ended).isTrue();
            assertThat(afterwards.has("code")).isFalse();
            assertThat(invitesOf(tenant)).isEqualTo(1);
        }
    }

    /** ADR-009: a plain digest of a body with an e-mail would let anyone who reads it test every address. */
    @Test
    void theDigestOfTheIssuanceUsesTheKeyAndAnotherEmailIsAConflict() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        java.time.Instant expiresAt = clock.instant().plus(Duration.ofDays(1));
        UUID key = UUID.randomUUID();
        issue(tenant, expiresAt, key);

        MockHttpServletResponse other = send(key, body(tenant, expiresAt, "outra@example.test"));

        JsonNode conflict = problem(other, 409);
        assertThat(conflict.get("code").asText()).isEqualTo("IDEMPOTENCY_CONFLICT");
        assertThat(conflict.get("reason").asText()).isEqualTo("DIFFERENT_CONTENT");
        assertThat(invitesOf(tenant)).isEqualTo(1);
        byte[] sent = body(tenant, expiresAt).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(jdbc.sql("select request_digest from idempotency_record where idempotency_key = :k")
                        .param("k", key)
                        .query(String.class)
                        .single())
                .isEqualTo(requestDigest.ofJson(sent))
                .isNotEqualTo(com.memetrade.identity.domain.idempotency.RequestDigest.ofJson(sent));
    }

    // ----- 261229-cadastro-usuario U2, Step 7 (BR1.1, BR3.3, BR4.3; NFR2.6, NFR4.1) -----

    @Test
    void aMissingOrBadEmailIs422OnTheFieldWithoutTheValueAndDoesNotUseTheKey() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        java.time.Instant expiresAt = clock.instant().plus(Duration.ofDays(1));
        UUID key = UUID.randomUUID();
        String tooLong = "p".repeat(64) + "@" + "exemplo.".repeat(23) + "example.test";
        assertThat(tooLong.length()).isGreaterThan(254);
        String withoutTheField = "{\"tenantId\":\"" + tenant + "\",\"expiresAt\":\"" + expiresAt + "\"}";

        for (String refused : new String[] {
            withoutTheField,
            withoutTheField.replace("}", ",\"email\":null}"),
            body(tenant, expiresAt, "   "),
            body(tenant, expiresAt, "pessoa-sem-arroba"),
            body(tenant, expiresAt, "pessoa duas@example.test"),
            body(tenant, expiresAt, tooLong)
        }) {
            MockHttpServletResponse response = send(key, refused);

            JsonNode problem = problem(response, 422);
            assertThat(problem.get("code").asText()).isEqualTo("VALIDATION_FAILED");
            assertThat(problem.get("fields")).hasSize(1);
            assertThat(problem.get("fields").get(0).get("field").asText()).isEqualTo("email");
            assertThat(response.getContentAsString()).doesNotContain("pessoa", "example.test", "pppp");
        }
        assertThat(invitesOf(tenant)).isZero();
        assertThat(created(send(key, body(tenant, expiresAt))).get("email").asText())
                .as("the key is still free")
                .isEqualTo(TestRegistrations.EMAIL);
    }

    @Test
    void anEmailOfAnotherTypeIs400WithoutTheValue() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        for (String wrong : new String[] {"987654321", "true", "[\"pessoa@example.test\"]"}) {
            MockHttpServletResponse response = send(
                    UUID.randomUUID(),
                    "{\"tenantId\":\"" + tenant + "\",\"expiresAt\":\""
                            + clock.instant().plus(Duration.ofDays(1)) + "\",\"email\":" + wrong + "}");

            assertThat(problem(response, 400).get("code").asText()).isEqualTo("VALIDATION_FAILED");
            assertThat(response.getContentAsString()).doesNotContain("987654321", "pessoa");
        }
        assertThat(invitesOf(tenant)).isZero();
    }

    @Test
    void theListTellsThatTheRegistrationIsOnAndShowsTheEmailOnlyOfTheOpenInvitations() throws Exception {
        // Its own instant: the list is the newest first, and other test classes issue in the same database.
        clock.set(java.time.Instant.parse("2270-01-01T00:00:00Z"));
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        java.time.Instant expiresAt = clock.instant().plus(Duration.ofDays(1));
        java.util.Map<String, String> expected = new java.util.HashMap<>();
        for (String state : new String[] {"PENDING", "USED", "REVOKED", "EXPIRED"}) {
            String invite = created(issue(tenant, expiresAt, UUID.randomUUID()))
                    .get("inviteId")
                    .asText();
            expected.put(invite, state);
            if (state.equals("EXPIRED")) {
                // Past its validity with the e-mail still in the row: hidden before the purge takes it.
                jdbc.sql("update invite set created_at = :created, expires_at = :past where invite_id = :id")
                        .param(
                                "created",
                                java.sql.Timestamp.from(clock.instant().minus(Duration.ofHours(2))))
                        .param("past", java.sql.Timestamp.from(clock.instant().minusSeconds(1)))
                        .param("id", UUID.fromString(invite))
                        .update();
            } else if (!state.equals("PENDING")) {
                end(UUID.fromString(invite), state);
            }
        }

        MockHttpServletResponse response = mvc.perform(
                        get("/api/v1/admin/invites?limit=100").header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();

        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode page = json.readTree(response.getContentAsString());
        assertThat(page.get("registrationRequired").asBoolean()).isTrue();
        java.util.Map<String, String> seen = new java.util.HashMap<>();
        for (JsonNode item : page.get("items")) {
            String invite = item.get("inviteId").asText();
            if (expected.containsKey(invite)) {
                seen.put(invite, item.get("status").asText());
                assertThat(item.has("email")).isTrue();
                assertThat(item.get("email").isNull())
                        .as(seen.get(invite))
                        .isEqualTo(!seen.get(invite).equals("PENDING"));
            }
        }
        assertThat(seen).isEqualTo(expected);
    }

    /** An answer stored by the version before this Unit, up to 24 h old at the deployment (NFR10.4). */
    @Test
    void anAnswerStoredByTheEarlierVersionIsStillRepeated() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        java.time.Instant expiresAt = clock.instant().plus(Duration.ofDays(1));
        UUID key = UUID.randomUUID();
        JsonNode issued = created(issue(tenant, expiresAt, key));
        jdbc.sql("update idempotency_record set response_body = cast(:old as jsonb) where idempotency_key = :key")
                .param("old", """
                        {"inviteId":"%s","tenantId":"%s","status":"PENDING","expiresAt":"%s","createdAt":"%s",
                         "usedAt":null,"revokedAt":null,"codeSuffix":"%s"}
                        """.formatted(
                                issued.get("inviteId").asText(),
                                tenant,
                                expiresAt,
                                clock.instant(),
                                issued.get("codeSuffix").asText()))
                .param("key", key)
                .update();

        JsonNode again = created(issue(tenant, expiresAt, key));

        assertThat(again.get("inviteId")).isEqualTo(issued.get("inviteId"));
        assertThat(again.get("email").asText()).isEqualTo(TestRegistrations.EMAIL);
    }

    // ----- helpers -----

    /** Ends an open invitation as the entrance, the administrator or the time would. */
    private void end(UUID invite, String ended) throws Exception {
        switch (ended) {
            case "USED" ->
                jdbc.sql("""
                                update invite set status = 'USED', used_at = :now, used_by_user_id = :user, email = null
                                where invite_id = :id
                                """)
                        .param("now", java.sql.Timestamp.from(clock.instant()))
                        .param(
                                "user",
                                TestAccounts.betaUser(
                                                jdbc, TestWallet.generate().address())
                                        .userId())
                        .param("id", invite)
                        .update();
            case "REVOKED" ->
                assertThat(revoke(invite, UUID.randomUUID()).getStatus()).isEqualTo(200);
            // The e-mail stays in the row until the purge, and is hidden from the expiry on (BR3.3).
            default ->
                jdbc.sql("update invite set created_at = :created, expires_at = :past where invite_id = :id")
                        .param(
                                "created",
                                java.sql.Timestamp.from(clock.instant().minus(Duration.ofDays(2))))
                        .param("past", java.sql.Timestamp.from(clock.instant().minusSeconds(1)))
                        .param("id", invite)
                        .update();
        }
    }

    private JsonNode created(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(201);
        return json.readTree(response.getContentAsString());
    }

    private String storedAnswer(UUID key) {
        return jdbc.sql("select response_body::text from idempotency_record where idempotency_key = :k")
                .param("k", key)
                .query(String.class)
                .single();
    }

    private MockHttpServletResponse send(UUID key, String body) throws Exception {
        return mvc.perform(post("/api/v1/admin/invites")
                        .header("Authorization", admin.bearer())
                        .header("Idempotency-Key", key.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn()
                .getResponse();
    }

    private MockHttpServletResponse issue(UUID tenant, java.time.Instant expiresAt, UUID key) throws Exception {
        return mvc.perform(issueRequest(tenant, expiresAt, key).header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();
    }

    private MockHttpServletRequestBuilder issueRequest(UUID tenant, java.time.Instant expiresAt, UUID key)
            throws Exception {
        return post("/api/v1/admin/invites")
                .header("Idempotency-Key", key.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(tenant, expiresAt));
    }

    private MockHttpServletResponse revoke(UUID inviteId, UUID key) throws Exception {
        return mvc.perform(post("/api/v1/admin/invites/" + inviteId + "/revoke")
                        .header("Authorization", admin.bearer())
                        .header("Idempotency-Key", key.toString()))
                .andReturn()
                .getResponse();
    }

    private String body(UUID tenant, java.time.Instant expiresAt) throws Exception {
        return body(tenant, expiresAt, TestRegistrations.EMAIL);
    }

    private String body(UUID tenant, java.time.Instant expiresAt, String email) throws Exception {
        return json.writeValueAsString(
                java.util.Map.of("tenantId", tenant.toString(), "expiresAt", expiresAt.toString(), "email", email));
    }

    private JsonNode problem(MockHttpServletResponse response, int status) throws Exception {
        assertThat(response.getStatus()).isEqualTo(status);
        return json.readTree(response.getContentAsString());
    }

    private long invitesOf(UUID tenant) {
        return jdbc.sql("select count(*) from invite where tenant_id = :t")
                .param("t", tenant)
                .query(Long.class)
                .single();
    }

    private String status(UUID inviteId) {
        return jdbc.sql("select status from invite where invite_id = :id")
                .param("id", inviteId)
                .query(String.class)
                .single();
    }
}
