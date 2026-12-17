package com.memetrade.ledger.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LastOrderRead;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.pnl.PnlViewsRows;
import com.memetrade.testsupport.AbstractU7IT;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261216-web-canvas-fidelity U2, Step 4 (test after the layer; BR2.1 to BR2.3; NFR8.4, NFR8.7, NFR8.12): the batch read
 * of the last PAPER execution of the bots of a page, on the real PostgreSQL with the application login. Known results,
 * a bot that never executed is absent, a bot of another person never comes back, and the statement timeout (57014)
 * becomes {@code Unavailable} while the transaction of the caller goes on with the default timeout.
 */
class LastPaperExecutionByBotIT extends AbstractU7IT {

    private static final Instant T0 = Instant.parse("2026-12-10T09:00:00Z");

    @Autowired
    private LedgerReadModel readModel;

    @Test
    void theLastExecutionOfEachBotIsItsNewestFillAndABotWithoutFillIsAbsent() {
        Principal person = newPerson();
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID twoFills = rows.paperBot(person.tenantId(), person.userId(), "A", PnlViewsRows.STRATEGY);
        UUID oneFill = rows.paperBot(person.tenantId(), person.userId(), "B", PnlViewsRows.STRATEGY);
        UUID never = rows.paperBot(person.tenantId(), person.userId(), "C", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), twoFills, T0, "1.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), twoFills, T0.plusSeconds(3_600), "2.000000", "0.010000");
        rows.paperFill(person.tenantId(), person.userId(), oneFill, T0.plusSeconds(60), "0.500000", "0.010000");

        LastOrderRead read =
                readModel.lastPaperExecutionByBot(person.tenantId(), person.userId(), Set.of(twoFills, oneFill, never));

        assertThat(read)
                .isEqualTo(new LastOrderRead.Available(
                        Map.of(twoFills, T0.plusSeconds(3_600), oneFill, T0.plusSeconds(60))));
    }

    @Test
    void aBotOfAnotherPersonNeverComesBackEvenWhenItsIdIsAsked() {
        Principal person = newPerson();
        Principal other = newPerson();
        Principal sameTenant = samePersonTenant(person);
        PnlViewsRows rows = new PnlViewsRows(jdbc);
        UUID own = rows.paperBot(person.tenantId(), person.userId(), "A", PnlViewsRows.STRATEGY);
        UUID theirs = rows.paperBot(other.tenantId(), other.userId(), "B", PnlViewsRows.STRATEGY);
        UUID neighbour = rows.paperBot(sameTenant.tenantId(), sameTenant.userId(), "C", PnlViewsRows.STRATEGY);
        rows.paperFill(person.tenantId(), person.userId(), own, T0, "1.000000", "0.010000");
        rows.paperFill(other.tenantId(), other.userId(), theirs, T0, "1.000000", "0.010000");
        rows.paperFill(sameTenant.tenantId(), sameTenant.userId(), neighbour, T0, "1.000000", "0.010000");

        LastOrderRead read =
                readModel.lastPaperExecutionByBot(person.tenantId(), person.userId(), Set.of(own, theirs, neighbour));

        assertThat(read).isEqualTo(new LastOrderRead.Available(Map.of(own, T0)));
    }

    @Test
    void anEmptyPageReadsNothing() {
        Principal person = newPerson();

        assertThat(readModel.lastPaperExecutionByBot(person.tenantId(), person.userId(), Set.of()))
                .isEqualTo(new LastOrderRead.Available(Map.of()));
    }

    @Test
    void theTimeoutBecomesUnavailableAndTheNextReadOfTheSameTransactionHasTheDefaultTimeout() throws Exception {
        Principal person = newPerson();
        UUID bot = new PnlViewsRows(jdbc).paperBot(person.tenantId(), person.userId(), "A", PnlViewsRows.STRATEGY);

        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table fill in access exclusive mode");
            }

            Object[] seen = transactions.execute(status -> {
                String before =
                        jdbc.sql("show statement_timeout").query(String.class).single();
                LastOrderRead read = readModel.lastPaperExecutionByBot(person.tenantId(), person.userId(), Set.of(bot));
                String after =
                        jdbc.sql("show statement_timeout").query(String.class).single();
                long tenants = jdbc.sql("select count(*) from tenant where tenant_id = :t")
                        .param("t", person.tenantId())
                        .query(Long.class)
                        .single();
                return new Object[] {read, before, after, tenants};
            });

            blocker.rollback();
            assertThat(seen[0]).isEqualTo(new LastOrderRead.Unavailable("TIMEOUT"));
            assertThat(seen[2]).as("the default timeout is back").isEqualTo(seen[1]);
            assertThat(seen[3]).as("the transaction of the caller goes on").isEqualTo(1L);
        }

        assertThat(readModel.lastPaperExecutionByBot(person.tenantId(), person.userId(), Set.of(bot)))
                .as("once the lock is gone the read answers again")
                .isEqualTo(new LastOrderRead.Available(Map.of()));
    }
}
