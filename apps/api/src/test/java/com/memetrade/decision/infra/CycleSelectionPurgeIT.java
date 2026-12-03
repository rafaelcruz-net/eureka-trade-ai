package com.memetrade.decision.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 19 of 261201-bot-delete-discovery U1 (BR2.5; security-design.md SD-2): the daily purge of the decision module
 * deletes only the cycle selection records older than 30 days, of every tenant, and a second round deletes nothing
 * more. The record at exactly 30 days stays (the cutoff is exclusive).
 */
class CycleSelectionPurgeIT extends AbstractU5WorkerIT {

    @Autowired
    private CycleSelectionPurgeJob purge;

    @Test
    void onlyTheRecordsOlderThan30DaysGo() {
        Principal first = newPerson();
        Principal second = newPerson();
        UUID firstBot = DiscoveryFixtures.active(fixtures, commands, first, DiscoveryFixtures.discovery());
        UUID secondBot = DiscoveryFixtures.active(fixtures, commands, second, DiscoveryFixtures.discovery());
        Instant now = clock.instant();
        UUID old = record(firstBot, first, now.minus(Duration.ofDays(31)));
        UUID otherTenantOld = record(secondBot, second, now.minus(Duration.ofDays(45)));
        UUID atTheEdge = record(firstBot, first, now.minus(Duration.ofDays(30)));
        UUID recent = record(secondBot, second, now.minus(Duration.ofDays(2)));

        CycleSelectionPurgeJob.Round round = purge.runOnce();
        CycleSelectionPurgeJob.Round again = purge.runOnce();

        assertThat(round.ran()).isTrue();
        assertThat(round.deleted()).isGreaterThanOrEqualTo(2);
        assertThat(exists(old)).isFalse();
        assertThat(exists(otherTenantOld)).isFalse();
        assertThat(exists(atTheEdge)).isTrue();
        assertThat(exists(recent)).isTrue();
        assertThat(again.ran()).isTrue();
        assertThat(again.deleted()).isZero();
    }

    @Test
    void thePurgeDeclaresThirtyDaysFromTheCycle() {
        var declaration = new DecisionRetentionDeclarationConfig().cycleSelectionPurgeDeclaration();

        assertThat(declaration.purgeId()).isEqualTo("cycleSelectionPurge");
        assertThat(declaration.retention()).isEqualTo(com.memetrade.shared.retention.RetentionTerm.days(30));
        assertThat(declaration.anchor()).isEqualTo(com.memetrade.shared.retention.RetentionAnchor.CREATED);
    }

    private UUID record(UUID botId, Principal person, Instant at) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                            filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints)
                        values (:id, :bot, :tenant, 'PAPER', :at, 'DEFAULT', 1, 69, 'SELECTED', 0, '[]'::jsonb,
                            '[]'::jsonb)""")
                .param("id", id)
                .param("bot", botId)
                .param("tenant", person.tenantId())
                .param("at", Timestamp.from(at))
                .update();
        return id;
    }

    private boolean exists(UUID recordId) {
        return jdbc.sql("select count(*) from cycle_selection_record where record_id = :id")
                        .param("id", recordId)
                        .query(Long.class)
                        .single()
                > 0;
    }
}
