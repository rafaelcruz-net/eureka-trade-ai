package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.administration.application.ChangeAccountBlock;
import com.memetrade.administration.application.ChangeAccountBlock.Outcome;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.identity.api.AccountBlocks;
import com.memetrade.identity.api.AccountBlocksUnavailable;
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
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestCpfs;
import com.memetrade.testsupport.TestStandings;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261229-cadastro-usuario U7, Step 4, written before the code (BR1.1 to BR1.6; NFR2.3, NFR4.1, NFR4.4, NFR4.6, NFR4.7,
 * NFR7.3, NFR8.1, NFR8.5, NFR8.6, NFR8.9, NFR10.1; RD-1): an administrator blocks an account, on PostgreSQL.
 */
class AccountBlockIT extends AbstractPostgresIT {

    private static final String REASON = "Motivo sintetico do bloqueio 7413";

    @MockitoSpyBean
    private AccountBlockStore store;

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @MockitoSpyBean
    private IdempotencyStore keys;

    @Autowired
    private ChangeAccountBlock changes;

    @Autowired
    private AccountBlocks blocks;

    @Autowired
    private AccountStandings standings;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Principal admin;
    private TestAccounts.Seeded person;

    @BeforeEach
    void anAdministratorAndAPerson() {
        admin = administrator();
        person = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
    }

    @AfterEach
    void restore() {
        reset(store, audit, keys);
        TestStandings.noBlocks(jdbc);
    }

    @Test
    void aBlockIsWrittenWithTheEventAndTheEmptyAnswerAndCountsAtOnce() throws Exception {
        UUID key = UUID.randomUUID();

        assertThat(block(person.userId(), "  " + REASON + " ", key)).isEqualTo(new Outcome.Changed());

        assertThat(blockOf(person))
                .containsExactly(person.tenantId() + "|" + REASON + "|" + admin.userId() + "|" + clock.instant());
        assertThat(standing(person)).isEqualTo(AccountStanding.BLOCKED);
        assertThat(events(person)).hasSize(1);
        JsonNode event = json.readTree(events(person).getFirst());
        assertThat(event.get("actor").asText()).isEqualTo(admin.userId().toString());
        assertThat(event.get("targetRef").asText()).isEqualTo("user:" + person.userId());
        assertThat(event.get("details").size()).isZero();
        assertThat(event.toString()).doesNotContain(REASON);
        assertThat(answersOf(key)).containsExactly("204:");
        assertThat(unblockReasons(person))
                .as("the reason of a block lives with it only")
                .isZero();
    }

    /** NFR8.1: a failure of any write leaves everything as it was, with the key free. */
    @Test
    void aFailureOfAnyWriteUndoesEverything() {
        IllegalStateException injected = new IllegalStateException("injected");
        List<Runnable> failures = List.of(
                () -> doThrow(injected).when(target(keys)).tryClaim(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(store)).insert(any(), any(), any(), any(), any()),
                () -> doThrow(injected).when(target(audit)).publish(argThat(event -> event != null)),
                () -> doThrow(injected).when(target(keys)).complete(any(), any(), anyInt(), any(), any()));
        UUID key = UUID.randomUUID();
        for (int i = 0; i < failures.size(); i++) {
            failures.get(i).run();

            assertThatThrownBy(() -> block(person.userId(), REASON, key))
                    .as("write %d", i)
                    .isSameAs(injected);

            reset(store, audit, keys);
            assertNothingWritten(person, key);
        }
        assertThat(block(person.userId(), REASON, key)).isEqualTo(new Outcome.Changed());
    }

    /** SD-5: PostgreSQL puts the whole row in the message of a constraint; the reason never follows it. */
    @Test
    void aFailureOfTheDatabaseNeverCarriesTheReason() {
        connect(OWNER)
                .sql("alter table account_block add constraint synthetic_ck check (reason <> '" + REASON
                        + "') not valid")
                .update();
        try {
            assertThatThrownBy(() -> block(person.userId(), REASON, UUID.randomUUID()))
                    .isInstanceOf(AccountBlocksUnavailable.class)
                    .hasMessage("The storage of the blocks failed (SQLState 23514)")
                    .hasNoCause()
                    .satisfies(failure -> assertThat(failure.getSuppressed()).isEmpty());
        } finally {
            connect(OWNER)
                    .sql("alter table account_block drop constraint synthetic_ck")
                    .update();
        }
        assertThat(standing(person)).isEqualTo(AccountStanding.ACTIVE);
    }

