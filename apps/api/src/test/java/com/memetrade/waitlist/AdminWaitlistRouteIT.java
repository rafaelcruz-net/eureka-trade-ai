package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestInvites;
import com.memetrade.testsupport.TestWallet;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 261221-site-comercial U3, Step 5 (C3; BR1.1 to BR1.3, BR2.4, BR2.5, BR3.2, BR4.6; S8, S9, S13): the three routes of
 * the waitlist of the administrator over HTTP. The public request is OFF here, the default of the product (S13); with
 * it on, WaitlistRouteIT reads the same list.
 */
class AdminWaitlistRouteIT extends AbstractU3IT {

    private static final String LIST = "/api/v1/admin/waitlist/requests";
    private static final String PERSON = "admin-probe-6120";
    private static final String EMAIL = PERSON + "@example.com";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions adminSessions;

    private AdminSessions.AdminSession admin;
    private Instant now;

    @BeforeEach
    void emptyList() {
        WaitlistTables.clear();
        admin = adminSessions.openAdminSession();
        now = clock.instant();
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    // ----- access (BR1.1, S9) -----

    /** Registered negative test of the three ADMIN routes. */
    @Test
    void aGuestTokenIsRefusedWith403AndOneRequestForbiddenEvent() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        String guest = "Bearer " + new AuthFlow(mvc, json).accessToken(new AuthFlow(mvc, json).login(wallet));
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        UUID request = WaitlistTables.insert(jdbc, EMAIL, now);

        for (MockHttpServletRequestBuilder call : calls(request, tenant)) {
            String correlationId = UUID.randomUUID().toString();
            MockHttpServletResponse response = mvc.perform(
                            call.header("Authorization", guest).header("X-Correlation-Id", correlationId))
                    .andReturn()
                    .getResponse();

            assertThat(code(response, 403)).isEqualTo("FORBIDDEN_ROLE");
            assertThat(response.getContentAsString()).doesNotContain(PERSON);
            assertThat(jdbc.sql("""
                                    select count(*) from audit_outbox
                                    where payload->>'correlationId' = :c and payload->>'action' = 'REQUEST_FORBIDDEN'
                                    """).param("c", correlationId).query(Long.class).single())
                    .isEqualTo(1);
        }
        assertThat(WaitlistTables.exists(jdbc, request)).isTrue();
        assertThat(invitesOf(tenant)).isZero();
    }

    @Test
    void withoutATokenEveryRouteIs401WithoutData() throws Exception {
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        UUID request = WaitlistTables.insert(jdbc, EMAIL, now);

        for (MockHttpServletRequestBuilder call : calls(request, tenant)) {
            MockHttpServletResponse response = mvc.perform(call).andReturn().getResponse();
            assertThat(code(response, 401)).isEqualTo("UNAUTHENTICATED");
            assertThat(response.getContentAsString()).doesNotContain(PERSON);
        }
        assertThat(WaitlistTables.exists(jdbc, request)).isTrue();
        assertThat(invitesOf(tenant)).isZero();
    }

    // ----- the list (BR1.2, BR1.3, S8) -----

