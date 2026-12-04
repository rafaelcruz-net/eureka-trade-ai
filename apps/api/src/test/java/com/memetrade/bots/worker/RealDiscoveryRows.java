package com.memetrade.bots.worker;

import com.memetrade.identity.api.Principal;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261201-bot-delete-discovery U3: the rows of a REAL bot in discovery for the tests of the worker, written directly
 * (the default configuration refuses a REAL creation through the routes), with the parameters of the template and the
 * selection DISCOVERY. Synthetic ids only.
 */
final class RealDiscoveryRows {

    static final String PARAMETERS = "{\"windowMinutes\":\"15\",\"volumeGrowthMinPct\":\"20.0000\","
            + "\"priceRiseMinPct\":\"2.0000\",\"takeProfitPct\":\"10.0000\",\"stopLossPct\":\"5.0000\","
            + "\"maxHoldMinutes\":\"240\",\"buyFractionPct\":\"10.0000\"}";
    static final String DISCOVERY = "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[]}";

    private RealDiscoveryRows() {}

    /** An ACTIVE REAL bot of the person in discovery. */
    static UUID activeRealDiscoveryBot(JdbcClient jdbc, Principal person) {
        return activeBot(jdbc, person, "REAL", DISCOVERY);
    }

    /** An ACTIVE bot of the person in {@code market} with {@code selection}. */
    static UUID activeBot(JdbcClient jdbc, Principal person, String market, String selection) {
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        UUID botId = UUID.randomUUID();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, mode, market, name, template_id,
                            template_version, parameters, token_selection, state, pause_reasons, draft_step,
                            activated_at, active_since, created_at, updated_at)
                        values (:bot, :t, :u, 'PAPER', :market, 'Bot sintético', 'MOMENTUM_VOLUME', 'v1',
                            cast(:params as jsonb), cast(:selection as jsonb), 'ACTIVE', '', 4, now(), now(), now(),
                            now())""")
                .param("bot", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("market", market)
                .param("params", PARAMETERS)
                .param("selection", selection)
                .update();
        return botId;
    }
}
