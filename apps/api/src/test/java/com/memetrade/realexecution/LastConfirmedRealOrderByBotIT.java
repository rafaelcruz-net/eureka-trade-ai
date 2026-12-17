package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.realexecution.api.CancelScope;
import com.memetrade.realexecution.api.LastOrderRead;
import com.memetrade.realexecution.api.RealExecutionPort;
import com.memetrade.realexecution.api.RealFailureCode;
import com.memetrade.realexecution.api.RealOrderState;
import com.memetrade.realexecution.infra.JdbcRealExecutionStore;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.U5AdminRows;
import com.memetrade.testsupport.U5AdminRows.Guest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261216-web-canvas-fidelity U2, Step 4 (test after the layer; BR2.1 to BR2.3; NFR8.4, NFR8.6, NFR8.7, NFR8.12): the
 * batch read of the last CONFIRMED order of the REAL bots of a page, on the real PostgreSQL with the application login.
 * Only CONFIRMED counts (never a pending, ambiguous, failed or cancelled order), a bot of another person never comes
 * back, the statement timeout becomes {@code Unavailable}, and the {@code updated_at} of a confirmed order (the instant
 * the read shows) is never changed by the write paths that come after the confirmation.
 */
class LastConfirmedRealOrderByBotIT extends AbstractPostgresIT {

    private static final Instant T0 = Instant.parse("2026-12-10T09:00:00Z");

    @Autowired
    private RealExecutionPort port;

    @Autowired
    private JdbcRealExecutionStore store;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private U5AdminRows rows;

    @BeforeEach
    void rows() {
        rows = new U5AdminRows(jdbc);
    }

    @Test
    void onlyTheNewestConfirmedOrderOfEachBotCounts() {
        Guest person = rows.guest(T0.minus(Duration.ofDays(3)));
        UUID confirmedTwice = realBot(person);
        UUID onlySent = realBot(person);
        UUID onlyAmbiguous = realBot(person);
        UUID confirmedThenFailed = realBot(person);
        UUID never = realBot(person);
        order(person, confirmedTwice, "CONFIRMED", T0);
        order(person, confirmedTwice, "CONFIRMED", T0.plusSeconds(600));
        order(person, confirmedTwice, "PROPOSED", T0.plusSeconds(700));
        order(person, onlySent, "SENT", T0.plusSeconds(900));
        order(person, onlyAmbiguous, "AMBIGUOUS", T0.plusSeconds(901));
        order(person, confirmedThenFailed, "CONFIRMED", T0.plusSeconds(60));
        order(person, confirmedThenFailed, "FAILED", T0.plusSeconds(1_200));
        order(person, confirmedThenFailed, "CANCELLED", T0.plusSeconds(1_300));

        LastOrderRead read = port.lastConfirmedRealOrderByBot(
                person.tenantId(),
                person.userId(),
                Set.of(confirmedTwice, onlySent, onlyAmbiguous, confirmedThenFailed, never));

        assertThat(read)
                .isEqualTo(new LastOrderRead.Available(
                        Map.of(confirmedTwice, T0.plusSeconds(600), confirmedThenFailed, T0.plusSeconds(60))));
    }

    @Test
    void aBotOfAnotherPersonNeverComesBackEvenWhenItsIdIsAsked() {
        Guest person = rows.guest(T0.minus(Duration.ofDays(3)));
        Guest other = rows.guest(T0.minus(Duration.ofDays(3)));
        UUID own = realBot(person);
        UUID theirs = realBot(other);
        order(person, own, "CONFIRMED", T0);
        order(other, theirs, "CONFIRMED", T0.plusSeconds(5));

        assertThat(port.lastConfirmedRealOrderByBot(person.tenantId(), person.userId(), Set.of(own, theirs)))
                .isEqualTo(new LastOrderRead.Available(Map.of(own, T0)));
        assertThat(port.lastConfirmedRealOrderByBot(person.tenantId(), other.userId(), Set.of(own, theirs)))
                .as("the person of another tenant with the tenant of the caller")
                .isEqualTo(new LastOrderRead.Available(Map.of()));
    }

    @Test
    void theTimeoutBecomesUnavailableAndTheNextReadOfTheSameTransactionHasTheDefaultTimeout() throws Exception {
        Guest person = rows.guest(T0.minus(Duration.ofDays(3)));
        UUID bot = realBot(person);
        order(person, bot, "CONFIRMED", T0);

        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table real_order in access exclusive mode");
            }

