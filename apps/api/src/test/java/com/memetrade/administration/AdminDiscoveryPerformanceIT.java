package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.testsupport.AbstractU5AdminIT;
import com.memetrade.testsupport.AdminSessions.AdminSession;
import com.memetrade.testsupport.U5AdminRows;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 10 of 261201-bot-delete-discovery U5 (NFR4.2 to NFR4.5; performance-design.md PD-3): the four administrative
 * routes on the volume of the beta (20 guests, 200 bots, 2,000 PAPER orders and 50 versions of the default filter): 5
 * warm-up calls and 50 measured calls per route, and the 95th percentile of each one: the history and the affected bots
 * up to 300 ms, the creation up to 500 ms and the goals up to 1 s. In process (MockMvc), on the PostgreSQL of the tests.
 */
class AdminDiscoveryPerformanceIT extends AbstractU5AdminIT {

    private static final Instant EARLY = Instant.parse("2025-05-01T00:00:00Z");
    private static final int WARM_UP = 5;
    private static final int MEASURED = 50;

    @Test
    void theFourRoutesStayWithinTheirPercentileOnTheVolumeOfTheBeta() throws Exception {
        seedTheVolumeOfTheBeta();
        AdminSession session = sessionOf(newAdministrator());

        long history = p95(() -> getRoute(VERSIONS, session.bearer()));
        long affected = p95(() -> getRoute(AFFECTED, session.bearer()));
        long goals = p95(() -> getRoute(GOALS, session.bearer()));
        int[] next = {currentVersion()};
        long creation = p95(() -> {
            int base = next[0];
            MockHttpServletResponse created = postVersion(
                    session.bearer(), versionBody(base, Integer.toString(60_000 + base), "120000", "250", "90", "60"));
            next[0] = base + 1;
            return created;
        });

        assertThat(history).as("p95 of the history (ms)").isLessThanOrEqualTo(300);
        assertThat(affected).as("p95 of the affected bots (ms)").isLessThanOrEqualTo(300);
        assertThat(creation).as("p95 of the creation (ms)").isLessThanOrEqualTo(500);
        assertThat(goals).as("p95 of the goals (ms)").isLessThanOrEqualTo(1_000);
    }

    /** Runs the warm-up and the measured calls; every call must succeed. Returns the 95th percentile in ms. */
    private long p95(Callable<MockHttpServletResponse> call) throws Exception {
        for (int index = 0; index < WARM_UP; index++) {
            assertThat(call.call().getStatus()).isBetween(200, 201);
        }
        List<Long> times = new ArrayList<>();
        for (int index = 0; index < MEASURED; index++) {
            long started = System.nanoTime();
            MockHttpServletResponse response = call.call();
            times.add(Duration.ofNanos(System.nanoTime() - started).toMillis());
            assertThat(response.getStatus()).isBetween(200, 201);
        }
        times.sort(Long::compare);
        return times.get((int) Math.ceil(0.95 * times.size()) - 1);
    }

    private int currentVersion() {
        return jdbc.sql("select max(version) from default_filter_version")
                .query(Integer.class)
                .single();
    }

    private void seedTheVolumeOfTheBeta() {
        List<UUID> paperBots = new ArrayList<>();
        for (int guestIndex = 0; guestIndex < 20; guestIndex++) {
            U5AdminRows.Guest guest = rows.guest(EARLY.plusSeconds(guestIndex));
            for (int botIndex = 0; botIndex < 10; botIndex++) {
                Instant created = EARLY.plus(Duration.ofMinutes(2 + botIndex));
                String market = botIndex % 2 == 0 ? "PAPER" : "REAL";
                String kind = botIndex % 3 == 0 ? "TOKENS" : "DISCOVERY";
                UUID bot = rows.createdBot(guest, market, kind, created);
                if ("PAPER".equals(market)) {
                    rows.paperOrder(guest, bot, "FILLED", created.plusSeconds(60));
                    paperBots.add(bot);
                }
            }
        }
        int remaining = 2_000 - paperBots.size();
        jdbc.sql("""
                        insert into paper_order (order_id, tenant_id, owner_user_id, bot_id, decision_id,
                          idempotency_key, content_digest, kind, side, chain, token_mint, requested_quantity,
                          limits_version, status, created_at)
                        select gen_random_uuid(), a.tenant_id, a.owner_user_id, a.bot_id, gen_random_uuid(),
                          'u5-volume-' || gen_random_uuid(), repeat('0', 64), 'TRADE', 'BUY', 'solana',
                          'U5VolumeMint' || n, 1, 1, 'FILLED', cast(:at as timestamptz) + make_interval(mins => n)
                        from generate_series(1, :remaining) as n
                        join paper_account a on a.bot_id = (cast(:bots as uuid[]))[1 + (n % :count)]""")
                .param("at", Timestamp.from(EARLY.plus(Duration.ofHours(1))))
                .param("remaining", remaining)
                .param("bots", paperBots.toArray(UUID[]::new))
                .param("count", paperBots.size())
                .update();
        jdbc.sql("""
                        insert into default_filter_version (version, liquidity_min, volume_24h_min, holders_min,
                            age_minutes_min, risk_score_max, risk_weight_set_version, created_by, created_at)
                        select v, 50000 + v, 100000, 200, 60, 69, 1, 'u5-volume', now()
                        from generate_series(2, 50) as v""").update();
        AffectedBots affected = usage.countUsingDefaultFilter();
        assertThat(affected.paper()).as("the seeded PAPER bots in discovery").isPositive();
        assertThat(affected.real()).as("the seeded REAL bots in discovery").isPositive();
    }
}
