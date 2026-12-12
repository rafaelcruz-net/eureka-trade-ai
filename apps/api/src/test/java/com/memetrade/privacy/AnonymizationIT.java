package com.memetrade.privacy;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.infra.JdbcPnlSnapshotStore;
import com.memetrade.pnl.infra.PaperPnlHistoryPass;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261211-canvas-charts U1, Step 15: WRITTEN BEFORE THE CODE of the step (BR4.1, BR4.2; ADR-004; NFR13.1, NFR13.2;
 * US4.4). The anonymization of today reaches the snapshots of the P&L PAPER: before it the hourly pass writes the hour
 * of the person; after it the pass writes no new snapshot for the account, and the snapshots already written stay (until
 * the purge of 31 days) with only the internal identifiers, never the address of the wallet. The rest of the
 * anonymization tests of today ({@code AnonymizationKeepsHistoryIT}, {@code AnonymizationNoWalletLeftIT} and the
 * others) stay green beside it.
 */
@Tag("u1-pnl-chart")
class AnonymizationIT extends AbstractAnonymizationIT {

    private static final Instant BEFORE = Instant.parse("2026-10-28T11:05:00Z");
    private static final Instant AFTER = Instant.parse("2026-10-28T12:05:00Z");

    @Autowired
    private PaperPnlHistoryPass pass;

    @Autowired
    private JdbcPnlSnapshotStore store;

    @Test
    void afterTheAnonymizationThePassWritesNoNewSnapshotAndTheWrittenOnesCarryNoPersonalData() throws Exception {
        Deletion deletion = deletionInProgress();
        Principal person = deletion.guest().principal();
        seedBot(person, "ACTIVE");
        runPassAt(BEFORE);
        assertThat(snapshots(person))
                .as("the pass writes the hour of the person before")
                .hasSize(1);

        anonymize(deletion);
        runPassAt(AFTER);

        List<PnlSnapshot> after = snapshots(person);
        assertThat(after).as("no new snapshot after the anonymization").hasSize(1);
        assertThat(after.getFirst().hourStart()).isEqualTo(Instant.parse("2026-10-28T11:00:00Z"));
        assertThat(accountStatus(person.userId())).isEqualTo("ANONYMIZED");
        for (Map<String, Object> row : jdbc.sql("select * from pnl_snapshot where user_id = :u")
                .param("u", person.userId())
                .query()
                .listOfRows()) {
            assertThat(row.keySet())
                    .containsExactlyInAnyOrder(
                            "tenant_id",
                            "user_id",
                            "hour_start",
                            "mode",
                            "status",
                            "amount",
                            "unknown_reason",
                            "recorded_at");
            assertThat(row.values().toString()).doesNotContain(deletion.wallet());
        }
    }

    private void runPassAt(Instant at) {
        clock.set(at);
        // The lock lasts at least 30 s of the database clock: free it for each pass of the test (never delete the row).
        jdbc.sql("update shedlock set lock_until = now() - interval '1 second' where name = :n")
                .param("n", PaperPnlHistoryPass.LOCK_NAME)
                .update();
        pass.run(at);
    }

    private List<PnlSnapshot> snapshots(Principal person) {
        return store.range(
                person.tenantId(), person.userId(), BEFORE.minus(Duration.ofDays(1)), AFTER.plus(Duration.ofDays(1)));
    }
}
