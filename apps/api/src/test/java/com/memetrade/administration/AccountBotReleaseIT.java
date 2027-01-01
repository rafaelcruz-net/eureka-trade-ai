package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.memetrade.administration.application.ChangeAccountBlock;
import com.memetrade.administration.application.ChangeAccountBlock.Outcome;
import com.memetrade.administration.domain.ActionReasonStorageException;
import com.memetrade.administration.domain.ActionReasonStore;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.bots.api.AccountBotRelease;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.AccountStanding;
import com.memetrade.identity.api.AccountStandings;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.idempotency.IdempotencyStore;
import com.memetrade.identity.domain.standing.AccountBlockStore;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.testsupport.HeldAccount;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestStandings;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261229-cadastro-usuario U7, Step 5, written before the code (BR2.1 to BR2.5; NFR7.4, NFR8.1, NFR8.3, NFR10.2; RD-2):
 * an administrator takes the block away and every bot that ran waits for the person, on PostgreSQL. What happens at the
 * same time in the worker is in {@code AccountBlockedCycleIT}.
 */
class AccountBotReleaseIT extends AbstractPostgresIT {

    private static final String REASON = "Motivo sintetico do desbloqueio 5521";

    @MockitoSpyBean
    private AccountBlockStore store;

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @MockitoSpyBean
    private IdempotencyStore keys;

    @MockitoSpyBean
    private ActionReasonStore reasons;

    @Autowired
    private ChangeAccountBlock changes;

    @Autowired
    private AccountBlocks blocks;

    @Autowired
    private AccountBotRelease bots;

    @Autowired
    private AccountStandings standings;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Principal admin;
    private TestAccounts.Seeded person;
    private final List<UUID> created = new ArrayList<>();

    @BeforeEach
    void anAdministratorAndABlockedPerson() {
        TestAccounts.Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :u")
                .param("u", account.userId())
                .update();
        admin = new Principal(account.tenantId(), account.userId(), Role.ADMIN);
        person = blockedPerson();
    }

    @AfterEach
    void restore() {
        reset(store, audit, keys, reasons);
        TestStandings.noBlocks(jdbc);
        // The thousands of bots of the timing would slow every other test that reaches all the bots, like the kill
        // switch.
        jdbc.sql("delete from bot where bot_id = any(:bots)")
                .param("bots", created.toArray(UUID[]::new))
                .update();
    }

    /** BR2.1: the registration says what the account is once the block leaves. */
    @Test
    void theAccountReturnsToWhatItsRegistrationSays() {
        TestAccounts.Seeded pending = blockedPerson();
        TestStandings.makePending(jdbc, pending.userId());
        TestAccounts.Seeded refused = blockedPerson();
        TestStandings.makeRefused(jdbc, refused.tenantId(), refused.userId());

        for (TestAccounts.Seeded one : List.of(person, pending, refused)) {
            assertThat(standing(one)).isEqualTo(AccountStanding.BLOCKED);
            assertThat(unblock(one.userId(), UUID.randomUUID())).isEqualTo(new Outcome.Changed());
        }

        assertThat(standing(person)).isEqualTo(AccountStanding.ACTIVE);
        assertThat(standing(pending).state()).isEqualTo(AccountStanding.State.REGISTRATION_PENDING);
        assertThat(standing(refused).state()).isEqualTo(AccountStanding.State.REGISTRATION_REFUSED);
    }

    /** BR2.2: the block goes, the written reason and the event stay, and the answer is empty. */
    @Test
    void theReasonIsKeptOutsideTheTrailAndTheOneOfTheBlockGoes() {
        UUID key = UUID.randomUUID();

        unblock(person.userId(), key);

        assertThat(blocksOf(person)).isZero();
        assertThat(reasonsOf(person))
                .containsExactly("ACCOUNT_UNBLOCKED|" + REASON + "|" + person.tenantId() + "|" + admin.userId() + "|"
                        + clock.instant());
        List<String> events = eventsOf("user:" + person.userId());
        assertThat(events).hasSize(1);
        assertThat(events.getFirst())
                .contains("ACCOUNT_UNBLOCKED", admin.userId().toString())
                .doesNotContain(REASON, TestStandings.BLOCK_REASON);
        assertThat(answersOf(key)).containsExactly("204:");
    }

