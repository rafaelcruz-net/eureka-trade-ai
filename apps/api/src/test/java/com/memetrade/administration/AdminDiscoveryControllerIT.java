package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.testsupport.AbstractU5AdminIT;
import com.memetrade.testsupport.AdminSessions.AdminSession;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 8 of 261201-bot-delete-discovery U5 (BR1.1, BR1.7, BR1.8; NFR3.1, NFR3.6, NFR3.14; security-design.md SD-1,
 * SD-3): the three routes of the default filter. Only ADMIN; the history with the version in force and the risk limit;
 * the common idempotency mechanism (the stored 201, another body 409, and a refusal that never consumes the key); the
 * whole cycle of a loosening whose count changed.
 */
class AdminDiscoveryControllerIT extends AbstractU5AdminIT {

    private static final java.time.Instant AT = java.time.Instant.parse("2026-12-03T10:00:00Z");

    private AdminSession session;

    @BeforeEach
    void administrator() {
        session = sessionOf(newAdministrator());
    }

    private long forbiddenEvents(UUID correlation) {
        return events(correlation, AuditActions.REQUEST_FORBIDDEN);
    }

    /** BR1.1, NFR3.1: a guest is refused on the three routes with one REQUEST_FORBIDDEN each; no session is 401. */
    @Test
    void aGuestIsRefusedWith403AndOneRequestForbiddenAndNoSessionWith401() throws Exception {
        Guest guest = newGuest();
        for (String[] route : List.of(
                new String[] {"GET", VERSIONS}, new String[] {"POST", VERSIONS}, new String[] {"GET", AFFECTED})) {
            UUID correlation = UUID.randomUUID();
            var request = "GET".equals(route[0]) ? get(route[1]) : post(route[1]);
            MockHttpServletResponse refused = mvc.perform(request.header("Authorization", guest.bearer())
                            .header("X-Correlation-Id", correlation.toString())
                            .header("Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(tighter(1))))
                    .andReturn()
                    .getResponse();

            assertThat(refused.getStatus()).as(route[1]).isEqualTo(403);
            assertThat(body(refused).get("code").asText()).isEqualTo("FORBIDDEN_ROLE");
            assertThat(forbiddenEvents(correlation)).as(route[1]).isEqualTo(1);

            var anonymous = "GET".equals(route[0]) ? get(route[1]) : post(route[1]);
            assertThat(mvc.perform(anonymous).andReturn().getResponse().getStatus())
                    .as(route[1])
                    .isEqualTo(401);
        }
        assertThat(versionCount()).isEqualTo(1);
    }

    @Test
    void theHistoryHasEveryVersionNewestFirstTheOneInForceAndTheRiskLimit() throws Exception {
        assertThat(postVersion(session.bearer(), tighter(1)).getStatus()).isEqualTo(201);

        MockHttpServletResponse history = getRoute(VERSIONS, session.bearer());

        assertThat(history.getStatus()).isEqualTo(200);
        assertThat(history.getHeader("Cache-Control")).contains("no-store");
        JsonNode body = body(history);
        assertThat(body.get("current").asInt()).isEqualTo(2);
        assertThat(body.get("versions")).hasSize(2);
        assertThat(body.get("versions").get(0).get("version").asInt()).isEqualTo(2);
        JsonNode first = body.get("versions").get(1);
        assertThat(first.get("version").asInt()).isEqualTo(1);
        assertThat(first.get("createdBy").asText()).isEqualTo("migration");
        assertThat(first.get("rules"))
                .extracting(rule -> rule.get("field").asText()
                        + rule.get("operator").asText()
                        + rule.get("value").asText())
                .containsExactly(
                        "LIQUIDITYGTE50000",
                        "VOLUME_24HGTE100000",
                        "HOLDERSGTE200",
                        "AGE_MINUTESGTE60",
                        "RISK_SCORELTE69");
        int mediumMax = jdbc.sql("select medium_max from risk_weight_set where status = 'ACTIVE'")
                .query(Integer.class)
                .single();
        assertThat(body.get("riskBandLimit").get("mediumMax").asInt()).isEqualTo(mediumMax);
    }

    /** BR1.8: the same key and body give back the stored 201, without a second version nor a second event. */
    @Test
    void theSameKeyAndBodyGiveBackTheStored201() throws Exception {
        UUID key = UUID.randomUUID();
        UUID firstCall = UUID.randomUUID();
        UUID secondCall = UUID.randomUUID();

        MockHttpServletResponse first = postVersion(session.bearer(), tighter(1), key, firstCall);
        MockHttpServletResponse again = postVersion(session.bearer(), tighter(1), key, secondCall);

        assertThat(first.getStatus()).isEqualTo(201);
        assertThat(again.getStatus()).isEqualTo(201);
        assertThat(body(again)).isEqualTo(body(first));
        assertThat(versionCount()).isEqualTo(2);
        assertThat(events(secondCall, AuditActions.DEFAULT_FILTER_VERSION_CREATED))
                .isZero();
    }

    /** SD-3 (decision of the reviews): the same key with another body is 409 IDEMPOTENCY_CONFLICT, not 422. */
    @Test
    void theSameKeyWithAnotherBodyIsAnIdempotencyConflict() throws Exception {
        UUID key = UUID.randomUUID();
        assertThat(postVersion(session.bearer(), tighter(1), key, UUID.randomUUID())
                        .getStatus())
                .isEqualTo(201);

        MockHttpServletResponse conflict = postVersion(
                session.bearer(), versionBody(1, "70000", "120000", "250", "90", "60"), key, UUID.randomUUID());

        assertThat(conflict.getStatus()).isEqualTo(409);
        assertThat(body(conflict).get("code").asText()).isEqualTo("IDEMPOTENCY_CONFLICT");
        assertThat(versionCount()).isEqualTo(2);
    }

    /**
     * SD-3: every refusal is thrown inside the action and rolled back with the key, so the same key and body run the
     * action again once the state is corrected.
     */
    @Test
    void aRefusalNeverConsumesTheKeyOnceTheStateIsCorrected() throws Exception {
        // FILTER_INVALID and FILTER_BELOW_MINIMUM depend only on the body. The same key and body run the action AGAIN:
        // the second call writes its own refusal event, which a replay of a stored answer would never do.
        for (ObjectNode refusedBody : List.of(
                versionBody(1, "60000", "120000", "250.5", "90", "60"),
                versionBody(1, "60000", "120000", "10", "90", "60"))) {
            UUID key = UUID.randomUUID();
            postVersion(session.bearer(), refusedBody, key, UUID.randomUUID());
            UUID again = UUID.randomUUID();
            assertThat(postVersion(session.bearer(), refusedBody, key, again).getStatus())
                    .isEqualTo(422);
            assertThat(events(again, AuditActions.DEFAULT_FILTER_VERSION_REFUSED))
                    .isEqualTo(1);
        }

        // FILTER_VERSION_CONFLICT: from the base 2 before it exists; once the version 2 exists, the same key and body
        // (a tighter version than the version 2) are created.
        ObjectNode fromTwo = versionBody(2, "70000", "130000", "260", "95", "55");
        UUID conflictKey = UUID.randomUUID();
        assertThat(codeOf(postVersion(session.bearer(), fromTwo, conflictKey, UUID.randomUUID())))
                .isEqualTo("FILTER_VERSION_CONFLICT");
        assertThat(postVersion(session.bearer(), tighter(1)).getStatus()).isEqualTo(201);
        assertThat(postVersion(session.bearer(), fromTwo, conflictKey, UUID.randomUUID())
                        .getStatus())
                .isEqualTo(201);

        // FILTER_UNCHANGED: the values of the version 2 again; the test then replaces the version 2 by one with other
        // values (a correction of the state that only a test can make) and the same key and body are created.
        removeCreatedVersions();
        assertThat(postVersion(session.bearer(), tighter(1)).getStatus()).isEqualTo(201);
        ObjectNode sameAsTwo = versionBody(2, "60000", "120000", "250", "90", "60");
        UUID unchangedKey = UUID.randomUUID();
        assertThat(codeOf(postVersion(session.bearer(), sameAsTwo, unchangedKey, UUID.randomUUID())))
                .isEqualTo("FILTER_UNCHANGED");
        jdbc.sql("update default_filter_version set liquidity_min = 55000 where version = 2")
                .update();
        assertThat(postVersion(session.bearer(), sameAsTwo, unchangedKey, UUID.randomUUID())
                        .getStatus())
                .isEqualTo(201);

        // AFFECTED_COUNT_CHANGED: a count with one REAL bot too many; once that bot exists the same key and body pass.
        removeCreatedVersions();
        AffectedBots now = usage.countUsingDefaultFilter();
        ObjectNode looser = confirmed(looser(1), new AffectedBots(now.paper(), now.real() + 1));
        UUID countKey = UUID.randomUUID();
        assertThat(codeOf(postVersion(session.bearer(), looser, countKey, UUID.randomUUID())))
                .isEqualTo("AFFECTED_COUNT_CHANGED");
        rows.bot(rows.guest(AT), "REAL", "DISCOVERY", "DRAFT", AT);
        assertThat(postVersion(session.bearer(), looser, countKey, UUID.randomUUID())
                        .getStatus())
                .isEqualTo(201);
    }

    /** F3: 409 AFFECTED_COUNT_CHANGED, the confirmation with the new numbers and a new key, then 201. */
    @Test
    void theWholeCycleOfALooseningWhoseCountChanged() throws Exception {
        MockHttpServletResponse affected = getRoute(AFFECTED, session.bearer());
        assertThat(affected.getStatus()).isEqualTo(200);
        JsonNode shown = body(affected);
        assertThat(shown.size()).as("paper and real only, no total").isEqualTo(2);
        AffectedBots seen =
                new AffectedBots(shown.get("paper").asInt(), shown.get("real").asInt());
        rows.bot(rows.guest(AT), "PAPER", "DISCOVERY", "ACTIVE", AT);

        MockHttpServletResponse changed = postVersion(session.bearer(), confirmed(looser(1), seen));

        assertThat(changed.getStatus()).isEqualTo(409);
        JsonNode recount = body(changed).get("affected");
        assertThat(recount.get("paper").asInt()).isEqualTo(seen.paper() + 1);
        MockHttpServletResponse created = postVersion(
                session.bearer(),
                confirmed(
                        looser(1),
                        new AffectedBots(
                                recount.get("paper").asInt(),
                                recount.get("real").asInt())));
        assertThat(created.getStatus()).isEqualTo(201);
        assertThat(body(created).get("version").asInt()).isEqualTo(2);
    }

    private String codeOf(MockHttpServletResponse response) throws Exception {
        return body(response).get("code").asText();
    }
}
