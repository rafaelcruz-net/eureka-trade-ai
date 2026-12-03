package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.OwnTestDatabase;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261201-bot-delete-discovery U2, Step 12 (performance-design.md PD-1; NFR4.5): on a database of its own with 10.000
 * bots of 100 people, 3.000 of them marked as deleted, the plans of the list, of the count and of the dispatch of the
 * cycles reach the mark by its primary key: no {@code Seq Scan} on {@code bot_deletion} reading more than 3.000 rows for
 * one person. The plans and their times are only recorded in the log (no gate on time).
 */
@Tag("u2-bot-deletion")
class BotDeletionPlanIT {

    private static final Logger log = LoggerFactory.getLogger(BotDeletionPlanIT.class);

    private static final String PREFIX = "u2del_plan_";
    private static final int PEOPLE = 100;
    private static final int BOTS_PER_PERSON = 100;
    private static final int MARKED_PER_PERSON = 30;

    private static UUID tenant;
    private static UUID owner;

    @BeforeAll
    static void seed() {
        JdbcClient app = OwnTestDatabase.connect(PREFIX, AbstractPostgresIT.APP);
        long already = app.sql("select count(*) from bot where name like 'plan-%'")
                .query(Long.class)
                .single();
        if (already == 0) {
            app.sql("""
                            insert into tenant (tenant_id, name, status, created_at)
                            select ('00000000-0000-4000-8000-' || lpad(p::text, 12, '0'))::uuid, 'plan', 'ACTIVE',
                                   timestamptz '2026-01-01 00:00:00+00'
                            from generate_series(1, :people) p""").param("people", PEOPLE).update();
            app.sql("""
                            insert into app_user (user_id, tenant_id, role, status, created_at)
                            select ('00000000-0000-4000-9000-' || lpad(p::text, 12, '0'))::uuid,
                                   ('00000000-0000-4000-8000-' || lpad(p::text, 12, '0'))::uuid, 'BETA_USER',
                                   'ACTIVE', timestamptz '2026-01-01 00:00:00+00'
                            from generate_series(1, :people) p""").param("people", PEOPLE).update();
            app.sql("""
                            insert into bot_owner (tenant_id, owner_user_id, created_at)
                            select ('00000000-0000-4000-8000-' || lpad(p::text, 12, '0'))::uuid,
                                   ('00000000-0000-4000-9000-' || lpad(p::text, 12, '0'))::uuid,
                                   timestamptz '2026-01-01 00:00:00+00'
                            from generate_series(1, :people) p""").param("people", PEOPLE).update();
            app.sql("""
                            insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                                             created_at, updated_at, market)
                            select gen_random_uuid(),
                                   ('00000000-0000-4000-8000-' || lpad(p::text, 12, '0'))::uuid,
                                   ('00000000-0000-4000-9000-' || lpad(p::text, 12, '0'))::uuid,
                                   'plan-' || b, 'MOMENTUM_VOLUME', '1',
                                   case when b % 10 = 0 then 'ACTIVE' else 'STOPPED' end,
                                   timestamptz '2026-01-01 00:00:00+00' + b * interval '1 minute',
                                   timestamptz '2026-01-01 00:00:00+00' + b * interval '1 minute', 'PAPER'
                            from generate_series(1, :people) p, generate_series(1, :bots) b""").param("people", PEOPLE).param("bots", BOTS_PER_PERSON).update();
            app.sql("""
                            insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                                                      market, actor_user_id)
                            select bot_id, tenant_id, updated_at, updated_at + interval '15 seconds', 'STOPPED', market,
                                   owner_user_id
                            from (select b.*, row_number() over (partition by tenant_id order by bot_id) as n
                                  from bot b where b.name like 'plan-%' and b.state = 'STOPPED') ranked
                            where n <= :marked""").param("marked", MARKED_PER_PERSON).update();
        }
        OwnTestDatabase.analyze(PREFIX);
        tenant = UUID.fromString("00000000-0000-4000-8000-000000000001");
        owner = UUID.fromString("00000000-0000-4000-9000-000000000001");
    }

    @Test
    void theSeedHasTenThousandBotsAndThreeThousandMarks() {
        JdbcClient app = OwnTestDatabase.connect(PREFIX, AbstractPostgresIT.APP);
        assertThat(app.sql("select count(*) from bot where name like 'plan-%'")
                        .query(Long.class)
                        .single())
                .isEqualTo((long) PEOPLE * BOTS_PER_PERSON);
        assertThat(app.sql("select count(*) from bot_deletion")
                        .query(Long.class)
                        .single())
                .isEqualTo((long) PEOPLE * MARKED_PER_PERSON);
    }

    @Test
    void theListTheCountsAndTheDispatchNeverScanTheMarksOfEveryone() {
        JdbcClient owners = OwnTestDatabase.connect(PREFIX, AbstractPostgresIT.OWNER);
        String scope = "b.tenant_id = '" + tenant + "' and b.owner_user_id = '" + owner + "'";
        String notDeleted = " and not exists (select 1 from bot_deletion d where d.bot_id = b.bot_id)";
        List<String> queries = List.of(
                "select b.bot_id from bot b where " + scope + notDeleted
                        + " order by b.updated_at desc, b.bot_id desc limit 51",
                "select count(*) from bot b where " + scope + notDeleted,
                "select count(*) from bot b where " + scope + " and b.state = 'ACTIVE'" + notDeleted,
                "select bot_id, tenant_id, owner_user_id, market from bot b where b.state = 'ACTIVE'" + notDeleted
                        + " order by bot_id");
        for (String query : queries) {
            String plan = String.join(
                    "\n",
                    owners.sql("explain (analyze, buffers) " + query)
                            .query(String.class)
                            .list());
            log.info("event=BOT_DELETION_PLAN query={}\n{}", query, plan);
            assertThat(seqScanRowsOfTheMarks(plan)).as(plan).isLessThanOrEqualTo(3_000);
        }
    }

    /** The rows read by a {@code Seq Scan} on {@code bot_deletion} in the plan (0 without one). */
    private static long seqScanRowsOfTheMarks(String plan) {
        long worst = 0;
        Matcher scans = Pattern.compile("Seq Scan on bot_deletion d .*?actual time=[^ ]+ rows=(\\d+) loops=(\\d+)")
                .matcher(plan);
        while (scans.find()) {
            worst = Math.max(worst, Long.parseLong(scans.group(1)) * Long.parseLong(scans.group(2)));
        }
        return worst;
    }
}
