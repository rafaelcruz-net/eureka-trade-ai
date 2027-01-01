package com.memetrade.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.tenancy.RouteRegistry;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * C8 change recorded by U2 (functional-spec.md, NFR6.7): the administrative OpenAPI group generated from the code must
 * equal the versioned apps/api/openapi/openapi-admin.yaml, hold only {@code /api/v1/admin/**} operations, and match
 * the operation block of the functional spec. The guest group never shows them (GuestOpenApiContractTest).
 * Regenerate with -Dopenapi.write=true.
 */
class AdminOpenApiContractTest extends AdminOpenApiSlice {

    static final Path VERSIONED = Path.of("openapi", "openapi-admin.yaml");

    private String generated;
    private Map<String, Object> spec;

    @BeforeEach
    void generate() throws Exception {
        generated = GuestOpenApiContractTest.normalize(generatedYaml());
        if (Boolean.getBoolean("openapi.write")) {
            Files.createDirectories(VERSIONED.getParent());
            Files.writeString(VERSIONED, generated, StandardCharsets.UTF_8);
        }
        spec = new Yaml().load(generated);
    }

    @Test
    void theGeneratedSpecificationEqualsTheVersionedFile() throws Exception {
        assertThat(Files.exists(VERSIONED))
                .as("apps/api/openapi/openapi-admin.yaml is versioned")
                .isTrue();
        assertThat(generated)
                .isEqualTo(GuestOpenApiContractTest.normalize(Files.readString(VERSIONED, StandardCharsets.UTF_8)));
    }

    @Test
    void theAdministrativeGroupHoldsOnlyAdministrativeRoutesAndItsOwnTitle() {
        assertThat(paths()).isNotEmpty();
        // u1-legal-documents: besides the administrative routes, only the public legal documents (L1), which the
        // administrator app reads too.
        assertThat(paths().keySet())
                .allMatch(path -> path.startsWith("/api/v1/admin/") || path.startsWith("/api/v1/legal/"));
        assertThat(paths().keySet())
                .contains("/api/v1/legal/current", "/api/v1/legal/versions", "/api/v1/legal/versions/{version}");
        @SuppressWarnings("unchecked")
        Map<String, Object> info = (Map<String, Object>) spec.get("info");
        assertThat(info.get("title")).isEqualTo("MemeTrade admin API");
    }

    @Test
    void theTrailQueryHasTheParametersAndResponsesOfTheFunctionalSpec() {
        Map<String, Object> operation = operation("/api/v1/admin/audit-events", "get");

        assertThat(operation.get("operationId")).isEqualTo("listAuditEvents");
        assertThat(String.valueOf(operation.get("security"))).contains("accessToken");
        Set<String> parameters = new HashSet<>();
        Set<String> required = new HashSet<>();
        for (Object item : (List<?>) operation.get("parameters")) {
            Map<?, ?> parameter = (Map<?, ?>) item;
            parameters.add(String.valueOf(parameter.get("name")));
            if (Boolean.TRUE.equals(parameter.get("required"))) {
                required.add(String.valueOf(parameter.get("name")));
            }
        }
        assertThat(parameters).containsExactlyInAnyOrder("from", "to", "action", "cursor", "limit");
        assertThat(required).containsExactlyInAnyOrder("from", "to");
        assertThat(keys(operation.get("responses"))).containsExactlyInAnyOrder("200", "400", "401", "403", "500");
        assertThat(String.valueOf(operation.get("parameters"))).doesNotContain("Idempotency-Key");
    }

    @Test
    void theEventViewHasTheFieldsOfTheFunctionalSpecAndRejectsUndeclaredFields() {
        Map<String, Object> view = schema("AuditEventView");

        assertThat(keys(view.get("properties")))
                .containsExactlyInAnyOrder(
                        "eventId",
                        "tenantId",
                        "actor",
                        "actorType",
                        "action",
                        "targetRef",
                        "correlationId",
                        "occurredAt",
                        "recordedAt",
                        "details");
        assertThat(view.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(schema("AuditEventPage").get("properties"))).containsExactlyInAnyOrder("items", "nextCursor");
    }

    /** U3 corrections and additions to C8 (functional-spec.md): code only in the 201, suffix, dates, new answers. */
    @Test
    @org.junit.jupiter.api.Tag("u3")
    void theU3InvitationRoutesFollowTheCorrectedC8() {
        Map<String, Object> invite = schema("Invite");
        assertThat(keys(invite.get("properties")))
                .contains(
                        "inviteId",
                        "tenantId",
                        "status",
                        "expiresAt",
                        "createdAt",
                        "usedAt",
                        "revokedAt",
                        "codeSuffix",
                        "code")
                .doesNotContain("issuedBy");
        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) invite.get("required");
        assertThat(required).doesNotContain("code").contains("codeSuffix", "createdAt", "revokedAt", "email");
        // 261229-cadastro-usuario U2 (C5): the e-mail, always there and null when there is none, and what the form
        // asks.
        assertThat(String.valueOf(((Map<?, ?>) invite.get("properties")).get("email")))
                .contains("type=[string, null]");
        assertThat(keys(schema("InvitePage").get("properties")))
                .containsExactlyInAnyOrder("items", "nextCursor", "registrationRequired");

        Map<String, Object> issue = operation("/api/v1/admin/invites", "post");
        assertThat(String.valueOf(issue.get("parameters")))
                .contains("name=Idempotency-Key")
                .contains("required=true");
        assertThat(keys(issue.get("responses"))).contains("201", "400", "401", "403", "409", "422");
        assertThat(String.valueOf(((Map<?, ?>) issue.get("responses")).get("422")))
                .contains("email")
                .contains("tenantId")
                .contains("expiresAt");
        Map<String, Object> revoke = operation("/api/v1/admin/invites/{inviteId}/revoke", "post");
        assertThat(keys(revoke.get("responses"))).contains("200", "404", "409");
        assertThat(String.valueOf(((Map<?, ?>) revoke.get("responses")).get("409")))
                .contains("INVITE_NOT_REVOCABLE");
        Map<String, Object> list = operation("/api/v1/admin/invites", "get");
        assertThat(String.valueOf(list.get("parameters")))
                .contains("name=cursor")
                .contains("name=limit")
                .contains("maximum=100");
        assertThat(keys(schema("IssueInviteRequest").get("properties")))
                .containsExactlyInAnyOrder("tenantId", "expiresAt", "email");
        // Required only with the registration on, so the contract does not mark it.
        assertThat(String.valueOf(schema("IssueInviteRequest").get("required"))).doesNotContain("email");
    }

    /** 261229-cadastro-usuario U6 (C6, C8): the people, one registration, and nowhere the whole CPF in an answer. */
    @Test
    void theRoutesOfThePeopleTakeAClosedBodyAndAnswerTheCpfMasked() {
        Map<String, Object> search = operation("/api/v1/admin/users/search", "post");
        assertThat(search.get("operationId")).isEqualTo("searchUsers");
        assertThat(String.valueOf(search.get("parameters"))).contains("name=Idempotency-Key", "required=true");
        assertThat(keys(search.get("responses"))).containsExactlyInAnyOrder("200", "400", "401", "403", "503");
        Map<String, Object> asked = schema("UserSearch");
        assertThat(asked.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(asked.get("properties"))).containsExactlyInAnyOrder("state", "term", "cursor", "limit");
        assertThat(asked.get("required")).isNull();
        assertThat(asked.toString()).contains("BLOCKED");
        assertThat(keys(schema("UserPage").get("properties"))).containsExactlyInAnyOrder("items", "nextCursor");
        Map<String, Object> row = schema("UserRow");
        assertThat(keys(row.get("properties")))
                .containsExactlyInAnyOrder("userId", "walletAddress", "createdAt", "state", "registration");
        assertThat(row.toString()).contains("BLOCKED", "RegisteredPerson", "null");
        assertThat(keys(schema("RegisteredPerson").get("properties")))
                .containsExactlyInAnyOrder("fullName", "email", "country", "age", "cpfMasked");

        String one = "/api/v1/admin/users/{userId}/registration";
        assertThat(operation(one, "get").get("operationId")).isEqualTo("getUserRegistration");
        assertThat(keys(operation(one, "get").get("responses")))
                .containsExactlyInAnyOrder("200", "401", "403", "404", "503");
        assertThat(keys(schema("Registration").get("properties")))
                .containsExactlyInAnyOrder("fullName", "email", "country", "birthDate", "cpfMasked", "version");
        Map<String, Object> correct = operation(one, "put");
        assertThat(correct.get("operationId")).isEqualTo("correctUserRegistration");
        assertThat(String.valueOf(correct.get("parameters"))).contains("name=Idempotency-Key");
        assertThat(keys(correct.get("responses")))
                .containsExactlyInAnyOrder("204", "400", "401", "403", "404", "409", "422", "503");
        assertThat(String.valueOf(correct.get("responses")))
                .contains("REGISTRATION_CHANGED", "CPF_ALREADY_REGISTERED", "UNDERAGE");
        Map<String, Object> body = schema("RegistrationCorrection");
        assertThat(body.get("additionalProperties")).isEqualTo(false);
        assertThat(String.valueOf(body.get("required")))
                .contains("reason", "version")
                .doesNotContain("cpf");
        assertThat(String.valueOf(schema("AccessSummary").get("required"))).doesNotContain("registration");
        assertThat(String.valueOf(schema("AccessSummary").get("properties"))).contains("RegistrationCopy");
    }

    /** 261229-cadastro-usuario U7 (C6): both take only a reason and answer nothing. */
    @Test
    void theBlockAndTheUnblockTakeOnlyAReasonAndAnswerNothing() {
        for (String action : List.of("block", "unblock")) {
            Map<String, Object> change = operation("/api/v1/admin/users/{userId}/" + action, "post");
            assertThat(change.get("operationId")).isEqualTo(action + "User");
            assertThat(String.valueOf(change.get("parameters"))).contains("name=Idempotency-Key", "required=true");
            assertThat(String.valueOf(change.get("requestBody"))).contains("#/components/schemas/AccountBlockReason");
            assertThat(keys(change.get("responses")))
                    .containsExactlyInAnyOrder("204", "400", "401", "403", "404", "409", "422", "503");
            assertThat(String.valueOf(((Map<?, ?>) change.get("responses")).get("204")))
                    .doesNotContain("content");
            assertThat(String.valueOf(change.get("responses"))).contains("LOCK_TIMEOUT");
        }
        assertThat(String.valueOf(operation("/api/v1/admin/users/{userId}/block", "post")))
                .contains("ADMIN_ACCOUNT_NOT_BLOCKABLE");
        Map<String, Object> body = schema("AccountBlockReason");
        assertThat(body.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(body.get("properties"))).containsExactly("reason");
        assertThat(String.valueOf(body.get("required"))).isEqualTo("[reason]");
    }

    /**
     * 261201-bot-delete-discovery U5 (C5, NFR9.1): the four routes of the default filter and of the goals, their
     * schemas and every code the screen handles; values and shares as text, instants as date-time.
     */
    @Test
    @org.junit.jupiter.api.Tag("u5-admin-filter")
    void theU5RoutesOfTheDefaultFilterAndTheGoalsAreInTheContract() {
        Map<String, Object> history = operation("/api/v1/admin/discovery/default-filter/versions", "get");
        assertThat(history.get("operationId")).isEqualTo("listDefaultFilterVersions");
        assertThat(keys(history.get("responses"))).contains("200", "401", "403", "503");

        Map<String, Object> create = operation("/api/v1/admin/discovery/default-filter/versions", "post");
        assertThat(create.get("operationId")).isEqualTo("createDefaultFilterVersion");
        assertThat(String.valueOf(create.get("parameters")))
                .contains("name=Idempotency-Key")
                .contains("required=true");
        assertThat(keys(create.get("responses"))).contains("201", "400", "401", "403", "409", "422", "503");
        String responses = String.valueOf(create.get("responses"));
        assertThat(responses)
                .contains(
                        "FILTER_INVALID",
                        "FILTER_BELOW_MINIMUM",
                        "FILTER_UNCHANGED",
                        "FILTER_VERSION_CONFLICT",
                        "AFFECTED_COUNT_CHANGED",
                        "RISK_WEIGHTS_UNAVAILABLE",
                        "AFFECTED_COUNT_UNAVAILABLE",
                        "IDEMPOTENCY_CONFLICT");

        Map<String, Object> affected = operation("/api/v1/admin/discovery/affected-bots", "get");
        assertThat(affected.get("operationId")).isEqualTo("countAffectedBots");
        assertThat(keys(schema("AffectedBots").get("properties"))).containsExactlyInAnyOrder("paper", "real");

        Map<String, Object> goals = operation("/api/v1/admin/beta-goals", "get");
        assertThat(goals.get("operationId")).isEqualTo("getBetaGoals");
        assertThat(keys(schema("BetaGoalsReport").get("properties")))
                .containsExactlyInAnyOrder(
                        "windowStart",
                        "windowEnd",
                        "discoveryShare",
                        "firstBotWithinFiveMinutes",
                        "firstOrderWithin24h",
                        "guests",
                        "note",
                        "computedAt");
        assertThat(keys(schema("GuestGoalRow").get("properties"))).doesNotContain("tenantId", "wallet");
        assertThat(keys(schema("DefaultFilterHistory").get("properties")))
                .containsExactlyInAnyOrder("current", "riskBandLimit", "versions");
        assertThat(keys(schema("DefaultFilterVersionRequest").get("properties")))
                .containsExactlyInAnyOrder("baseVersion", "rules", "confirmedAffected")
                .doesNotContain("createdBy");
        assertThat(keys(schema("DefaultFilterProblem").get("properties")))
                .contains("code", "correlationId", "violations", "currentVersion", "affected");
        @SuppressWarnings("unchecked")
        Map<String, Object> share = (Map<String, Object>)
                ((Map<String, Object>) schema("GoalIndicator").get("properties")).get("share");
        assertThat(share.get("type")).isEqualTo("string");
    }

    /** 261221-site-comercial U6 (C4): the summary of the site; the conversion is required and may be null. */
    @Test
    void theWaitlistSummaryFollowsC4() {
        Map<String, Object> summary = operation("/api/v1/admin/waitlist/summary", "get");
        assertThat(summary.get("operationId")).isEqualTo("getWaitlistSummary");
        assertThat(summary.get("summary"))
                .isEqualTo("Visitas, pedidos novos e conversão de hoje, 7 e 28 dias, em dias UTC");
        assertThat(keys(summary.get("responses"))).contains("200", "401", "403", "503");

        assertThat(schema("WaitlistSummary").get("additionalProperties")).isEqualTo(false);
        assertThat(String.valueOf(schema("WaitlistSummary").get("required"))).contains("asOf", "periods");
        assertThat(String.valueOf(((Map<?, ?>) schema("WaitlistSummary").get("properties")).get("periods")))
                .contains("minItems=3", "maxItems=3", "#/components/schemas/SummaryPeriod");
        Map<String, Object> period = schema("SummaryPeriod");
        assertThat(period.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(period.get("properties")))
                .containsExactlyInAnyOrder("period", "visits", "requests", "conversion");
        assertThat(String.valueOf(period.get("required"))).contains("period", "visits", "requests", "conversion");
        assertThat(String.valueOf(((Map<?, ?>) period.get("properties")).get("period")))
                .contains("[TODAY, LAST_7_DAYS, LAST_28_DAYS]");
        assertThat(String.valueOf(((Map<?, ?>) period.get("properties")).get("conversion")))
                .contains("type=[string, null]");
    }

    /** 261221-site-comercial U3 (C3): the three routes of the waitlist, with the invitation schemas of today. */
    @Test
    void theWaitlistRoutesFollowC3AndReuseTheInvitationSchemas() {
        Map<String, Object> list = operation("/api/v1/admin/waitlist/requests", "get");
        assertThat(keys(list.get("responses"))).contains("200", "400", "401", "403");
        assertThat(String.valueOf(list.get("parameters")))
                .contains("name=cursor", "name=limit", "default=50", "maximum=100");
        assertThat(keys(schema("WaitlistPage").get("properties"))).containsExactlyInAnyOrder("items", "nextCursor");
        assertThat(keys(schema("WaitlistRequest").get("properties")))
                .containsExactlyInAnyOrder("requestId", "email", "requestedAt", "deleteBy");

        Map<String, Object> invite = operation("/api/v1/admin/waitlist/requests/{requestId}/invite", "post");
        assertThat(keys(invite.get("responses"))).contains("201", "400", "401", "403", "404", "409", "422");
        // 261229-cadastro-usuario U2 (BR2.4): a body of its own, because this route never receives an e-mail.
        assertThat(String.valueOf(invite.get("requestBody")))
                .contains("#/components/schemas/IssueInviteFromWaitlistRequest");
        assertThat(keys(schema("IssueInviteFromWaitlistRequest").get("properties")))
                .containsExactlyInAnyOrder("tenantId", "expiresAt");
        assertThat(String.valueOf(((Map<?, ?>) invite.get("responses")).get("201")))
                .contains("#/components/schemas/Invite}");
        Map<String, Object> delete = operation("/api/v1/admin/waitlist/requests/{requestId}/delete", "post");
        assertThat(keys(delete.get("responses"))).contains("204", "400", "401", "403", "404", "409");
        for (Map<String, Object> write : List.of(invite, delete)) {
            assertThat(String.valueOf(write.get("parameters"))).contains("name=Idempotency-Key", "required=true");
            assertThat(String.valueOf(write.get("responses"))).contains("WAITLIST_REQUEST_NOT_FOUND");
        }
        assertThat(generated).doesNotContain("Invite_", "Invite1", "IssueInviteRequest1");
    }

    @Test
    void everyAdministrativeOperationIsInTheRouteRegistryAsAdmin() throws Exception {
        Set<String> operations = new HashSet<>();
        // u1-legal-documents: the public legal documents of the group are GLOBAL routes, not administrative ones.
        paths().forEach((path, item) -> {
            if (path.startsWith("/api/v1/admin/")) {
                keys(item).forEach(method -> operations.add(method.toUpperCase() + " " + path));
            }
        });
        Set<String> registered = new HashSet<>();
        RouteRegistry.load().routes().stream()
                .filter(entry -> "ADMIN".equals(entry.scope()))
                .forEach(entry -> registered.add(entry.key()));

        assertThat(registered).containsExactlyInAnyOrderElementsOf(operations);
    }

    @Test
    void theAdministrativeSpecificationHasNoRealMode() {
        assertThat(generated).doesNotContain("REAL").doesNotContain("name: mode");
    }

    @SuppressWarnings("unchecked")
    private static Set<String> keys(Object map) {
        return ((Map<String, Object>) map).keySet();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> paths() {
        return (Map<String, Object>) spec.get("paths");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> operation(String path, String method) {
        return (Map<String, Object>) ((Map<String, Object>) paths().get(path)).get(method);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> schema(String name) {
        Map<String, Object> components = (Map<String, Object>) spec.get("components");
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
        assertThat(schemas).as("schema " + name).containsKey(name);
        return (Map<String, Object>) schemas.get(name);
    }
}