    /** BR1.4: the first reason, who and when stay; the answer is the same and nothing is audited. */
    @Test
    void blockingAgainChangesNothing() {
        block(person.userId(), REASON, UUID.randomUUID());
        List<String> first = blockOf(person);
        clock.advance(Duration.ofHours(1));
        admin = administrator();
        UUID key = UUID.randomUUID();

        assertThat(block(person.userId(), "Outro motivo", key)).isEqualTo(new Outcome.NothingChanged());

        assertThat(blockOf(person)).isEqualTo(first);
        assertThat(events(person)).hasSize(1);
        assertThat(answersOf(key)).containsExactly("204:");
    }

    /** BR1.2: no administrator is blocked, not even by oneself, and the refusal frees the key. */
    @Test
    void anAdministratorIsNeverBlocked() {
        UUID key = UUID.randomUUID();
        for (UUID target : List.of(admin.userId(), administrator().userId())) {
            assertThat(block(target, REASON, key)).isEqualTo(new Outcome.AdministratorAccount());
        }
        assertThat(answersOf(key)).isEmpty();
        assertThat(count("account_block")).isZero();
        assertThat(OutboxEvents.count(jdbc, AuditActions.ACCOUNT_BLOCKED, "user:" + admin.userId()))
                .isZero();
    }

    /** BR1.2: nobody, a deleted guest and a deleted administrator are the same answer. */
    @Test
    void anAccountThatDoesNotExistOrWasDeletedIsNotFound() {
        TestAccounts.Seeded deleted = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
        TestAccounts.setUserStatus(jdbc, deleted.userId(), "ANONYMIZED");
        Principal formerAdmin = administrator();
        TestAccounts.setUserStatus(jdbc, formerAdmin.userId(), "DISABLED");
        UUID key = UUID.randomUUID();

        for (UUID target : List.of(UUID.randomUUID(), deleted.userId(), formerAdmin.userId())) {
            assertThat(block(target, REASON, key)).isEqualTo(new Outcome.NotFound());
        }
        assertThat(answersOf(key)).isEmpty();
        assertThat(count("account_block")).isZero();
    }