    /** BR2.4, NFR10.2: each state, with and without other reasons, in the two markets; nobody else's bot changes. */
    @Test
    void everyBotThatRanIsPausedAndTheOthersStayAsTheyWere() {
        Map<UUID, String> expected = new LinkedHashMap<>();
        List<UUID> changed = new ArrayList<>();
        for (String market : List.of("PAPER", "REAL")) {
            UUID active = bot(person, market, "ACTIVE", "");
            UUID paused = bot(person, market, "PAUSED", "PERSON,DAILY_LOSS,SYSTEM");
            expected.put(active, "PAUSED:ADMIN_RELEASED");
            expected.put(paused, "PAUSED:PERSON,DAILY_LOSS,SYSTEM,ADMIN_RELEASED");
            changed.addAll(List.of(active, paused));
            expected.put(bot(person, market, "PAUSED", "PERSON,ADMIN_RELEASED"), "PAUSED:PERSON,ADMIN_RELEASED");
            for (String state : List.of("DRAFT", "VALIDATED", "CLOSING_PENDING", "STOPPED")) {
                expected.put(bot(person, market, state, ""), state + ":");
            }
        }
        TestAccounts.Seeded other = blockedPerson();
        UUID ofTheOther = bot(other, "PAPER", "ACTIVE", "");

        unblock(person.userId(), UUID.randomUUID());

        assertThat(botsOf(person)).isEqualTo(new TreeMap<>(expected));
        assertThat(botsOf(other)).containsExactly(Map.entry(ofTheOther, "ACTIVE:"));
        for (UUID botId : expected.keySet()) {
            List<String> events = eventsOf("bot:" + botId);
            assertThat(events).hasSize(changed.contains(botId) ? 1 : 0).allSatisfy(event -> assertThat(event)
                    .contains("BOT_PAUSED", "ADMIN_RELEASED", "SYSTEM")
                    .doesNotContain(REASON));
        }
    }

    /** BR2.2: without the owner row there is nothing to lock nor to pause. */
    @Test
    void aPersonWhoNeverCreatedABotIsUnblocked() {
        assertThat(unblock(person.userId(), UUID.randomUUID())).isEqualTo(new Outcome.Changed());
        assertThat(botsOf(person)).isEmpty();
        assertThat(standing(person)).isEqualTo(AccountStanding.ACTIVE);
    }

    /** BR2.3: nothing to take away, nothing written, and the bots go on. */
    @Test
    void anAccountThatIsNotBlockedChangesNothing() {
        TestStandings.unblock(jdbc, person.userId());
        UUID running = bot(person, "PAPER", "ACTIVE", "");
        UUID key = UUID.randomUUID();

        assertThat(unblock(person.userId(), key)).isEqualTo(new Outcome.NothingChanged());

        assertThat(botsOf(person)).containsExactly(Map.entry(running, "ACTIVE:"));
        assertThat(reasonsOf(person)).isEmpty();
        assertThat(eventsOf("user:" + person.userId())).isEmpty();
        assertThat(answersOf(key)).containsExactly("204:");
    }

    /** BR2.3: an administrator is not in the list of who can be unblocked; nobody tells which of the two it was. */
    @Test
    void anAdministratorOrNobodyIsNotFoundAndAWrongReasonIsTold() {
        UUID key = UUID.randomUUID();
        for (UUID target : List.of(admin.userId(), UUID.randomUUID())) {
            assertThat(unblock(target, key)).isEqualTo(new Outcome.NotFound());
        }
        assertThat(changes.unblock(command(person.userId(), " ", key))).isInstanceOf(Outcome.WrongReason.class);
        assertThat(answersOf(key)).isEmpty();
        assertThat(blocksOf(person)).isOne();
    }

