package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.infra.DiscoveryMetrics;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import io.micrometer.core.instrument.MeterRegistry;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 19 of 261201-bot-delete-discovery U1 (observability-design.md OD-2, NFR5.3; security-design.md SD-2): the gauge
 * of the ACTIVE discovery bots without a selected token in 24 hours, from the two reads of the owning modules. The four
 * bots of OD-2: active for more than 24 h without a hit (counted), with a hit in the window (not counted), with only
 * empty cycles (counted), active for less than 24 h (not counted); plus a bot with its own filters (never counted) and
 * a REAL bot in discovery (counted in REAL only). The database is shared with other suites, so the test compares two
 * runs of the job: before and after it moved its own bots back in time.
 */
class DiscoveryStarvationIT extends AbstractU5WorkerIT {

    @Autowired
    private DiscoveryStarvationJob job;

    @Autowired
    private MeterRegistry meters;

    @Test
    void theGaugeCountsByModeTheBotsWithoutASelectedTokenIn24Hours() {
        // At most 3 ACTIVE bots per person (BR2.2): two people.
        Principal person = newPerson();
        Principal other = newPerson();
        UUID starved = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        UUID fed = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        UUID onlyEmpty = DiscoveryFixtures.active(fixtures, commands, person, DiscoveryFixtures.discovery());
        UUID young = DiscoveryFixtures.active(fixtures, commands, other, DiscoveryFixtures.discovery());
        UUID ownRules = DiscoveryFixtures.active(
                fixtures,
                commands,
                other,
                DiscoveryFixtures.customRules(
                        new com.memetrade.bots.domain.BotConfigValidator.RawRule("LIQUIDITY", "GTE", "1000")));
        Instant now = clock.instant();
        UUID real = realDiscoveryBot(other, now);
        Map<DiscoveryMetrics.Mode, Long> before = job.runOnce().orElseThrow();

        for (UUID bot : new UUID[] {starved, fed, onlyEmpty, ownRules, real}) {
            activeSince(bot, now.minus(Duration.ofHours(25)));
        }
        activeSince(young, now.minus(Duration.ofHours(23)));
        record(fed, person, now.minus(Duration.ofHours(1)), 3);
        record(fed, person, now.minus(Duration.ofHours(30)), 0);
        record(onlyEmpty, person, now.minus(Duration.ofHours(2)), 0);
        record(starved, person, now.minus(Duration.ofHours(30)), 4);
        Map<DiscoveryMetrics.Mode, Long> after = job.runOnce().orElseThrow();

        assertThat(after.get(DiscoveryMetrics.Mode.PAPER) - before.get(DiscoveryMetrics.Mode.PAPER))
                .isEqualTo(2);
        assertThat(after.get(DiscoveryMetrics.Mode.REAL) - before.get(DiscoveryMetrics.Mode.REAL))
                .isEqualTo(1);
        assertThat(gauge("PAPER")).isEqualTo(after.get(DiscoveryMetrics.Mode.PAPER));
        assertThat(gauge("REAL")).isEqualTo(after.get(DiscoveryMetrics.Mode.REAL));
    }

    @Test
    void bothModesAreAlwaysWrittenEvenWithoutAnyBot() {
        Map<DiscoveryMetrics.Mode, Long> counts = job.runOnce().orElseThrow();

        assertThat(counts).containsOnlyKeys(DiscoveryMetrics.Mode.PAPER, DiscoveryMetrics.Mode.REAL);
        assertThat(gauge("PAPER")).isEqualTo(counts.get(DiscoveryMetrics.Mode.PAPER));
        assertThat(gauge("REAL")).isEqualTo(counts.get(DiscoveryMetrics.Mode.REAL));
        assertThat(meters.get("discovery_starvation_last_success_timestamp_seconds")
                        .gauge()
                        .value())
                .isEqualTo(clock.instant().getEpochSecond());
    }

    // ----- helpers -----

    private long gauge(String mode) {
        return (long) meters.get("discovery_bots_without_selection_24h")
                .tag("mode", mode)
                .gauge()
                .value();
    }

    private void activeSince(UUID botId, Instant at) {
        jdbc.sql("update bot set active_since = :at where bot_id = :b")
                .param("at", Timestamp.from(at))
                .param("b", botId)
                .update();
    }

    private void record(UUID botId, Principal person, Instant at, int selected) {
        StringBuilder tokens = new StringBuilder("[");
        for (int i = 0; i < selected; i++) {
            tokens.append(i == 0 ? "" : ",")
                    .append("{\"chain\":\"solana\",\"mint\":\"Disc")
                    .append(i)
                    .append("\",\"fields\":{}}");
        }
        tokens.append(']');
        jdbc.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                            filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints)
                        values (:id, :bot, :tenant, 'PAPER', :at, 'DEFAULT', 1, 69, 'SELECTED', :count,
                            cast(:selected as jsonb), '[]'::jsonb)""")
                .param("id", UUID.randomUUID())
                .param("bot", botId)
                .param("tenant", person.tenantId())
                .param("at", Timestamp.from(at))
                .param("count", selected)
                .param("selected", tokens.toString())
                .update();
    }

    /** An ACTIVE REAL bot in discovery, written as a row (the API refuses it until the U3): only for the gauge. */
    private UUID realDiscoveryBot(Principal person, Instant now) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market, active_since)
                        values (:b, :t, :u, 'robo real', 'MOMENTUM_VOLUME', 'v1', 'ACTIVE', :now, :now, 'REAL', :now)""")
                .param("b", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("now", Timestamp.from(now))
                .update();
        return botId;
    }
}