            Object[] seen = new TransactionTemplate(transactionManager).execute(status -> {
                String before =
                        jdbc.sql("show statement_timeout").query(String.class).single();
                LastOrderRead read = port.lastConfirmedRealOrderByBot(person.tenantId(), person.userId(), Set.of(bot));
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

        assertThat(port.lastConfirmedRealOrderByBot(person.tenantId(), person.userId(), Set.of(bot)))
                .isEqualTo(new LastOrderRead.Available(Map.of(bot, T0)));
    }

    /**
     * NFR8.6: the read shows the {@code updated_at} of the confirmed order; no write path that comes after the
     * confirmation changes it: the compare-and-set of every transition (always on a non-final expected state), the
     * cancellations of the person (the unsent orders and the recheck before the send), the claim of the signing
     * session, and the lease of the worker. The deadline job of the sessions only touches QUOTED orders.
     */
    @Test
    void noWriteAfterTheConfirmationChangesTheUpdatedAtOfTheOrder() {
        Guest person = rows.guest(T0.minus(Duration.ofDays(3)));
        UUID bot = realBot(person);
        UUID confirmed = order(person, bot, "CONFIRMED", T0);
        Instant later = T0.plus(Duration.ofHours(2));

        for (RealOrderState expected : RealOrderState.values()) {
            if (expected.isFinal()) {
                continue;
            }
            store.update(
                    confirmed,
                    expected,
                    Optional.empty(),
                    Map.of("state", RealOrderState.FAILED.name(), "failure_code", "CHAIN_REJECTED"),
                    Duration.ofSeconds(10),
                    later);
        }
        CancelScope scope = CancelScope.user(person.tenantId(), person.userId());
        store.cancel(
                scope,
                com.memetrade.realexecution.domain.RealOrderStateMachine.RECHECK_CANCELLABLE,
                RealFailureCode.KILL_SWITCH,
                later);
        port.cancelUnsent(scope, RealFailureCode.KILL_SWITCH);
        store.claimSession(confirmed, later, "assinatura-de-teste");
        EnumSet<RealOrderState> inProgress = EnumSet.allOf(RealOrderState.class);
        inProgress.removeIf(RealOrderState::isFinal);
        store.claim(inProgress, "bot_id = '" + bot + "'", "lease-u2", Duration.ofSeconds(10), 9);
        store.releaseLease(confirmed, "lease-u2");
        // The guard of the migration 0019 refuses any other change of a final order (only updated_at and the redaction
        // of the messages pass it); no code path writes a final order, as the calls above show.
        assertThatThrownBy(() -> jdbc.sql("update real_order set state = 'FAILED', failure_code = 'CHAIN_REJECTED'"
                                + " where real_order_id = :id")
                        .param("id", confirmed)
                        .update())
                .hasStackTraceContaining("a final order never changes");

        assertThat(jdbc.sql("select state, updated_at from real_order where real_order_id = :id")
                        .param("id", confirmed)
                        .query((rs, row) -> rs.getString("state") + "@"
                                + rs.getTimestamp("updated_at").toInstant())
                        .single())
                .isEqualTo("CONFIRMED@" + T0);
        assertThat(port.lastConfirmedRealOrderByBot(person.tenantId(), person.userId(), Set.of(bot)))
                .isEqualTo(new LastOrderRead.Available(Map.of(bot, T0)));
    }

    private UUID realBot(Guest person) {
        return rows.bot(person, "REAL", "DISCOVERY", "ACTIVE", T0.minus(Duration.ofDays(2)));
    }

    /** One BOT order of {@code bot} in {@code state} whose last update (and creation) is {@code at}. */
    private UUID order(Guest person, UUID bot, String state, Instant at) {
        UUID id = UUID.randomUUID();
        boolean withSignature = !"PROPOSED".equals(state) && !"QUOTED".equals(state) && !"CANCELLED".equals(state);
        jdbc.sql("""
                        insert into real_order (real_order_id, tenant_id, user_id, bot_id, origin, idempotency_key,
                          side, mint, input_lamports, operation_mode, signing_mode, max_slippage_bps, reason, state,
                          failure_code, tx_signature, created_at, updated_at)
                        values (:id, :t, :u, :b, 'BOT', :key, 'BUY', :mint, 1000, 'AUTO_FULL', 'AUTO_FULL', 100,
                          'teste', :state, :code, :sig, :at, :at)""")
                .param("id", id)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("b", bot)
                .param("key", "u2-last:" + id)
                .param("mint", SyntheticIds.mint())
                .param("state", state)
                .param("code", "FAILED".equals(state) || "CANCELLED".equals(state) ? "CHAIN_REJECTED" : null)
                .param("sig", withSignature ? SyntheticIds.signature() : null)
                .param("at", Timestamp.from(at))
                .update();
        return id;
    }
}
