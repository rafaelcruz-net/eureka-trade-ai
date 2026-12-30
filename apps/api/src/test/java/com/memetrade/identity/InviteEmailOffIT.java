package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotencyRequest;
import com.memetrade.identity.api.IdempotencyScope;
import com.memetrade.identity.api.IdempotentOperation;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.InviteView;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.invite.IdentityDirectory;
import com.memetrade.identity.domain.invite.InviteCodes;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.invite.InviteService;
import com.memetrade.identity.infra.InviteEmailPurgeJob;
import com.memetrade.identity.infra.RequestDigest;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.TestInvites;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U2 (BR1.4, BR4.1, F7; US8.2): the administrative invitation routes with the registration off.
 * The first case was written before the code (Step 5).
 */
@TestPropertySource(properties = "memetrade.registration.enabled=false")
class InviteEmailOffIT extends AbstractU3IT {

    private static final String EMAIL = "pessoa@example.test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions adminSessions;

    @Autowired
    private InviteRepository repository;

    @Autowired
    private IdentityDirectory directory;

    @Autowired
    private InviteCodes codes;

    @Autowired
    private AuditEventPublisher audit;

    @Autowired
    private IdempotencyGuard idempotency;

    @Autowired
    private RequestDigest requestDigest;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private InviteEmailPurgeJob purge;

    private final Principal principal = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.ADMIN);
    private AdminSessions.AdminSession admin;
    private UUID tenant;
    private Instant expiresAt;

    @BeforeEach
    void anAdministratorAndATenant() {
        admin = adminSessions.openAdminSessionFor(principal.tenantId(), principal.userId());
        tenant = TestInvites.tenant(jdbc, "ACTIVE");
        expiresAt = clock.instant().plus(Duration.ofDays(1));
    }

    /** SD-1: the repetition is recognised before the refusal, and the open invitation keeps its e-mail. */
    @Test
    void anIssuanceMadeWithTheRegistrationOnIsAnsweredAgainAfterItIsTurnedOff() throws Exception {
        UUID key = UUID.randomUUID();
        InviteView issued = issuedWithTheRegistrationOn(key);

        MockHttpServletResponse again = issue(key, EMAIL);

        assertThat(again.getStatus()).as(again.getContentAsString()).isEqualTo(201);
        JsonNode answer = json.readTree(again.getContentAsString());
        assertThat(answer.get("inviteId").asText()).isEqualTo(issued.inviteId().toString());
        assertThat(answer.get("email").asText()).isEqualTo(EMAIL);
        assertThat(answer.has("code")).isFalse();
        assertThat(invites()).isEqualTo(1);
    }

    /** F7, RD-5 (Step 6): what was issued with the registration on is still erased with it off. */
    @Test
    void theEmailsAreErasedWithTheRegistrationOff() throws Exception {
        UUID invite = issuedWithTheRegistrationOn(UUID.randomUUID()).inviteId();
        clock.set(expiresAt.plusSeconds(1));

        assertThat(purge.runOnce().succeeded()).isTrue();

        assertThat(repository.findById(invite).orElseThrow().email()).isEmpty();
    }

    /** BR1.4 (Step 7): nothing personal is received with the registration off, and the refusal does not use the key. */
    @Test
    void anEmailIsRefusedWith400AndAnIssuanceWithoutItWorksAsBefore() throws Exception {
        UUID key = UUID.randomUUID();
        for (String sent : new String[] {EMAIL, "", "sem-arroba"}) {
            MockHttpServletResponse refused = issue(key, sent);

            assertThat(refused.getStatus()).as(refused.getContentAsString()).isEqualTo(400);
            JsonNode problem = json.readTree(refused.getContentAsString());
            assertThat(problem.get("code").asText()).isEqualTo("VALIDATION_FAILED");
            assertThat(problem.get("fields").get(0).get("field").asText()).isEqualTo("email");
            assertThat(refused.getContentAsString()).doesNotContain(EMAIL, "sem-arroba");
        }
        assertThat(invites()).isZero();

        MockHttpServletResponse issued = issue(key, null);

        assertThat(issued.getStatus()).as(issued.getContentAsString()).isEqualTo(201);
        JsonNode invite = json.readTree(issued.getContentAsString());
        assertThat(invite.get("email").isNull()).isTrue();
        assertThat(invite.get("code").asText()).hasSize(43);
        assertThat(repository
                        .findById(UUID.fromString(invite.get("inviteId").asText()))
                        .orElseThrow()
                        .email())
                .isEmpty();
    }

    @Test
    void theListTellsThatTheRegistrationIsOff() throws Exception {
        MockHttpServletResponse list = mvc.perform(get("/api/v1/admin/invites").header("Authorization", admin.bearer()))
                .andReturn()
                .getResponse();

        assertThat(json.readTree(list.getContentAsString())
                        .get("registrationRequired")
                        .asBoolean(true))
                .isFalse();
    }

    // ----- helpers -----

    /** What an api with the registration on writes for the same call, on the same database. */
    private InviteView issuedWithTheRegistrationOn(UUID key) throws Exception {
        InviteService on = new InviteService(repository, directory, codes, audit, clock, true);
        InviteView[] issued = new InviteView[1];
        String digest = requestDigest.ofJson(json.writeValueAsBytes(body(EMAIL)));
        IdempotencyRequest call = new IdempotencyRequest(
                IdempotentOperation.ADMIN_INVITE_ISSUE,
                IdempotencyScope.authenticated(principal, IdempotentOperation.ADMIN_INVITE_ISSUE),
                new IdempotencyKey(key),
                digest);
        transactions.executeWithoutResult(status -> idempotency.execute(call, () -> {
            issued[0] = on.issue(
                            tenant,
                            expiresAt,
                            EmailAddress.parse(EMAIL),
                            new InviteService.AdminActor(principal.userId(), "Adm1…test", "invite-email-off-it"))
                    .invite();
            return IdempotentOutcome.of(IdempotentResponse.fresh(201, write(issued[0])));
        }));
        return issued[0];
    }

    private String write(InviteView invite) {
        try {
            return json.writeValueAsString(invite);
        } catch (com.fasterxml.jackson.core.JsonProcessingException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private Map<String, String> body(String email) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("tenantId", tenant.toString());
        body.put("expiresAt", expiresAt.toString());
        body.put("email", email);
        return body;
    }

    private MockHttpServletResponse issue(UUID key, String email) throws Exception {
        return mvc.perform(post("/api/v1/admin/invites")
                        .header("Authorization", admin.bearer())
                        .header("Idempotency-Key", key.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(body(email))))
                .andReturn()
                .getResponse();
    }

    private long invites() {
        return jdbc.sql("select count(*) from invite where tenant_id = :tenant")
                .param("tenant", tenant)
                .query(Long.class)
                .single();
    }
}
