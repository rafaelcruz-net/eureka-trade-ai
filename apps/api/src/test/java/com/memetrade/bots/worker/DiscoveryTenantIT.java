package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5WorkerIT;
import com.memetrade.testsupport.DiscoveryFixtures;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 15 of 261201-bot-delete-discovery U1 (NFR3.3, NFR3.5; security-design.md SD-1): the worker writes the record of
 * a cycle with the tenant of the bot row it read, and the read of the last cycle never crosses tenants.
 */
class DiscoveryTenantIT extends AbstractU5WorkerIT {

    private static final Instant SLOT = Instant.parse("2026-10-28T12:05:00Z");

    @Autowired
    private CycleRunner cycles;

    @Autowired
    private CycleSelectionHistory history;

    @Test
    void eachRecordGoesToTheTenantOfItsBotAndIsReadOnlyByThatTenant() {
        Principal first = newPerson();
        Principal second = newPerson();
        UUID firstBot = DiscoveryFixtures.active(fixtures, commands, first, DiscoveryFixtures.discovery());
        UUID secondBot = DiscoveryFixtures.active(fixtures, commands, second, DiscoveryFixtures.discovery());
        clock.set(SLOT.plusSeconds(60));
        listing.tokens(List.of());

        cycles.run(new BotRef(firstBot, TenantScope.of(first)), SLOT);
        cycles.run(new BotRef(secondBot, TenantScope.of(second)), SLOT);

        assertThat(tenantOf(firstBot)).isEqualTo(first.tenantId());
        assertThat(tenantOf(secondBot)).isEqualTo(second.tenantId());
        assertThat(history.lastCycle(firstBot, first.tenantId())).isPresent();
        assertThat(history.lastCycle(firstBot, second.tenantId())).isEmpty();
        assertThat(history.lastCycle(secondBot, first.tenantId())).isEmpty();
    }

    private UUID tenantOf(UUID botId) {
        return jdbc.sql("select tenant_id from cycle_selection_record where bot_id = :b")
                .param("b", botId)
                .query(UUID.class)
                .single();
    }
}
