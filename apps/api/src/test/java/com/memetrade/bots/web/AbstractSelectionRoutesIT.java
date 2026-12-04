package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestWallet;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Base of the route tests of the selection (261201-bot-delete-discovery U1, Step 16): real sessions through the whole
 * filter chain, PAPER bots driven by the wizard over HTTP, and the JSON bodies of the selection. Synthetic mints only.
 */
abstract class AbstractSelectionRoutesIT extends AbstractU5IT {

    static final String PARAMETERS = """
            {"windowMinutes":"15","volumeGrowthMinPct":"20.0000","priceRiseMinPct":"2.0000",
            "takeProfitPct":"10.0000","stopLossPct":"5.0000","maxHoldMinutes":"240","buyFractionPct":"10.0000"}""";

    static final String DISCOVERY = "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[]}";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    record Guest(String bearer, Principal principal) {}

    Guest signIn() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        return new Guest(
                "Bearer " + auth.accessToken(auth.login(wallet)),
                new Principal(seeded.tenantId(), seeded.userId(), Role.BETA_USER));
    }

    static String tokens(String... mints) {
        StringBuilder items = new StringBuilder();
        for (String mint : mints) {
            if (!items.isEmpty()) {
                items.append(',');
            }
            items.append("{\"chain\":\"solana\",\"mint\":\"").append(mint).append("\"}");
        }
        return "{\"kind\":\"TOKENS\",\"tokens\":[" + items + "],\"rules\":[]}";
    }

    static String customRules(String liquidity) {
        return """
                {"kind":"CUSTOM_RULES","tokens":[],"rules":[{"field":"LIQUIDITY","operator":"GTE","value":"%s"},
                {"field":"RISK_SCORE","operator":"LTE","value":"50"}]}""".formatted(liquidity);
    }

    static String stepOne(String selection) {
        return "{\"step\":1,\"parameters\":" + PARAMETERS + ",\"tokenSelection\":" + selection + "}";
    }

    static String stepTwo() {
        return """
                {"step":2,"virtualBalance":"1000.000000","limits":{"maxOrderSize":"100.000000",
                "maxTokenExposure":"200.000000","maxTotalExposure":"500.000000","maxDailyLoss":"50.000000",
                "maxDrawdown":"10.0000","maxSlippage":"2.0000","minLiquidity":"10000.000000","minIntervalSeconds":240}}""";
    }

    String draft(Guest guest) throws Exception {
        MockHttpServletResponse created =
                call(guest, json(post("/api/v1/bots"), "{\"templateId\":\"MOMENTUM_VOLUME\",\"name\":\"Bot\"}"));
        return body(created).get("botId").asText();
    }

    /** A VALIDATED PAPER bot whose wizard saved {@code selection}. */
    String validated(Guest guest, String selection) throws Exception {
        String botId = draft(guest);
        ok(call(guest, json(put("/api/v1/bots/" + botId + "/draft"), stepOne(selection))));
        ok(call(guest, json(put("/api/v1/bots/" + botId + "/draft"), stepTwo())));
        ok(call(guest, json(put("/api/v1/bots/" + botId + "/draft"), "{\"step\":3}")));
        return botId;
    }

    String active(Guest guest, String selection) throws Exception {
        String botId = validated(guest, selection);
        ok(call(guest, idem(post("/api/v1/bots/" + botId + "/commands/start"))));
        return botId;
    }

    String paused(Guest guest, String selection) throws Exception {
        String botId = active(guest, selection);
        ok(call(guest, idem(post("/api/v1/bots/" + botId + "/commands/pause"))));
        return botId;
    }

    String stopped(Guest guest, String selection) throws Exception {
        String botId = paused(guest, selection);
        ok(call(guest, idem(post("/api/v1/bots/" + botId + "/commands/stop"))));
        return botId;
    }

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return idem(request).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    static MockHttpServletRequestBuilder idem(MockHttpServletRequestBuilder request) {
        return request.header("Idempotency-Key", UUID.randomUUID().toString());
    }

    MockHttpServletResponse selection(Guest guest, String botId, String body) throws Exception {
        return call(guest, json(put("/api/v1/bots/" + botId + "/selection"), body));
    }

    MockHttpServletResponse call(Guest guest, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", guest.bearer()))
                .andReturn()
                .getResponse();
    }

    JsonNode body(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isBetween(200, 299);
        return json.readTree(response.getContentAsString());
    }

    JsonNode problem(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString());
    }

    void ok(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isBetween(200, 299);
    }

    long version(String botId) {
        return jdbc.sql("select version from bot where bot_id = :b")
                .param("b", UUID.fromString(botId))
                .query(Long.class)
                .single();
    }

    // ----- 261201-bot-delete-discovery U3: REAL bots in discovery -----

    static final String ACCEPTED_DISCOVERY =
            "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[],\"realDiscoveryAccepted\":true}";
    static final String VALIDATE = "{\"step\":3}";
    static final String VALIDATE_ACCEPTED = "{\"step\":3,\"realDiscoveryAccepted\":true}";

    static String draftPath(String botId) {
        return "/api/v1/bots/" + botId + "/draft";
    }

    /**
     * A REAL draft of the person, written as the creation writes it (the default configuration refuses a REAL creation
     * by HTTP), then step 1 with the discovery and step 2 of a REAL bot through the routes.
     */
    String realDiscoveryDraft(Guest guest) throws Exception {
        UUID botId = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", guest.principal().tenantId())
                .param("u", guest.principal().userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          parameters, created_at, updated_at, market)
                        values (:b, :t, :u, 'Bot real', 'MOMENTUM_VOLUME', 'v1', 'DRAFT', cast(:p as jsonb), now(), now(),
                          'REAL')""")
                .param("b", botId)
                .param("t", guest.principal().tenantId())
                .param("u", guest.principal().userId())
                .param("p", PARAMETERS)
                .update();
        String id = botId.toString();
        ok(call(guest, json(put(draftPath(id)), stepOne(DISCOVERY))));
        ok(call(guest, json(put(draftPath(id)), "{\"step\":2}")));
        return id;
    }

    /** A VALIDATED REAL bot of the person with {@code selection} (own rules or tokens: no acceptance needed). */
    String realValidated(Guest guest, String selection) throws Exception {
        String botId = realDiscoveryDraft(guest);
        ok(call(guest, json(put(draftPath(botId)), stepOne(selection))));
        ok(call(guest, json(put(draftPath(botId)), VALIDATE)));
        return botId;
    }

    String storedSelection(String botId) {
        return jdbc.sql("select token_selection::text from bot where bot_id = :b")
                .param("b", UUID.fromString(botId))
                .query(String.class)
                .single();
    }
}
