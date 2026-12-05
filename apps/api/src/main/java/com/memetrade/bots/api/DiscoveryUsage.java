package com.memetrade.bots.api;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Contract C8 of 261201-bot-delete-discovery U5 (BR2.2, BR4.2 to BR4.6; ADR-005, ADR-007): two reads ACROSS the
 * tenants for the administrator, used only by {@code com.memetrade.administration} (ArchUnit, security-design.md SD-7).
 * Nothing is written and no person, wallet nor value leaves them: only counts, ids, modes, kinds and instants.
 */
public interface DiscoveryUsage {

    /**
     * BR2.2: the bots whose selection is DISCOVERY, in any state (a draft in discovery uses the new version when it is
     * activated), without the bots marked as deleted, per mode. There is no total (NFR2).
     *
     * @throws org.springframework.dao.DataAccessException when the count cannot be read
     */
    AffectedBots countUsingDefaultFilter();

    /**
     * BR4.2 to BR4.4, BR4.6: the creation facts of the bots of {@code tenants} created from {@code from} to {@code to}
     * (both inclusive), with the mode of the bot. The fact of a bot marked as deleted stays; the one of a draft deleted
     * for good went away with it; the facts of an anonymized account were erased with it.
     */
    List<CreationFact> creationFacts(Collection<UUID> tenants, Instant from, Instant to);

    /** The number of bots per mode, never summed. */
    record AffectedBots(int paper, int real) {

        public AffectedBots {
            if (paper < 0 || real < 0) {
                throw new IllegalArgumentException("A count of bots is never negative");
            }
        }
    }

    /** The mode of a bot. */
    enum Market {
        PAPER,
        REAL
    }

    /** The kind of the selection of a bot when it left the draft (bot_creation_fact). */
    enum SelectionKindAtCreation {
        DISCOVERY,
        CUSTOM_RULES,
        TOKENS
    }

    record CreationFact(
            UUID botId, UUID tenantId, Market market, SelectionKindAtCreation selectionKind, Instant createdAt) {

        public CreationFact {
            Objects.requireNonNull(botId, "botId");
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(market, "market");
            Objects.requireNonNull(selectionKind, "selectionKind");
            Objects.requireNonNull(createdAt, "createdAt");
        }
    }
}