    @Test
    void theListIsOldestFirstWithTheDeletionDateAndIsNotCached() throws Exception {
        UUID newer = WaitlistTables.insert(jdbc, "newer-" + EMAIL, now.minus(Duration.ofDays(1)));
        UUID older = WaitlistTables.insert(jdbc, "older-" + EMAIL, now.minus(Duration.ofDays(80)));

        MockHttpServletResponse response = list("");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode page = json.readTree(response.getContentAsString());
        assertThat(page.get("items"))
                .extracting(item -> item.get("requestId").asText())
                .containsExactly(older.toString(), newer.toString());
        JsonNode first = page.get("items").get(0);
        assertThat(first.properties())
                .extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder("requestId", "email", "requestedAt", "deleteBy");
        assertThat(first.get("email").asText()).isEqualTo("older-" + EMAIL);
        assertThat(Duration.between(
                        Instant.parse(first.get("requestedAt").asText()),
                        Instant.parse(first.get("deleteBy").asText())))
                .isEqualTo(Duration.ofDays(90));
        assertThat(page.has("nextCursor")).isTrue();
        assertThat(page.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void theDefaultPageIs50AndTheCursorGivesTheRestWithoutRepeating() throws Exception {
        WaitlistTables.insertMany(jdbc, "page", 60, now.minus(Duration.ofDays(2)));

        JsonNode first = json.readTree(list("").getContentAsString());
        JsonNode second = json.readTree(
                list("?cursor=" + first.get("nextCursor").asText()).getContentAsString());

        assertThat(first.get("items")).hasSize(50);
        assertThat(second.get("items")).hasSize(10);
        assertThat(second.get("nextCursor").isNull()).isTrue();
        List<String> ids = new ArrayList<>();
        first.get("items").forEach(item -> ids.add(item.get("requestId").asText()));
        second.get("items").forEach(item -> ids.add(item.get("requestId").asText()));
        assertThat(ids).hasSize(60).doesNotHaveDuplicates();
    }

    @Test
    void aLimitOutside1To100OrAnUnreadableCursorIs400() throws Exception {
        for (String query : new String[] {"?limit=0", "?limit=101", "?limit=abc", "?cursor=not-a-cursor"}) {
            assertThat(code(list(query), 400)).as(query).isEqualTo("VALIDATION_FAILED");
        }
        assertThat(list("?limit=1").getStatus()).isEqualTo(200);
        assertThat(list("?limit=100").getStatus()).isEqualTo(200);
    }

    @Test
    void aRequestThatCompletedItsTermIsNotListedAndIsNotInvitedButIsDeleted() throws Exception {
        UUID expired = WaitlistTables.insert(jdbc, EMAIL, now.minus(Duration.ofDays(90)));
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");

        assertThat(json.readTree(list("").getContentAsString()).get("items")).isEmpty();
        assertThat(code(invite(expired, tenant, UUID.randomUUID()), 404)).isEqualTo("WAITLIST_REQUEST_NOT_FOUND");
        assertThat(delete(expired, UUID.randomUUID()).getStatus()).isEqualTo(204);
        assertThat(WaitlistTables.exists(jdbc, expired)).isFalse();
    }

    // ----- the invitation (BR2.4, BR2.5) -----

    @Test
    void theInvitationAnswers201WithTheCodeOnceAndTheRepetitionWithoutIt() throws Exception {
        UUID request = WaitlistTables.insert(jdbc, EMAIL, now);
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        UUID key = UUID.randomUUID();

        MockHttpServletResponse first = invite(request, tenant, key);
        MockHttpServletResponse again = invite(request, tenant, key);

        assertThat(first.getStatus()).isEqualTo(201);
        assertThat(first.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode issued = json.readTree(first.getContentAsString());
        assertThat(issued.get("code").asText())
                .hasSize(43)
                .endsWith(issued.get("codeSuffix").asText());
        assertThat(issued.get("status").asText()).isEqualTo("PENDING");
        assertThat(issued.has("usedAt") && issued.has("revokedAt")).isTrue();
        assertThat(issued.get("email").asText()).isEqualTo(EMAIL);
        assertThat(again.getStatus()).isEqualTo(201);
        assertThat(again.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode repeated = json.readTree(again.getContentAsString());
        assertThat(repeated.get("inviteId")).isEqualTo(issued.get("inviteId"));
        assertThat(repeated.get("createdAt")).isEqualTo(issued.get("createdAt"));
        assertThat(repeated.has("code")).isFalse();
        assertThat(json.readTree(list("").getContentAsString()).get("items")).isEmpty();
        assertThat(invitesOf(tenant)).isEqualTo(1);
    }

    @Test
    void anInvalidTenantOrValidityIs422OnTheFieldAndTheRequestStays() throws Exception {
        UUID request = WaitlistTables.insert(jdbc, EMAIL, now);
        UUID suspended = TestInvites.tenant(jdbc, "SUSPENDED");
        UUID active = TestInvites.tenant(jdbc, "ACTIVE");

        JsonNode tenant = problem(invite(request, suspended, UUID.randomUUID()), 422);
        JsonNode validity = problem(
                send(inviteCall(request, body(active, now.plus(Duration.ofDays(31))))
                        .header("Idempotency-Key", UUID.randomUUID().toString())),
                422);

        assertThat(tenant.get("fields").get(0).get("field").asText()).isEqualTo("tenantId");
        assertThat(validity.get("fields").get(0).get("field").asText()).isEqualTo("expiresAt");
        assertThat(WaitlistTables.exists(jdbc, request)).isTrue();
        assertThat(invitesOf(active)).isZero();
    }

    /** The missing key, an id or a body out of the format, and a body that tries to carry more than C3. */
    @Test
    void aMalformedCallIs400AndNothingChanges() throws Exception {
        UUID request = WaitlistTables.insert(jdbc, EMAIL, now);
        UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
        String valid = body(tenant, now.plus(Duration.ofDays(1)));
        String key = UUID.randomUUID().toString();

        assertThat(problem(send(inviteCall(request, valid)), 400).toString()).contains("Idempotency-Key");
        assertThat(problem(send(post(LIST + "/" + request + "/delete")), 400).toString())
                .contains("Idempotency-Key");
        assertThat(code(send(post(LIST + "/not-a-uuid/delete").header("Idempotency-Key", key)), 400))
                .isEqualTo("VALIDATION_FAILED");
        JsonNode missing = problem(send(inviteCall(request, "{}").header("Idempotency-Key", key)), 400);
        assertThat(missing.get("fields"))
                .extracting(field -> field.get("field").asText())
                .containsExactly("tenantId", "expiresAt");
        assertThat(send(inviteCall(request, "not json").header("Idempotency-Key", key))
                        .getStatus())
                .isEqualTo(400);
        String withEmail = valid.replace("}", ",\"email\":\"" + EMAIL + "\"}");
        assertThat(send(inviteCall(request, withEmail).header("Idempotency-Key", key))
                        .getStatus())
                .isEqualTo(400);

        assertThat(WaitlistTables.exists(jdbc, request)).isTrue();
        assertThat(invitesOf(tenant)).isZero();
    }

    // ----- the deletion (BR3.2) -----

    @Test
    void theDeletionAnswers204AlsoWhenRepeatedAnd404WithAnotherKey() throws Exception {
        UUID request = WaitlistTables.insert(jdbc, EMAIL, now);
        UUID other = WaitlistTables.insert(jdbc, "other-" + EMAIL, now);
        UUID key = UUID.randomUUID();

        MockHttpServletResponse first = delete(request, key);

        assertThat(first.getStatus()).isEqualTo(204);
        assertThat(first.getContentAsString()).isEmpty();
        assertThat(first.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(delete(request, key).getStatus()).isEqualTo(204);
        assertThat(code(delete(request, UUID.randomUUID()), 404)).isEqualTo("WAITLIST_REQUEST_NOT_FOUND");
        JsonNode conflict = problem(delete(other, key), 409);
        assertThat(conflict.get("code").asText()).isEqualTo("IDEMPOTENCY_CONFLICT");
        assertThat(conflict.get("reason").asText()).isEqualTo("DIFFERENT_CONTENT");
        assertThat(WaitlistTables.exists(jdbc, other)).isTrue();
    }

    // ----- privacy (BR4.6) -----

    @Test
    void theEmailAndTheCodeAreInNoLogErrorAuditOrStoredAnswer() throws Exception {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        root.addAppender(logs);
        List<String> seen = new ArrayList<>();
        String invitationCode;
        try {
            UUID invited = WaitlistTables.insert(jdbc, EMAIL, now);
            UUID deleted = WaitlistTables.insert(jdbc, "deleted-" + EMAIL, now);
            UUID suspended = TestInvites.tenant(jdbc, "SUSPENDED");
            UUID tenant = TestInvites.tenant(jdbc, "ACTIVE");
            UUID key = UUID.randomUUID();
            list("");
            seen.add(invite(invited, suspended, key).getContentAsString());
            invitationCode = json.readTree(invite(invited, tenant, key).getContentAsString())
                    .get("code")
                    .asText();
            // 261229-cadastro-usuario U2 (BR4.1): the 201 repeated now shows the e-mail of the open invitation, on
            // purpose; it is the only answer left out of the search, and it still has no code.
            JsonNode repeated = json.readTree(invite(invited, tenant, key).getContentAsString());
            assertThat(repeated.get("email").asText()).isEqualTo(EMAIL);
            assertThat(repeated.toString()).doesNotContain(invitationCode);
            seen.add(invite(invited, tenant, UUID.randomUUID()).getContentAsString());
            UUID deletion = UUID.randomUUID();
            seen.add(delete(deleted, deletion).getContentAsString());
            seen.add(delete(invited, deletion).getContentAsString());
            seen.add(send(inviteCall(invited, "{\"email\":\"" + EMAIL + "\"}")
                            .header("Idempotency-Key", UUID.randomUUID().toString()))
                    .getContentAsString());
        } finally {
            root.detachAppender(logs);
        }
        for (ILoggingEvent event : List.copyOf(logs.list)) {
            seen.add(event.getFormattedMessage()
                    + event.getMDCPropertyMap()
                    + (event.getThrowableProxy() == null
                            ? ""
                            : ThrowableProxyUtil.asString(event.getThrowableProxy())));
        }
        seen.addAll(jdbc.sql("select payload::text from audit_outbox order by created_at desc limit 20")
                .query(String.class)
                .list());
        seen.addAll(jdbc.sql("""
                        select coalesce(response_body::text, '') || scope from idempotency_record
                        where scope like '%admin.waitlist.%'
                        """).query(String.class).list());

        assertThat(seen).isNotEmpty().allSatisfy(text -> assertThat(text).doesNotContain(PERSON, invitationCode));
        assertThat(logs.list)
                .filteredOn(event -> event.getLoggerName().endsWith("AdminWaitlistController"))
                .extracting(ILoggingEvent::getFormattedMessage)
                .containsExactly(
                        "Waitlist request invited: route=" + LIST + "/{requestId}/invite, replayed=false",
                        "Waitlist request invited: route=" + LIST + "/{requestId}/invite, replayed=true",
                        "Waitlist request deleted: route=" + LIST + "/{requestId}/delete, replayed=false");
    }

    // ----- helpers -----

    private MockHttpServletRequestBuilder[] calls(UUID request, UUID tenant) throws Exception {
        return new MockHttpServletRequestBuilder[] {
            get(LIST),
            inviteCall(request, body(tenant, now.plus(Duration.ofDays(1))))
                    .header("Idempotency-Key", UUID.randomUUID().toString()),
            post(LIST + "/" + request + "/delete")
                    .header("Idempotency-Key", UUID.randomUUID().toString())
        };
    }

    private MockHttpServletResponse list(String query) throws Exception {
        return send(get(LIST + query));
    }

    private MockHttpServletResponse invite(UUID request, UUID tenant, UUID key) throws Exception {
        return send(inviteCall(request, body(tenant, now.plus(Duration.ofDays(1))))
                .header("Idempotency-Key", key.toString()));
    }

    private MockHttpServletResponse delete(UUID request, UUID key) throws Exception {
        return send(post(LIST + "/" + request + "/delete").header("Idempotency-Key", key.toString()));
    }

    private static MockHttpServletRequestBuilder inviteCall(UUID request, String body) {
        return post(LIST + "/" + request + "/invite")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder call) throws Exception {
        return mvc.perform(call.header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();
    }

    private String body(UUID tenant, Instant expiresAt) throws Exception {
        return json.writeValueAsString(Map.of("tenantId", tenant.toString(), "expiresAt", expiresAt.toString()));
    }

    private JsonNode problem(MockHttpServletResponse response, int status) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        return json.readTree(response.getContentAsString());
    }

    private String code(MockHttpServletResponse response, int status) throws Exception {
        return problem(response, status).get("code").asText();
    }

    private long invitesOf(UUID tenant) {
        return jdbc.sql("select count(*) from invite where tenant_id = :tenant")
                .param("tenant", tenant)
                .query(Long.class)
                .single();
    }
}
