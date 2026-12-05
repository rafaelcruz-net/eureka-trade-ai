package com.memetrade.botwallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.memetrade.pnl.RealPnlSeed;
import com.memetrade.realexecution.infra.CloseRequestJob;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestWallet;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261201-bot-delete-discovery U4, Step 12 (team.md mandatory test "REAL desligado por padrão"; security-design.md SD-3;
 * NFR3.7, NFR10.2): with the shipped configuration (the REAL and the close requests off), a stopped REAL bot of the
 * person holding a position cannot have its positions closed: the request answers {@code 409 REAL_DISABLED}, nothing
 * is written, the job of the closing never creates a sale, and nothing reaches the TxSigner (so no signature is asked
 * to the KMS).
 */
class CloseRequestRealOffByDefaultIT extends AbstractRealIT {

    @Autowired
    private CloseRequestJob job;

    @Autowired
    private Environment environment;

    @Test
    void aStoppedRealBotWithAPositionIsNeverClosedWithTheShippedConfiguration() throws Exception {
        assertThat(environment.getProperty("memetrade.real.enabled")).isEqualTo("false");
        assertThat(environment.getProperty("memetrade.real.close-requests.enabled"))
                .isEqualTo("false");
        Person person = signIn(true, true);
        UUID wallet = wallet(person);
        UUID bot = stoppedRealBot(person);
        String mint = SyntheticIds.mint();
        new RealPnlSeed(
                        jdbc,
                        person.tenantId(),
                        person.userId(),
                        wallet,
                        clock.instant().minusSeconds(7_200),
                        100)
                .buy(bot, mint, 100_000_000L, 100_000_000L, 5_000);
        int signaturesBefore = signer.swapCalls.get();

        MockHttpServletResponse response = call(person, post("/api/v1/bots/" + bot + "/position-close-requests"));

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(body(response).get("code").asText()).isEqualTo("REAL_DISABLED");
        assertThat(count("select count(*) from bot_position_close_request where bot_id = :b", bot))
                .isZero();

        // An item left by an image with the flag on (rollback of the flag, RD-6): the job only waits.
        UUID request = UUID.randomUUID();
        jdbc.sql("""
                        insert into bot_position_close_request (request_id, bot_id, tenant_id, user_id, requested_at)
                        values (:r, :b, :t, :u, :at)""")
                .param("r", request)
                .param("b", bot)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("at", Timestamp.from(clock.instant()))
                .update();
        jdbc.sql("""
                        insert into real_close_item (request_id, mint, tenant_id, user_id, bot_id, planned_base_units,
                          created_at)
                        values (:r, :m, :t, :u, :b, 100000000, :at)""")
                .param("r", request)
                .param("m", mint)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("b", bot)
                .param("at", Timestamp.from(clock.instant()))
                .update();
        job.runOnce();
        clock.advance(Duration.ofMinutes(10));
        job.runOnce();

        assertThat(count("select count(*) from real_order where bot_id = :b and origin = 'CLOSE_REQUEST'", bot))
                .isZero();
        assertThat(jdbc.sql("select end_reason from real_close_item where request_id = :r")
                        .param("r", request)
                        .query(String.class)
                        .single())
                .isEqualTo("REAL_DISABLED");
        assertThat(signer.swapCalls.get()).as("nothing reaches the TxSigner").isEqualTo(signaturesBefore);
    }

    private UUID wallet(Person person) {
        UUID wallet = UUID.randomUUID();
        TestWallet bot = TestWallet.generate();
        jdbc.sql("""
                        insert into bot_wallet_account (bot_wallet_id, tenant_id, user_id, public_address,
                          main_wallet_address, network, created_at)
                        values (:id, :tenant, :user, :address, :main, 'LOCALNET', now())""")
                .param("id", wallet)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("address", bot.address())
                .param("main", person.wallet().address())
                .update();
        jdbc.sql("""
                        insert into real_preferences (bot_wallet_id, operation_mode, cap_lamports, fee_reserve_lamports,
                          max_withdrawal_fee_lamports, updated_at)
                        values (:id, 'AUTO_FULL', 5000000000, 30000000, 100000, now())""").param("id", wallet).update();
        return wallet;
    }

    private UUID stoppedRealBot(Person person) {
        UUID bot = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'robo real', 'MOMENTUM_VOLUME', '1', 'STOPPED', now(), now(), 'REAL')""")
                .param("b", bot)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        return bot;
    }

    private long count(String sql, UUID bot) {
        return jdbc.sql(sql).param("b", bot).query(Long.class).single();
    }
}
