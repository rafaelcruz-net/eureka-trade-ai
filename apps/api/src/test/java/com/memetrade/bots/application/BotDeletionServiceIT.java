package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.bots.api.BotOwnerDataPort;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotRuleViolation;
import com.memetrade.bots.domain.DeletionRefusal;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentResponse;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.PaperEnums.OrderSide;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.testsupport.AbstractU5IT;
import com.memetrade.testsupport.ControllableMarketData;
import com.memetrade.testsupport.CycleAuthContext;
import com.memetrade.testsupport.OutboxEvents;
import com.memetrade.testsupport.U5Bots;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 261201-bot-delete-discovery U2, Step 6: written BEFORE {@link BotDeletionService} (US2.1 to US2.6; BR1.1 to BR3.5;
 * NFR10.2). Every bot is made by the real commands of the wizard, every PAPER position by the public execution of the
 * ledger, the anonymization by the public port of the bots module; the clock is the injectable {@code MutableClock}
 * (never a sleep to wait for the deadline).
 */
class BotDeletionServiceIT extends AbstractU5IT {

    @Autowired
    private BotDeletionService deletions;

    @Autowired
    private BotCommandService commands;

    @Autowired
    private JdbcBotRepository bots;

    @Autowired
    private PaperExecution paperExecution;

    @Autowired
    private BotOwnerDataPort ownerData;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final ObjectMapper json = new ObjectMapper();

    private U5Bots fixtures;

    @BeforeEach
    void fixtures() {
        fixtures = new U5Bots(commands, bots, CycleAuthContext::as);
    }

    // ----- BR1.2, BR2.1, BR2.7: marked -----

    @Test
    void aValidatedBotIsMarkedWithTheDeadlineOfTheServerAndOneEvent() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        long version = fixtures.bot(person, botId).version();