    /** NFR8.1: a failure of any write keeps the block and the bots as they were, with the key free. */
    @Test
    void aFailureOfAnyWriteKeepsTheBlockAndTheBots() {
        for (int i = 0; i < 3; i++) {
            bot(person, "PAPER", "ACTIVE", "");
        }
        Map<UUID, String> before = botsOf(person);
        IllegalStateException injected = new IllegalStateException("injected");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(target(keys)).tryClaim(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(store)).erase(any(), any()),
                () -> doThrow(injected)
                        .when(target(audit))
                        .publish(argThat(
                                event -> event != null && event.action().equals(AuditActions.ACCOUNT_UNBLOCKED))),
                // Of the last bot, with the others already written.
                () -> doThrow(injected)
                        .when(target(audit))
                        .publish(argThat(event -> event != null
                                && event.targetRef()
                                        .equals("bot:"
                                                + before.keySet().stream()
                                                        .reduce((a, b) -> b)
                                                        .orElseThrow()))),
                () -> doThrow(injected).when(target(reasons)).record(any()),
                () -> doThrow(injected).when(target(keys)).complete(any(), any(), anyInt(), any(), any()));
        UUID key = UUID.randomUUID();
        for (int i = 0; i < failures.size(); i++) {
            failures.get(i).run();

            assertThatThrownBy(() -> unblock(person.userId(), key))
                    .as("write %d", i)
                    .isSameAs(injected);

            reset(store, audit, keys, reasons);
            assertStillBlocked(before, key);
        }
        assertThat(unblock(person.userId(), key)).isEqualTo(new Outcome.Changed());
    }

    /** SD-5: the message of the database, with the whole row, never leaves the module. */
    @Test
    void aFailureOfTheDatabaseNeverCarriesTheReason() {
        connect(OWNER)
                .sql("alter table admin_action_reason add constraint synthetic_ck check (reason <> '" + REASON
                        + "') not valid")
                .update();
        try {
            assertThatThrownBy(() -> unblock(person.userId(), UUID.randomUUID()))
                    .isInstanceOf(ActionReasonStorageException.class)
                    .hasMessageNotContaining(REASON)
                    .hasNoCause();
        } finally {
            connect(OWNER)
                    .sql("alter table admin_action_reason drop constraint synthetic_ck")
                    .update();
        }
        assertThat(standing(person)).isEqualTo(AccountStanding.BLOCKED);
    }

    /** NFR8.6: the account, the owner row and a bot: each wait that is too long undoes everything by the same code. */
    @Test
    void aLongWaitForAnyOfTheThreeLocksIsALockTimeout() {
        UUID botId = bot(person, "PAPER", "ACTIVE", "");
        Map<UUID, String> before = botsOf(person);
        UUID key = UUID.randomUUID();
        Map<String, UUID> locks = new LinkedHashMap<>();
        locks.put("select 1 from app_user where user_id = :id for no key update", person.userId());
        locks.put("select 1 from bot_owner where owner_user_id = :id for update", person.userId());
        locks.put("select 1 from bot where bot_id = :id for update", botId);
        locks.forEach((lock, id) -> {
            try (HeldAccount held = HeldAccount.nothingYet(transactionManager, jdbc)) {
                held.run(() ->
                        jdbc.sql(lock).param("id", id).query(Integer.class).single());

                assertThatThrownBy(() -> unblock(person.userId(), key))
                        .as(lock)
                        .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                                .isEqualTo(ErrorCode.LOCK_TIMEOUT))
                        .hasNoCause();
            }
            assertStillBlocked(before, key);
        });
        assertThat(unblock(person.userId(), key)).isEqualTo(new Outcome.Changed());
    }

    /** BR2.2: a repetition after another block answers the same and takes nothing away. */
    @Test
    void theSameKeyAfterAnotherBlockChangesNothing() {
        UUID key = UUID.randomUUID();
        unblock(person.userId(), key);
        TestStandings.block(jdbc, person.tenantId(), person.userId());
        UUID running = bot(person, "PAPER", "ACTIVE", "");

        assertThat(unblock(person.userId(), key)).isEqualTo(new Outcome.NothingChanged());

        assertThat(standing(person)).isEqualTo(AccountStanding.BLOCKED);
        assertThat(botsOf(person)).containsExactly(Map.entry(running, "ACTIVE:"));
        assertThat(reasonsOf(person)).hasSize(1);
    }

    @Test
    void ofTwoUnblocksAtTheSameTimeOneIsWritten() {
        UUID botId = bot(person, "PAPER", "ACTIVE", "");

        List<Concurrently.Outcome<Outcome>> outcomes = Concurrently.run(
                () -> unblock(person.userId(), UUID.randomUUID()), () -> unblock(person.userId(), UUID.randomUUID()));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(outcomes.stream().map(Concurrently.Outcome::value))
                .containsExactlyInAnyOrder(new Outcome.Changed(), new Outcome.NothingChanged());
        assertThat(eventsOf("bot:" + botId)).hasSize(1);
        assertThat(reasonsOf(person)).hasSize(1);
    }

    /** C10: it is never done by itself. */
    @Test
    void thePauseNeedsTheTransactionOfTheUnblock() {
        assertThatThrownBy(() -> bots.pauseForRelease(person.tenantId(), person.userId()))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    /** NFR7.4: after the warm-up and by the best of three rounds of 20. */
    @Test
    void anUnblockWithFiftyBotsStaysUnderASecond() {
        List<Double> rounds = new ArrayList<>();
        for (int round = 0; round < 4; round++) {
            List<Double> millis = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                TestAccounts.Seeded one = blockedPerson();
                for (int b = 0; b < 50; b++) {
                    bot(one, b % 2 == 0 ? "PAPER" : "REAL", "ACTIVE", "");
                }
                long started = System.nanoTime();
                assertThat(unblock(one.userId(), UUID.randomUUID())).isEqualTo(new Outcome.Changed());
                millis.add((System.nanoTime() - started) / 1_000_000.0);
            }
            millis.sort(null);
            if (round > 0) {
                rounds.add(millis.get((int) Math.ceil(millis.size() * 0.95) - 1));
            }
        }
        assertThat(rounds.stream().mapToDouble(Double::doubleValue).min().orElseThrow())
                .as("p95 in ms of each round: %s", rounds)
                .isLessThanOrEqualTo(1000.0);
    }

    // ----- helpers -----

    private Outcome unblock(UUID who, UUID key) {
        return changes.unblock(command(who, REASON, key));
    }

    private ChangeAccountBlock.Command command(UUID who, String reason, UUID key) {
        byte[] body = ("{\"userId\":\"" + who + "\",\"reason\":\"" + reason + "\"}").getBytes(StandardCharsets.UTF_8);
        return new ChangeAccountBlock.Command(
                admin, who, reason, new IdempotencyKey(key), blocks.digestOf(body), "corr");
    }

    private TestAccounts.Seeded blockedPerson() {
        TestAccounts.Seeded seeded = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        TestStandings.block(jdbc, seeded.tenantId(), seeded.userId());
        return seeded;
    }

    /** A bot straight in the state asked for, which the commands would not reach for every one of them. */
    private UUID bot(TestAccounts.Seeded owner, String market, String state, String pauseReasons) {
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", owner.tenantId())
                .param("u", owner.userId())
                .update();
        UUID botId = UUID.randomUUID();
        created.add(botId);
        jdbc.sql("insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, market,"
                        + " state, pause_reasons, created_at, updated_at) select :bot, :t, :u, 'Bot de teste',"
                        + " template_id, 'v1', :market, :state, :reasons, now(), now() from strategy_template limit 1")
                .param("bot", botId)
                .param("t", owner.tenantId())
                .param("u", owner.userId())
                .param("market", market)
                .param("state", state)
                .param("reasons", pauseReasons)
                .update();
        return botId;
    }

    private TreeMap<UUID, String> botsOf(TestAccounts.Seeded owner) {
        TreeMap<UUID, String> found = new TreeMap<>();
        jdbc.sql("select bot_id, state || ':' || pause_reasons as status from bot where owner_user_id = :u")
                .param("u", owner.userId())
                .query(rs -> {
                    found.put(rs.getObject("bot_id", UUID.class), rs.getString("status"));
                });
        return found;
    }

    private void assertStillBlocked(Map<UUID, String> bots, UUID key) {
        assertThat(blocksOf(person)).isOne();
        assertThat(botsOf(person)).isEqualTo(bots);
        assertThat(reasonsOf(person)).isEmpty();
        assertThat(eventsOf("user:" + person.userId())).isEmpty();
        for (UUID botId : bots.keySet()) {
            assertThat(eventsOf("bot:" + botId)).isEmpty();
        }
        assertThat(answersOf(key)).isEmpty();
    }

    private AccountStanding standing(TestAccounts.Seeded who) {
        return standings.standing(who.tenantId(), who.userId());
    }

    private long blocksOf(TestAccounts.Seeded who) {
        return jdbc.sql("select count(*) from account_block where user_id = :u")
                .param("u", who.userId())
                .query(Long.class)
                .single();
    }

    private List<String> reasonsOf(TestAccounts.Seeded who) {
        return jdbc.sql("select action, reason, tenant_id, admin_id, created_at from admin_action_reason"
                        + " where user_id = :u")
                .param("u", who.userId())
                .query((rs, row) -> String.join(
                        "|",
                        rs.getString("action"),
                        rs.getString("reason"),
                        rs.getString("tenant_id"),
                        rs.getString("admin_id"),
                        rs.getTimestamp("created_at").toInstant().toString()))
                .list();
    }

    private List<String> eventsOf(String targetRef) {
        return jdbc.sql("select payload::text from audit_outbox where payload->>'targetRef' = :target")
                .param("target", targetRef)
                .query(String.class)
                .list();
    }

    private List<String> answersOf(UUID key) {
        return jdbc.sql("select response_status || ':' || coalesce(response_body::text, '') from idempotency_record"
                        + " where idempotency_key = :key")
                .param("key", key)
                .query(String.class)
                .list();
    }

    private static <T> T target(T spy) {
        return AopTestUtils.getUltimateTargetObject(spy);
    }
}
