package com.memetrade.bots.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.realexecution.AbstractRealCloseIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * 261201-bot-delete-discovery U4 (test support of the Steps 9 to 13): the routes of the close request and of the
 * deletion of a REAL bot through the whole filter chain, with the session of the person of the setup. A flag or the
 * budget of the read of the positions is changed for one call by a property source on top of the environment (the
 * service reads them at every request), so no other Spring context is started.
 */
public abstract class AbstractRealCloseRoutesIT extends AbstractRealCloseIT {

    @Autowired
    protected ConfigurableEnvironment environment;

    protected String bearer(Setup setup) throws Exception {
        // 261221-site-comercial: before v5 takes effect (2026-12-22) v3 is the newest version of the REAL, which
        // requires v5 (memetrade.real.required-terms-version), so the account accepts both.
        TestAccounts.acceptTerms(jdbc, setup.tenantId(), setup.userId(), "v3");
        TestAccounts.acceptTerms(jdbc, setup.tenantId(), setup.userId(), "v5");
        AuthFlow auth = new AuthFlow(mvc, json);
        return "Bearer " + auth.accessToken(auth.login(setup.main()));
    }

    protected MockHttpServletResponse call(String bearer, String key, MockHttpServletRequestBuilder request)
            throws Exception {
        return mvc.perform(request.header("Authorization", bearer)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse();
    }

    protected MockHttpServletResponse requestClose(String bearer, UUID botId) throws Exception {
        return requestClose(bearer, botId, UUID.randomUUID().toString());
    }

    protected MockHttpServletResponse requestClose(String bearer, UUID botId, String key) throws Exception {
        return call(bearer, key, post("/api/v1/bots/" + botId + "/position-close-requests"));
    }

    protected MockHttpServletResponse closeStatus(String bearer, UUID botId, UUID requestId) throws Exception {
        return call(
                bearer,
                UUID.randomUUID().toString(),
                get("/api/v1/bots/" + botId + "/position-close-requests/" + requestId));
    }

    protected MockHttpServletResponse deleteBot(String bearer, UUID botId) throws Exception {
        return call(bearer, UUID.randomUUID().toString(), delete("/api/v1/bots/" + botId));
    }

    protected JsonNode body(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString());
    }

    protected long requests(UUID botId) {
        return jdbc.sql("select count(*) from bot_position_close_request where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }

    protected long marks(UUID botId) {
        return jdbc.sql("select count(*) from bot_deletion where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }

    protected long version(UUID botId) {
        return jdbc.sql("select version from bot where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }

    protected void state(UUID botId, String state) {
        // bot_paused_ck: a PAUSED bot carries a reason (the pause of its person); no other state carries one.
        jdbc.sql("update bot set state = :s, pause_reasons = :reasons where bot_id = :b")
                .param("s", state)
                .param("reasons", "PAUSED".equals(state) ? "PERSON" : "")
                .param("b", botId)
                .update();
    }

    /** A PAPER bot row of the person in {@code state} (validated through the migration constraints only). */
    protected UUID paperBotRow(UUID tenantId, UUID userId, String state) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'robo simulado', 'MOMENTUM_VOLUME', '1', :s, now(), now(), 'PAPER')""")
                .param("b", botId)
                .param("t", tenantId)
                .param("u", userId)
                .param("s", state)
                .update();
        return botId;
    }

    /** A call that throws; the property sources of the environment are restored after it. */
    protected interface Call<T> {
        T run() throws Exception;
    }

    /** Runs {@code call} with {@code key = value} on top of every property source. */
    protected <T> T withProperty(String key, String value, Call<T> call) throws Exception {
        String name = "u4-test-" + UUID.randomUUID();
        environment.getPropertySources().addFirst(new MapPropertySource(name, Map.of(key, value)));
        try {
            return call.run();
        } finally {
            environment.getPropertySources().remove(name);
        }
    }
}
