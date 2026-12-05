package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 16 (performance-design.md PD-4; NFR4.8): a measure WITHOUT a gate of time. With
 * 10,000 close requests generated in the test (100 stopped REAL bots of one person, 100 requests each, one item each,
 * every item ended but the last of each bot), the question of the deletion and of the commands ({@code hasOpen}), the
 * items of one request and the requests of one bot read their indexes, never the whole table. The plans are written in
 * the output of the test.
 */
class RealCloseRequestPlanIT extends AbstractRealCloseIT {

    @Test
    void theQuestionsOfTheCloseRequestsReadTheirIndexes() {
        Stopped stopped = stoppedWith(0);
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        select gen_random_uuid(), :t, :u, 'robo real ' || n, 'MOMENTUM_VOLUME', '1', 'STOPPED',
                          now(), now(), 'REAL'
                        from generate_series(1, 99) n""")
                .param("t", stopped.tenantId())
                .param("u", stopped.userId())
                .update();
        jdbc.sql("""
                        insert into bot_position_close_request (request_id, bot_id, tenant_id, user_id, requested_at)
                        select gen_random_uuid(), b.bot_id, b.tenant_id, b.owner_user_id, now() - (n || ' minutes')::interval
                        from bot b cross join generate_series(1, 100) n
                        where b.tenant_id = :t""").param("t", stopped.tenantId()).update();
        jdbc.sql("""
                        insert into real_close_item (request_id, mint, tenant_id, user_id, bot_id, planned_base_units,
                          created_at, ended_at, end_reason)
                        select r.request_id, 'MINT' || substr(r.request_id::text, 1, 8), r.tenant_id, r.user_id,
                          r.bot_id, 10, r.requested_at,
                          case when r.requested_at < now() - interval '1 minute' then now() end,
                          case when r.requested_at < now() - interval '1 minute' then 'NOTHING_TO_SELL' end
                        from bot_position_close_request r where r.tenant_id = :t""").param("t", stopped.tenantId()).update();
        connect(OWNER).sql("analyze bot_position_close_request").update();
        connect(OWNER).sql("analyze real_close_item").update();
        UUID request = jdbc.sql("select request_id from bot_position_close_request where bot_id = :b"
                        + " order by requested_at desc limit 1")
                .param("b", stopped.botId())
                .query(UUID.class)
                .single();

        String open = plan("""
                explain select i.request_id from real_close_item i
                  where i.tenant_id = {T} and i.bot_id = {B} and i.ended_at is null
                    and not exists (select 1 from real_order o
                      where o.idempotency_key = i.request_id::text || ':' || i.mint
                        and o.state in ('CONFIRMED', 'FAILED', 'CANCELLED'))
                  order by i.created_at desc limit 1""", stopped, request);
        String items = plan("""
                explain select i.mint from real_close_item i
                  left join real_order o on o.idempotency_key = i.request_id::text || ':' || i.mint
                    and o.tenant_id = i.tenant_id
                 where i.tenant_id = {T} and i.request_id = {R} and i.bot_id = {B}""", stopped, request);
        String byBot = plan("""
                explain select request_id from bot_position_close_request
                 where bot_id = {B} and tenant_id = {T} and request_id = {R}""", stopped, request);
        System.out.println("RealCloseRequestPlanIT (10,000 requests):\nhasOpen:\n" + open + "\nitems:\n" + items
                + "\nrequest of a bot:\n" + byBot);

        assertThat(jdbc.sql("select count(*) from bot_position_close_request where tenant_id = :t")
                        .param("t", stopped.tenantId())
                        .query(Long.class)
                        .single())
                .isEqualTo(10_000L);
        // Either partial index of the open items (both hold only the items without end); never the whole table.
        assertThat(open)
                .containsAnyOf("real_close_item_open_bot_idx", "real_close_item_open_idx")
                .doesNotContain("Seq Scan on real_close_item");
        assertThat(items).contains("real_close_item_pk");
        assertThat(byBot).containsAnyOf("bot_position_close_request_pkey", "bot_position_close_request_bot_idx");
    }

    private String plan(String sql, Stopped stopped, UUID request) {
        return String.join(
                "\n",
                jdbc.sql(sql.replace("{T}", "'" + stopped.tenantId() + "'::uuid")
                                .replace("{B}", "'" + stopped.botId() + "'::uuid")
                                .replace("{R}", "'" + request + "'::uuid"))
                        .query(String.class)
                        .list());
    }
}