    /** NFR4.1: the interface itself refuses, before it reads or writes anything. */
    @Test
    void anotherRoleIsRefusedByTheInterfaceItself() {
        Principal guest = new Principal(person.tenantId(), person.userId(), Role.BETA_USER);
        for (Principal other : new Principal[] {guest, null}) {
            for (Runnable call : List.<Runnable>of(
                    () -> inATransaction(() -> blocks.block(person.userId(), REASON, other, "corr")),
                    () -> inATransaction(() -> blocks.unblock(person.userId(), other, "corr")),
                    // Refused before it looks for the account.
                    () -> inATransaction(() -> blocks.block(UUID.randomUUID(), REASON, other, "corr")))) {
                assertThatThrownBy(call::run)
                        .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                                .isEqualTo(ErrorCode.FORBIDDEN_ROLE));
            }
        }
        assertThat(blockOf(person)).isEmpty();
        assertThat(events(person)).isEmpty();
    }

    /** BR1.3, NFR4.7: checked before the account is looked for, and told without a part of the text. */
    @Test
    void aReasonIsRequiredAndNeverHasACpf() {
        UUID key = UUID.randomUUID();
        String withCpf = "O CPF e " + TestCpfs.punctuated(8401);
        for (String wrong : new String[] {null, "", "  \n ", "a".repeat(501), withCpf, TestCpfs.number(8401)}) {
            for (UUID target : List.of(person.userId(), UUID.randomUUID(), admin.userId())) {
                assertThat(block(target, wrong, key)).isInstanceOfSatisfying(Outcome.WrongReason.class, told -> {
                    assertThat(told.message()).isNotBlank().doesNotContain(TestCpfs.punctuated(8401));
                });
            }
        }
        assertNothingWritten(person, key);
        assertThat(block(person.userId(), "ã".repeat(500), key)).isEqualTo(new Outcome.Changed());
    }

    /** BR1.3: also when the account is already so. */
    @Test
    void aWrongReasonIsRefusedAlsoForAnAccountAlreadyBlocked() {
        block(person.userId(), REASON, UUID.randomUUID());

        assertThat(block(person.userId(), " ", UUID.randomUUID())).isInstanceOf(Outcome.WrongReason.class);
        assertThat(blockOf(person).getFirst()).contains(REASON);
    }

    /** NFR8.6: the wait for the account ends after 2 s, by its own code, and the same key tries again. */
    @Test
    void aLongWaitForTheAccountIsALockTimeout() {
        UUID key = UUID.randomUUID();
        try (HeldAccount ignored = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            assertThatThrownBy(() -> block(person.userId(), REASON, key))
                    .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                            .isEqualTo(ErrorCode.LOCK_TIMEOUT));
        }
        assertNothingWritten(person, key);
        assertThat(block(person.userId(), REASON, key)).isEqualTo(new Outcome.Changed());
    }

    /** NFR8.5: who buys at that moment ends first; the block waits for it. */
    @Test
    void theBlockWaitsForABuyInProgress() {
        CompletableFuture<Outcome> block;
        try (HeldAccount buyer = HeldAccount.shared(transactionManager, jdbc, person.userId())) {
            block = CompletableFuture.supplyAsync(() -> block(person.userId(), REASON, UUID.randomUUID()));
            buyer.awaitAWaiter();
            assertThat(standing(person)).isEqualTo(AccountStanding.ACTIVE);
        }
        assertThat(block.join()).isEqualTo(new Outcome.Changed());
    }

    /** BR1.6: the same answer, without looking at the account; also after someone took the block away. */
    @Test
    void theSameKeyAnswersTheSameAndChangesNothingAlsoAfterAnUnblock() {
        UUID key = UUID.randomUUID();
        block(person.userId(), REASON, key);

        assertThat(block(person.userId(), REASON, key)).isEqualTo(new Outcome.NothingChanged());
        TestStandings.unblock(jdbc, person.userId());
        assertThat(block(person.userId(), REASON, key)).isEqualTo(new Outcome.NothingChanged());

        assertThat(standing(person)).isEqualTo(AccountStanding.ACTIVE);
        assertThat(events(person)).hasSize(1);
    }

    /** BR1.6, NFR4.6: another reason or another account under the same key is another content. */
    @Test
    void theSameKeyWithAnotherBodyOrAccountIsAConflict() {
        UUID key = UUID.randomUUID();
        block(person.userId(), REASON, key);
        TestAccounts.Seeded other = TestAccounts.betaUser(jdbc, SyntheticIds.mint());

        for (Runnable call : List.<Runnable>of(
                () -> block(person.userId(), "Outro motivo", key), () -> block(other.userId(), REASON, key))) {
            assertThatThrownBy(call::run)
                    .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                            .isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT));
        }
        assertThat(blockOf(other)).isEmpty();
    }

    /** NFR4.6: the mark has a key, so who reads it cannot test a reason. */
    @Test
    void theMarkOfTheBodyIsNotAPlainDigest() throws Exception {
        byte[] body = "{\"reason\":\"a\"}".getBytes(StandardCharsets.UTF_8);
        String plain = java.util.HexFormat.of()
                .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(body));

        assertThat(blocks.digestOf(body)).hasSize(64).isNotEqualTo(plain).isEqualTo(blocks.digestOf(body));
    }

    @Test
    void ofTwoBlocksAtTheSameTimeOneIsWritten() {
        List<Concurrently.Outcome<Outcome>> outcomes = Concurrently.run(
                () -> block(person.userId(), REASON, UUID.randomUUID()),
                () -> block(person.userId(), "Outro motivo", UUID.randomUUID()));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(outcomes.stream().map(Concurrently.Outcome::value))
                .containsExactlyInAnyOrder(new Outcome.Changed(), new Outcome.NothingChanged());
        assertThat(blockOf(person)).hasSize(1);
        assertThat(events(person)).hasSize(1);
    }

    /** The deletion holds the account first; the block finds nobody. */
    @Test
    void anAccountDeletedMeanwhileIsNotFound() {
        CompletableFuture<Outcome> block;
        try (HeldAccount deletion = HeldAccount.exclusively(transactionManager, jdbc, person.userId())) {
            block = CompletableFuture.supplyAsync(() -> block(person.userId(), REASON, UUID.randomUUID()));
            deletion.awaitAWaiter();
            deletion.run(() -> TestAccounts.setUserStatus(jdbc, person.userId(), "ANONYMIZED"));
        }
        assertThat(block.join()).isEqualTo(new Outcome.NotFound());
        assertThat(blockOf(person)).isEmpty();
    }

    @Test
    void theCommandNeverShowsTheReason() {
        assertThat(command(person.userId(), REASON, UUID.randomUUID()).toString())
                .contains(person.userId().toString())
                .doesNotContain(REASON);
    }

    /** NFR7.3: after the warm-up and by the best of three rounds of 100, 20 at a time. */
    @Test
    @SuppressWarnings("unchecked")
    void twentyBlocksAtTheSameTimeStayUnderHalfASecond() {
        List<Double> rounds = new ArrayList<>();
        for (int round = 0; round < 4; round++) {
            List<Double> millis = new ArrayList<>();
            for (int batch = 0; batch < 5; batch++) {
                Callable<Double>[] calls = new Callable[20];
                for (int i = 0; i < calls.length; i++) {
                    TestAccounts.Seeded one = TestAccounts.betaUser(jdbc, SyntheticIds.mint());
                    calls[i] = () -> {
                        long started = System.nanoTime();
                        assertThat(block(one.userId(), REASON, UUID.randomUUID()))
                                .isEqualTo(new Outcome.Changed());
                        return (System.nanoTime() - started) / 1_000_000.0;
                    };
                }
                List<Concurrently.Outcome<Double>> outcomes = Concurrently.run(calls);
                assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
                outcomes.forEach(outcome -> millis.add(outcome.value()));
            }
            millis.sort(null);
            if (round > 0) {
                rounds.add(millis.get((int) Math.ceil(millis.size() * 0.95) - 1));
            }
        }
        assertThat(rounds.stream().mapToDouble(Double::doubleValue).min().orElseThrow())
                .as("p95 in ms of each round: %s", rounds)
                .isLessThanOrEqualTo(500.0);
    }

    // ----- helpers -----

    private Outcome block(UUID who, String reason, UUID key) {
        return changes.block(command(who, reason, key));
    }

    private ChangeAccountBlock.Command command(UUID who, String reason, UUID key) {
        byte[] body = json.createObjectNode()
                .put("userId", who.toString())
                .put("reason", reason)
                .toString()
                .getBytes(StandardCharsets.UTF_8);
        return new ChangeAccountBlock.Command(
                admin, who, reason, new IdempotencyKey(key), blocks.digestOf(body), "corr");
    }

    private Principal administrator() {
        TestAccounts.Seeded account = TestAccounts.accountOfThePreviousImage(jdbc, SyntheticIds.mint());
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :u")
                .param("u", account.userId())
                .update();
        return new Principal(account.tenantId(), account.userId(), Role.ADMIN);
    }

    private void inATransaction(Runnable work) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> work.run());
    }

    private AccountStanding standing(TestAccounts.Seeded who) {
        return standings.standing(who.tenantId(), who.userId());
    }

    private void assertNothingWritten(TestAccounts.Seeded who, UUID key) {
        assertThat(blockOf(who)).isEmpty();
        assertThat(events(who)).isEmpty();
        assertThat(answersOf(key)).isEmpty();
    }

    private List<String> blockOf(TestAccounts.Seeded who) {
        return jdbc.sql("select tenant_id, reason, admin_id, blocked_at from account_block where user_id = :u")
                .param("u", who.userId())
                .query((rs, row) -> rs.getString("tenant_id") + "|" + rs.getString("reason") + "|"
                        + rs.getString("admin_id") + "|"
                        + rs.getTimestamp("blocked_at").toInstant())
                .list();
    }

    private long unblockReasons(TestAccounts.Seeded who) {
        return jdbc.sql("select count(*) from admin_action_reason where user_id = :u")
                .param("u", who.userId())
                .query(Long.class)
                .single();
    }

    private List<String> events(TestAccounts.Seeded who) {
        return OutboxEvents.payloads(jdbc, AuditActions.ACCOUNT_BLOCKED).stream()
                .filter(payload -> payload.contains(who.userId().toString()))
                .toList();
    }

    private List<String> answersOf(UUID key) {
        return jdbc.sql("select response_status || ':' || coalesce(response_body::text, '') from idempotency_record"
                        + " where idempotency_key = :key")
                .param("key", key)
                .query(String.class)
                .list();
    }

    private long count(String table) {
        return jdbc.sql("select count(*) from " + table).query(Long.class).single();
    }

    private static <T> T target(T spy) {
        return AopTestUtils.getUltimateTargetObject(spy);
    }
}
