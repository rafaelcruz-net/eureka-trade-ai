package com.memetrade.testsupport;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.bots.api.DiscoveryUsage;
import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Base of the integration tests of 261201-bot-delete-discovery U5 (unit-test-instructions.md): the U8 base (a real ADMIN
 * account, a guest signed in through the real entry, the api process on PostgreSQL with every migration) plus the calls
 * of the routes of the default filter and the goals, and the rows of {@link U5AdminRows}.
 *
 * <p>{@code default_filter_version} is one table of the whole database and the cycle of every bot in discovery reads its
 * highest row, so every test starts and ends with only the version 1 of the migration (the versions it created are
 * removed by the TEST, never by production code, which only inserts).
 */
@Tag("u5-admin-filter")
public abstract class AbstractU5AdminIT extends AbstractU8IT {

    public static final String VERSIONS = "/api/v1/admin/discovery/default-filter/versions";
    public static final String AFFECTED = "/api/v1/admin/discovery/affected-bots";
    public static final String GOALS = "/api/v1/admin/beta-goals";

    @Autowired
    protected DiscoveryUsage usage;

    protected U5AdminRows rows;

    @BeforeEach
    void onlyTheFirstVersion() {
        rows = new U5AdminRows(jdbc);
        removeCreatedVersions();
    }

    @AfterEach
    void backToTheFirstVersion() {
        removeCreatedVersions();
    }

    protected void removeCreatedVersions() {
        jdbc.sql("delete from default_filter_version where version > 1").update();
    }

    protected int versionCount() {
        return jdbc.sql("select count(*) from default_filter_version")
                .query(Integer.class)
                .single();
    }

    /** A body of a new version from {@code base}, the five values as text, without a confirmed count. */
    protected ObjectNode versionBody(
            Integer base, String liquidity, String volume, String holders, String age, String risk) {
        ObjectNode body = json.createObjectNode();
        if (base != null) {
            body.put("baseVersion", base);
        }
        ArrayNode rules = body.putArray("rules");
        rule(rules, "LIQUIDITY", "GTE", liquidity);
        rule(rules, "VOLUME_24H", "GTE", volume);
        rule(rules, "HOLDERS", "GTE", holders);
        rule(rules, "AGE_MINUTES", "GTE", age);
        rule(rules, "RISK_SCORE", "LTE", risk);
        return body;
    }

    /** A version that only tightens the version 1 (50000, 100000, 200, 60, 69). */
    protected ObjectNode tighter(int base) {
        return versionBody(base, "60000", "120000", "250", "90", "60");
    }

    /** A version that loosens the version 1 (the liquidity goes down). */
    protected ObjectNode looser(int base) {
        return versionBody(base, "40000", "100000", "200", "60", "69");
    }

    protected ObjectNode confirmed(ObjectNode body, AffectedBots count) {
        ObjectNode copy = body.deepCopy();
        copy.putObject("confirmedAffected").put("paper", count.paper()).put("real", count.real());
        return copy;
    }

    private static void rule(ArrayNode rules, String field, String operator, String value) {
        rules.addObject().put("field", field).put("operator", operator).put("value", value);
    }

    protected MockHttpServletResponse postVersion(String bearer, Object body, UUID key, UUID correlationId)
            throws Exception {
        return mvc.perform(post(VERSIONS)
                        .header("Authorization", bearer)
                        .header("Idempotency-Key", key.toString())
                        .header("X-Correlation-Id", correlationId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body instanceof String text ? text : json.writeValueAsString(body)))
                .andReturn()
                .getResponse();
    }

    protected MockHttpServletResponse postVersion(String bearer, Object body) throws Exception {
        return postVersion(bearer, body, UUID.randomUUID(), UUID.randomUUID());
    }

    protected MockHttpServletResponse getRoute(String path, String bearer) throws Exception {
        return mvc.perform(get(path).header("Authorization", bearer))
                .andReturn()
                .getResponse();
    }

    /** The audit events of one request (its correlation id) with {@code action}. */
    protected long events(UUID correlationId, String action) {
        return jdbc.sql("""
                        select count(*) from audit_outbox
                        where payload->>'correlationId' = :c and payload->>'action' = :a""")
                .param("c", correlationId.toString())
                .param("a", action)
                .query(Long.class)
                .single();
    }

    /** One detail of the single event of one request with {@code action}. */
    protected String eventDetail(UUID correlationId, String action, String detail) {
        return jdbc.sql("""
                        select payload->'details'->>:d from audit_outbox
                        where payload->>'correlationId' = :c and payload->>'action' = :a""")
                .param("d", detail)
                .param("c", correlationId.toString())
                .param("a", action)
                .query(String.class)
                .single();
    }

    protected String eventActor(UUID correlationId, String action) {
        return jdbc.sql("""
                        select payload->>'actor' from audit_outbox
                        where payload->>'correlationId' = :c and payload->>'action' = :a""")
                .param("c", correlationId.toString())
                .param("a", action)
                .query(String.class)
                .single();
    }
}
