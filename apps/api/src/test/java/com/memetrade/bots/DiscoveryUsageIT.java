package com.memetrade.bots;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.bots.api.CreationFactErasure;
import com.memetrade.bots.api.DiscoveryUsage;
import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.bots.api.DiscoveryUsage.CreationFact;
import com.memetrade.bots.api.DiscoveryUsage.Market;
import com.memetrade.bots.api.DiscoveryUsage.SelectionKindAtCreation;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.U5AdminRows;
import com.memetrade.testsupport.U5AdminRows.Guest;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Step 5 of 261201-bot-delete-discovery U5 (BR2.2, BR4.6; NFR2.1, NFR3.10; performance-design.md PD-2): the count of
 * the bots that use the default filter and the creation facts, on the migrated tables. The database is shared by every
 * test class, so each case reads the count before and after its own rows, inside a transaction that is rolled back.
 */
class DiscoveryUsageIT extends AbstractPostgresIT {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    @Autowired
    private DiscoveryUsage usage;

    @Autowired
    private CreationFactErasure erasure;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private U5AdminRows rows;

    @BeforeEach
    void rows() {
        rows = new U5AdminRows(jdbc);
    }

    private void rolledBack(Runnable body) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            body.run();
            status.setRollbackOnly();
        });
    }

    @Test
    void paperAndRealBotsInDiscoveryAreCountedApart() {
        rolledBack(() -> {
            AffectedBots before = usage.countUsingDefaultFilter();
            Guest guest = rows.guest(AT);
            rows.bot(guest, "PAPER", "DISCOVERY", "ACTIVE", AT);
            rows.bot(guest, "PAPER", "DISCOVERY", "PAUSED", AT);
            rows.bot(guest, "REAL", "DISCOVERY", "STOPPED", AT);

            AffectedBots after = usage.countUsingDefaultFilter();

            assertThat(after.paper() - before.paper()).isEqualTo(2);
            assertThat(after.real() - before.real()).isEqualTo(1);
        });
    }

    @Test
    void aBotMarkedAsDeletedIsNotCounted() {
        rolledBack(() -> {
            AffectedBots before = usage.countUsingDefaultFilter();
            Guest guest = rows.guest(AT);
            UUID deleted = rows.bot(guest, "REAL", "DISCOVERY", "STOPPED", AT);
            rows.markDeleted(guest, deleted, "REAL", AT);
            rows.bot(guest, "PAPER", "DISCOVERY", "STOPPED", AT);

            AffectedBots after = usage.countUsingDefaultFilter();

            assertThat(after).isEqualTo(new AffectedBots(before.paper() + 1, before.real()));
        });
    }

    @Test
    void botsWithTheirOwnRulesOrTokensAreNotCounted() {
        rolledBack(() -> {
            AffectedBots before = usage.countUsingDefaultFilter();
            Guest guest = rows.guest(AT);
            rows.bot(guest, "PAPER", "CUSTOM_RULES", "ACTIVE", AT);
            rows.bot(guest, "REAL", "TOKENS", "ACTIVE", AT);

            assertThat(usage.countUsingDefaultFilter()).isEqualTo(before);
        });
    }

    @Test
    void aDraftInDiscoveryIsCounted() {
        rolledBack(() -> {
            AffectedBots before = usage.countUsingDefaultFilter();
            Guest guest = rows.guest(AT);
            rows.bot(guest, "PAPER", "DISCOVERY", "DRAFT", AT);
            rows.bot(guest, "REAL", "DISCOVERY", "VALIDATED", AT);

            assertThat(usage.countUsingDefaultFilter())
                    .isEqualTo(new AffectedBots(before.paper() + 1, before.real() + 1));
        });
    }

    /** NFR2.1: the answer has the two modes and nothing that adds them. */
    @Test
    void theCountHasNoTotalField() {
        assertThat(Arrays.stream(AffectedBots.class.getRecordComponents()).map(RecordComponent::getName))
                .containsExactly("paper", "real");
    }

    @Test
    void theCreationFactsCarryTheModeAndLeaveOutOtherTenantsAndAnErasedAccount() {
        rolledBack(() -> {
            Guest guest = rows.guest(AT);
            Guest other = rows.guest(AT);
            Guest anonymized = rows.guest(AT);
            UUID paper = rows.createdBot(guest, "PAPER", "DISCOVERY", AT.plusSeconds(60));
            UUID real = rows.createdBot(guest, "REAL", "TOKENS", AT.plusSeconds(120));
            rows.createdBot(guest, "PAPER", "DISCOVERY", AT.minusSeconds(1));
            rows.createdBot(other, "PAPER", "DISCOVERY", AT.plusSeconds(60));
            rows.createdBot(anonymized, "PAPER", "DISCOVERY", AT.plusSeconds(60));
            erasure.eraseTenant(anonymized.tenantId());

            List<CreationFact> facts =
                    usage.creationFacts(List.of(guest.tenantId(), anonymized.tenantId()), AT, AT.plusSeconds(3600));

            assertThat(facts)
                    .containsExactly(
                            new CreationFact(
                                    paper,
                                    guest.tenantId(),
                                    Market.PAPER,
                                    SelectionKindAtCreation.DISCOVERY,
                                    AT.plusSeconds(60)),
                            new CreationFact(
                                    real,
                                    guest.tenantId(),
                                    Market.REAL,
                                    SelectionKindAtCreation.TOKENS,
                                    AT.plusSeconds(120)));
            assertThat(usage.creationFacts(List.of(), AT, AT.plusSeconds(3600))).isEmpty();
        });
    }
}
