package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 19 of 261201-bot-delete-discovery U1 (observability-design.md OD-2, NFR5.3): the second read of the starvation
 * gauge ({@link CycleSelectionHistory#botsWithSelectionSince}) over 200 bots in discovery and 30 days of records at one
 * cycle per minute (about 8,6 million rows, 5% with a selected token). The {@code EXPLAIN (ANALYZE, BUFFERS)} of the
 * read, which should use {@code cycle_selection_record_hit_idx}, and the p95 of 50 runs go to the log only: the test
 * fails only for a wrong result, never for the time. Bots 190 to 199 never had a selected token.
 */
@Tag("discovery-measurement")
class DiscoveryStarvationMeasurementIT extends AbstractPostgresIT {

    private static final Logger log = LoggerFactory.getLogger(DiscoveryStarvationMeasurementIT.class);
    private static final int BOTS = 200;
    private static final int STARVED_FROM = 190;
    private static final int MINUTES = 30 * 24 * 60;

    @Autowired
    private CycleSelectionHistory history;

    @Test
    void theReadOfTheHitsOver30DaysOfRecordsIsLoggedAndAnswersTheFedBots() {
        Instant now = clock.instant();
        List<UUID> bots = seed(now);
        try {
            measure(bots, now);
        } finally {
            // The 200 ACTIVE bots and their rows never reach the other suites of the shared database.
            var owner = AbstractPostgresIT.connect(AbstractPostgresIT.OWNER);
            owner.sql("delete from cycle_selection_record where bot_id = any(:ids)")
                    .param("ids", bots.toArray(UUID[]::new))
                    .update();
            owner.sql("delete from bot where bot_id = any(:ids)")
                    .param("ids", bots.toArray(UUID[]::new))
                    .update();
        }
    }

    private void measure(List<UUID> bots, Instant now) {
        Set<UUID> ids = new HashSet<>(bots);
        Instant since = now.minus(Duration.ofHours(24));

        Set<UUID> fed = history.botsWithSelectionSince(ids, since);

        assertThat(fed).hasSize(STARVED_FROM).containsExactlyInAnyOrderElementsOf(bots.subList(0, STARVED_FROM));
        String plan = String.join(
                "|",
                jdbc.sql("""
                                explain (analyze, buffers) select distinct bot_id from cycle_selection_record
                                where bot_id = any(:ids) and selected_count > 0 and cycle_at >= :since""")
                        .param("ids", ids.toArray(UUID[]::new))
                        .param("since", Timestamp.from(since))
                        .query(String.class)
                        .list());
        long[] nanos = new long[50];
        for (int i = 0; i < nanos.length; i++) {
            long started = System.nanoTime();
            history.botsWithSelectionSince(ids, since);
            nanos[i] = System.nanoTime() - started;
        }
        Arrays.sort(nanos);
        log.info(
                "Discovery starvation measurement: rows={}, usesHitIndex={}, p50Ms={}, p95Ms={}, plan={}",
                (long) BOTS * MINUTES,
                plan.contains("cycle_selection_record_hit_idx"),
                nanos[24] / 1_000_000.0,
                nanos[47] / 1_000_000.0,
                plan);
    }

    /** 200 ACTIVE bots in discovery of one synthetic account and one record per bot and minute over 30 days. */
    private List<UUID> seed(Instant now) {
        TestAccounts.Seeded account = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", account.tenantId())
                .param("u", account.userId())
                .update();
        List<UUID> bots = new java.util.ArrayList<>();
        for (int i = 0; i < BOTS; i++) {
            UUID botId = UUID.randomUUID();
            bots.add(botId);
            jdbc.sql("""
                            insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version,
                              state, created_at, updated_at, active_since)
                            values (:b, :t, :u, 'medida', 'MOMENTUM_VOLUME', 'v1', 'ACTIVE', :at, :at, :at)""")
                    .param("b", botId)
                    .param("t", account.tenantId())
                    .param("u", account.userId())
                    .param("at", Timestamp.from(now.minus(Duration.ofDays(31))))
                    .update();
        }
        jdbc.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                            filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints)
                        select gen_random_uuid(), b.bot_id, :t, 'PAPER', cast(:now as timestamptz) - make_interval(mins => m), 'DEFAULT', 1,
                               69, 'SELECTED',
                               case when b.n <= :fed and m % 20 = 0 then 1 else 0 end, '[]'::jsonb, '[]'::jsonb
                        from unnest(:ids) with ordinality as b(bot_id, n), generate_series(1, :minutes) m""")
                .param("t", account.tenantId())
                .param("now", Timestamp.from(now))
                .param("fed", STARVED_FROM)
                .param("ids", bots.toArray(UUID[]::new))
                .param("minutes", MINUTES)
                .update();
        AbstractPostgresIT.connect(AbstractPostgresIT.OWNER)
                .sql("analyze cycle_selection_record")
                .update();
        return bots;
    }
}
