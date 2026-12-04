package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Step 14 of 261201-bot-delete-discovery U3 (performance-design.md PD-2; NFR4.4, NFR4.9): a measure WITHOUT a gate of
 * time. With 10,000 acceptances generated in the test (1,000 REAL bots of one person, 10 each), the check of the
 * activation ({@code exists} by bot and tenant) reads the index on the bot, never the whole table. The plan is
 * registered in the output of the test.
 */
class RealDiscoveryAcceptancePlanIT extends AbstractSelectionRoutesIT {

    @Test
    void theCheckOfTheActivationReadsTheIndexOnTheBot() throws Exception {
        Guest guest = signIn();
        String someBot = realValidated(guest, customRules("60000"));
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        select gen_random_uuid(), :t, :u, 'robo real ' || n, 'MOMENTUM_VOLUME', 'v1', 'VALIDATED',
                          now(), now(), 'REAL'
                        from generate_series(1, 999) n""")
                .param("t", guest.principal().tenantId())
                .param("u", guest.principal().userId())
                .update();
        jdbc.sql("""
                        insert into bot_real_discovery_acceptance (acceptance_id, bot_id, tenant_id, user_id, accepted_at,
                          origin)
                        select gen_random_uuid(), b.bot_id, b.tenant_id, b.owner_user_id,
                          now() - (n || ' seconds')::interval, 'EDIT_SELECTION'
                        from bot b cross join generate_series(1, 10) n
                        where b.tenant_id = :t""").param("t", guest.principal().tenantId()).update();
        connect(OWNER).sql("analyze bot_real_discovery_acceptance").update();

        String plan = String.join(
                "\n",
                jdbc.sql("""
                                explain (analyze, buffers) select exists (select 1 from bot_real_discovery_acceptance
                                  where bot_id = :b and tenant_id = :t)""")
                        .param("b", UUID.fromString(someBot))
                        .param("t", guest.principal().tenantId())
                        .query(String.class)
                        .list());
        System.out.println("RealDiscoveryAcceptancePlanIT (10,000 acceptances):\n" + plan);

        assertThat(jdbc.sql("select count(*) from bot_real_discovery_acceptance where tenant_id = :t")
                        .param("t", guest.principal().tenantId())
                        .query(Long.class)
                        .single())
                .isEqualTo(10_000L);
        assertThat(plan).contains("bot_real_discovery_acceptance_bot_idx");
    }
}