        JsonNode result = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));

        assertThat(result.get("outcome").asText()).isEqualTo("MARKED");
        assertThat(Instant.parse(result.get("undoDeadline").asText()))
                .isEqualTo(clock.instant().plusSeconds(15));
        assertThat(markCount(botId)).isEqualTo(1);
        Bot after = fixtures.bot(person, botId);
        assertThat(after.status().state()).isEqualTo(BotState.VALIDATED);
        assertThat(after.version()).isEqualTo(version + 1);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETED", "bot:" + botId)).isEqualTo(1);
        assertThat(jdbc.sql("select state_before_deletion from bot_deletion where bot_id = :b")
                        .param("b", botId)
                        .query(String.class)
                        .single())
                .isEqualTo("VALIDATED");
    }

    @Test
    void aStoppedBotWithoutPositionIsMarked() throws Exception {
        Principal person = newPerson();
        UUID botId = stopped(person);

        JsonNode result = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));

        assertThat(result.get("outcome").asText()).isEqualTo("MARKED");
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.STOPPED);
        assertThat(markCount(botId)).isEqualTo(1);
    }

    // ----- BR1.3: only the draft without limits and without orders is really deleted -----

    @Test
    void aDraftThatNeverOperatedIsReallyDeletedWithoutUndo() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.draft(person);

        JsonNode result = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));

        assertThat(result.get("outcome").asText()).isEqualTo("HARD_DELETED");
        JsonNode deadline = result.get("undoDeadline");
        assertThat(deadline == null || deadline.isNull()).isTrue();
        assertThat(bots.find(botId, com.memetrade.bots.domain.TenantScope.of(person)))
                .isEmpty();
        assertThat(markCount(botId)).isZero();
        assertThat(OutboxEvents.count(jdbc, "BOT_HARD_DELETED", "bot:" + botId)).isEqualTo(1);
    }

    @Test
    void aDraftWithAVersionOfLimitsIsMarkedNotDeleted() throws Exception {
        Principal person = newPerson();
        TokenId token = newToken();
        UUID botId = fixtures.validated(person, token);
        // Editing a VALIDATED bot returns it to DRAFT and keeps its version of limits (BR1.7 of the U5).
        fixtures.as(person, () -> commands.saveDraft(person, botId, U5Bots.step1(token), U5Bots.key()));
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.DRAFT);

        JsonNode result = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));

        assertThat(result.get("outcome").asText()).isEqualTo("MARKED");
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.DRAFT);
    }

    // ----- BR1.2, BR1.5, BR1.6: refusals, audited after the rollback -----

    @Test
    void anActiveBotIsRefusedNothingIsWrittenAndTheRefusalIsAuditedAfterTheRollback() {
        Principal person = newPerson();
        UUID botId = fixtures.active(person, newToken());
        long version = fixtures.bot(person, botId).version();

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotDeletionRefused.class)
                .extracting(failure -> ((BotDeletionRefused) failure).refusal().reason())
                .isEqualTo(DeletionRefusal.Reason.STATE_ACTIVE);

        assertThat(markCount(botId)).isZero();
        assertThat(fixtures.bot(person, botId).version()).isEqualTo(version);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETED", "bot:" + botId)).isZero();
        eventually(() -> OutboxEvents.count(jdbc, "BOT_DELETE_REFUSED", "bot:" + botId) == 1);
        assertThat(OutboxEvents.payloads(jdbc, "BOT_DELETE_REFUSED"))
                .anyMatch(payload -> payload.contains(botId.toString()) && payload.contains("STATE_ACTIVE"));
    }

    @Test
    void aPausedBotIsRefused() {
        Principal person = newPerson();
        UUID botId = fixtures.active(person, newToken());
        fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotDeletionRefused.class)
                .extracting(failure -> ((BotDeletionRefused) failure).refusal().reason())
                .isEqualTo(DeletionRefusal.Reason.STATE_PAUSED);
    }

    @Test
    void aClosingPendingBotIsRefusedWithThePositionsStillBeingClosed() {
        Principal person = newPerson();
        TokenId token = newToken();
        UUID botId = withPosition(person, token);
        market.values().price(token, ControllableMarketData.unknown());
        fixtures.as(person, () -> commands.stop(person, botId, U5Bots.key()));
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.CLOSING_PENDING);

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotDeletionRefused.class)
                .satisfies(failure -> {
                    DeletionRefusal refusal = ((BotDeletionRefused) failure).refusal();
                    assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.STATE_CLOSING_PENDING);
                    assertThat(refusal.openPositions()).isEqualTo(1);
                });
        assertThat(markCount(botId)).isZero();
    }

    @Test
    void aBotStoppedByTheAnonymizationWithAnOpenPaperPositionIsRefused() {
        Principal person = newPerson();
        UUID botId = withPosition(person, newToken());
        new TransactionTemplate(transactionManager)
                .executeWithoutResult(status -> ownerData.anonymizeOwnerBots(person.tenantId(), person.userId()));
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.STOPPED);

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotDeletionRefused.class)
                .satisfies(failure -> {
                    DeletionRefusal refusal = ((BotDeletionRefused) failure).refusal();
                    assertThat(refusal.code()).isEqualTo(DeletionRefusal.Code.BOT_DELETE_NOT_ALLOWED);
                    assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.OPEN_POSITION);
                    assertThat(refusal.state()).isEqualTo(BotState.STOPPED);
                    assertThat(refusal.openPositions()).isEqualTo(1);
                });
        assertThat(markCount(botId)).isZero();
    }

    // ----- BR1.4 of the U2, replaced by 261201-bot-delete-discovery U4 (BR4.1, BR4.2): an ACTIVE REAL bot is refused
    // by its state (the REAL_DELETE_NOT_AVAILABLE of the U2 is gone; the rest is in bots.web.RealBotDeletionIT) -----

    @Test
    void anActiveRealBotIsRefusedByItsStateAndAudited() {
        Principal person = newPerson();
        UUID botId = realBot(person, "ACTIVE");

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotDeletionRefused.class)
                .satisfies(failure -> {
                    DeletionRefusal refusal = ((BotDeletionRefused) failure).refusal();
                    assertThat(refusal.code()).isEqualTo(DeletionRefusal.Code.BOT_DELETE_NOT_ALLOWED);
                    assertThat(refusal.reason()).isEqualTo(DeletionRefusal.Reason.STATE_ACTIVE);
                });
        assertThat(markCount(botId)).isZero();
        eventually(() -> OutboxEvents.count(jdbc, "BOT_DELETE_REFUSED", "bot:" + botId) == 1);
    }

    // ----- BR1.7, BR2.3, BR2.4, NFR10.2: idempotency -----

    @Test
    void theSameKeyReplaysTheSameAnswerWithoutASecondEvent() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        IdempotencyKey key = U5Bots.key();

        IdempotentResponse first = deletions.delete(person, botId, Optional.empty(), key);
        clock.advance(Duration.ofSeconds(3));
        IdempotentResponse again = deletions.delete(person, botId, Optional.empty(), key);

        assertThat(again.replayed()).isTrue();
        assertThat(json.readTree(again.body())).isEqualTo(json.readTree(first.body()));
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETED", "bot:" + botId)).isEqualTo(1);
    }

    @Test
    void aNewKeyOnAMarkedBotAnswersMarkedWithTheExistingDeadlineAndNoNewEffect() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        JsonNode first = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));
        long version = fixtures.bot(person, botId).version();
        clock.advance(Duration.ofSeconds(5));

        JsonNode again = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));

        assertThat(again.get("outcome").asText()).isEqualTo("MARKED");
        assertThat(again.get("undoDeadline")).isEqualTo(first.get("undoDeadline"));
        assertThat(fixtures.bot(person, botId).version()).isEqualTo(version);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETED", "bot:" + botId)).isEqualTo(1);
    }

    @Test
    void aDraftAlreadyDeletedIsNotFoundWithANewKeyAndReplayedWithTheSameOne() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.draft(person);
        IdempotencyKey key = U5Bots.key();
        IdempotentResponse first = deletions.delete(person, botId, Optional.empty(), key);

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotNotFoundException.class);
        IdempotentResponse again = deletions.delete(person, botId, Optional.empty(), key);

        assertThat(again.replayed()).isTrue();
        assertThat(json.readTree(again.body()).get("outcome").asText()).isEqualTo("HARD_DELETED");
        assertThat(json.readTree(again.body())).isEqualTo(json.readTree(first.body()));
    }

    @Test
    void onlyASuccessIsKeptUnderTheKey() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.active(person, newToken());
        IdempotencyKey key = U5Bots.key();
        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.empty(), key))
                .isInstanceOf(BotDeletionRefused.class);

        fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));
        fixtures.as(person, () -> commands.stop(person, botId, U5Bots.key()));
        IdempotentResponse retried = deletions.delete(person, botId, Optional.empty(), key);

        assertThat(retried.replayed()).isFalse();
        assertThat(json.readTree(retried.body()).get("outcome").asText()).isEqualTo("MARKED");
    }

    @Test
    void anIfMatchThatIsNotTheVersionUnderTheLockIsAConflictAndNothingIsWritten() {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        long version = fixtures.bot(person, botId).version();

        assertThatThrownBy(() -> deletions.delete(person, botId, Optional.of(version - 1), U5Bots.key()))
                .isInstanceOf(BotRuleViolation.class)
                .extracting(failure -> ((BotRuleViolation) failure).code())
                .isEqualTo(BotRuleViolation.Code.CONFLICT);
        assertThat(markCount(botId)).isZero();
        assertThat(fixtures.bot(person, botId).version()).isEqualTo(version);
    }

    @Test
    void theRightIfMatchIsAccepted() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        long version = fixtures.bot(person, botId).version();

        JsonNode result = body(deletions.delete(person, botId, Optional.of(version), U5Bots.key()));

        assertThat(result.get("outcome").asText()).isEqualTo("MARKED");
    }

    @Test
    void aBotOfAnotherPersonIsNotFoundAndDoesNotChange() {
        Principal owner = newPerson();
        UUID botId = fixtures.validated(owner, newToken());
        Principal stranger = newPerson();
        Principal sameTenant = samePersonTenant(owner);

        assertThatThrownBy(() -> deletions.delete(stranger, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotNotFoundException.class);
        assertThatThrownBy(() -> deletions.delete(sameTenant, botId, Optional.empty(), U5Bots.key()))
                .isInstanceOf(BotNotFoundException.class);
        assertThatThrownBy(() -> deletions.undo(stranger, botId, U5Bots.key()))
                .isInstanceOf(BotNotFoundException.class);
        assertThat(markCount(botId)).isZero();
    }

    // ----- BR3.1 to BR3.5: the undo -----

    @Test
    void theUndoAtExactlyTheDeadlineRestoresTheBotAndIsAudited() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());
        Bot marked = fixtures.bot(person, botId);
        clock.advance(Duration.ofSeconds(15));

        JsonNode restored = body(deletions.undo(person, botId, U5Bots.key()));

        assertThat(restored.get("botId").asText()).isEqualTo(botId.toString());
        assertThat(restored.get("state").asText()).isEqualTo("VALIDATED");
        assertThat(markCount(botId)).isZero();
        Bot after = fixtures.bot(person, botId);
        assertThat(after.version()).isEqualTo(marked.version() + 1);
        assertThat(after.name()).isEqualTo(marked.name());
        assertThat(after.selection()).isEqualTo(marked.selection());
        assertThat(after.currentLimitsVersion()).isEqualTo(marked.currentLimitsVersion());
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETION_UNDONE", "bot:" + botId))
                .isEqualTo(1);
    }

    @Test
    void theUndoOneMillisecondLateIsRefusedTheMarkStaysAndTheRefusalIsAudited() {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());
        clock.advance(Duration.ofSeconds(15).plusMillis(1));

        assertThatThrownBy(() -> deletions.undo(person, botId, U5Bots.key())).isInstanceOf(UndoWindowExpired.class);

        assertThat(markCount(botId)).isEqualTo(1);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETION_UNDONE", "bot:" + botId))
                .isZero();
        eventually(() -> OutboxEvents.count(jdbc, "BOT_UNDO_REFUSED", "bot:" + botId) == 1);
    }

    @Test
    void anUndoWithoutAMarkAnswersTheBotWithoutAnyEffect() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        long version = fixtures.bot(person, botId).version();

        JsonNode answer = body(deletions.undo(person, botId, U5Bots.key()));

        assertThat(answer.get("botId").asText()).isEqualTo(botId.toString());
        assertThat(fixtures.bot(person, botId).version()).isEqualTo(version);
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETION_UNDONE", "bot:" + botId))
                .isZero();
    }

    @Test
    void aRepeatedUndoHasNoSecondEffect() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());
        deletions.undo(person, botId, U5Bots.key());

        body(deletions.undo(person, botId, U5Bots.key()));

        assertThat(OutboxEvents.count(jdbc, "BOT_DELETION_UNDONE", "bot:" + botId))
                .isEqualTo(1);
    }

    @Test
    void anUndoIgnoresAnotherBotWithTheSameName() throws Exception {
        Principal person = newPerson();
        UUID first = fixtures.validated(person, newToken());
        UUID second = fixtures.validated(person, newToken());
        assertThat(fixtures.bot(person, first).name())
                .isEqualTo(fixtures.bot(person, second).name());
        deletions.delete(person, first, Optional.empty(), U5Bots.key());

        body(deletions.undo(person, first, U5Bots.key()));

        assertThat(markCount(first)).isZero();
        assertThat(fixtures.bot(person, first).name())
                .isEqualTo(fixtures.bot(person, second).name());
    }

    @Test
    void aNewDeletionAfterAnUndoOpensANewWindow() throws Exception {
        Principal person = newPerson();
        UUID botId = fixtures.validated(person, newToken());
        deletions.delete(person, botId, Optional.empty(), U5Bots.key());
        deletions.undo(person, botId, U5Bots.key());
        clock.advance(Duration.ofMinutes(2));

        JsonNode again = body(deletions.delete(person, botId, Optional.empty(), U5Bots.key()));

        assertThat(Instant.parse(again.get("undoDeadline").asText()))
                .isEqualTo(clock.instant().plusSeconds(15));
        assertThat(OutboxEvents.count(jdbc, "BOT_DELETED", "bot:" + botId)).isEqualTo(2);
    }

    // ----- helpers -----

    private UUID stopped(Principal person) {
        UUID botId = fixtures.active(person, newToken());
        fixtures.as(person, () -> commands.pause(person, botId, U5Bots.key()));
        fixtures.as(person, () -> commands.stop(person, botId, U5Bots.key()));
        assertThat(fixtures.bot(person, botId).status().state()).isEqualTo(BotState.STOPPED);
        return botId;
    }

    /** An ACTIVE bot with one open PAPER position, bought through the public execution of the ledger. */
    private UUID withPosition(Principal person, TokenId token) {
        UUID botId = fixtures.active(person, token, U5Bots.wideLimits());
        market.values().set(token, "1.00", "100000000", 6);
        CycleAuthContext.as(person, () -> new TransactionTemplate(transactionManager)
                .execute(status -> paperExecution.execute(
                        new PaperExecution.PaperOrderRequest(
                                botId,
                                UUID.randomUUID(),
                                OrderSide.BUY,
                                token.chain(),
                                token.mint(),
                                new BigDecimal("50"),
                                1),
                        "test-buy:" + UUID.randomUUID())));
        return botId;
    }

    /** A REAL bot row of the person (the bots module owns the table); no wallet is ever needed for the refusal. */
    private UUID realBot(Principal person, String state) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, now())"
                        + " on conflict do nothing")
                .param("t", person.tenantId())
                .param("u", person.userId())
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market)
                        values (:b, :t, :u, 'Robo real', 'MOMENTUM_VOLUME', '1', :state, now(), now(), 'REAL')""")
                .param("b", botId)
                .param("t", person.tenantId())
                .param("u", person.userId())
                .param("state", state)
                .update();
        return botId;
    }

    private long markCount(UUID botId) {
        return jdbc.sql("select count(*) from bot_deletion where bot_id = :b")
                .param("b", botId)
                .query(Long.class)
                .single();
    }

    private JsonNode body(IdempotentResponse response) throws Exception {
        assertThat(response.status()).isEqualTo(200);
        return json.readTree(response.body());
    }

    /** Polls the asynchronous audit of a refusal (written by its own executor); never waits for the deadline. */
    static void eventually(BooleanSupplier condition) {
        long until = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > until) {
                throw new AssertionError("The condition did not hold within 10 s");
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new AssertionError("Interrupted while waiting", interrupted);
            }
        }
    }
}
