package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.BotDeletionMetrics;
import com.memetrade.bots.infra.BotProperties;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.bots.infra.JdbcBotDeletionRepository;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.decision.domain.StrategyId;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.ledger.api.LedgerReadModel;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

/**
 * 261201-bot-delete-discovery U2, Step 18 (OD-1, OD-2; NFR3.9, NFR5.1 to NFR5.4, NFR10.6): the service counts each path
 * after the commit, a failure of the metric never undoes the deletion, and its log lines carry ids, market, outcome and
 * reason only: never the name of the bot, the {@code Idempotency-Key} nor a header. Every collaborator is a double.
 */
class BotDeletionServiceObservabilityTest {

    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final String SECRET_NAME = "Robo do Fulano 777";
    private static final Principal PERSON = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    private final JdbcBotRepository bots = mock(JdbcBotRepository.class);
    private final JdbcBotDeletionRepository marks = mock(JdbcBotDeletionRepository.class);
    private final LockOrder locks = mock(LockOrder.class);
    private final IdempotencyGuard idempotency = mock(IdempotencyGuard.class);
    private final LedgerReadModel ledger = mock(LedgerReadModel.class);
    private final BotRefusalAuditExecutor refusals = mock(BotRefusalAuditExecutor.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    private final BotProperties properties = mock(BotProperties.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(BotDeletionService.class);

    @BeforeEach
    void doubles() {
        when(manager.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        when(properties.deletion()).thenReturn(new BotProperties.Deletion(null));
        when(idempotency.stored(any())).thenReturn(Optional.empty());
        when(idempotency.execute(any(), any())).thenAnswer(call -> {
            Supplier<IdempotentOutcome> action = call.getArgument(1);
            return action.get().response();
        });
        when(marks.mark(any(), any())).thenReturn(Optional.empty());
        when(ledger.positions(any())).thenReturn(List.of());
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void detach() {
        logger.detachAppender(logs);
    }

    private BotDeletionService service(BotDeletionMetrics metrics) {
        return new BotDeletionService(
                bots,
                marks,
                locks,
                mock(BotAudit.class),
                idempotency,
                ledger,
                refusals,
                metrics,
                properties,
                Clock.fixed(NOW, ZoneOffset.UTC),
                new ObjectMapper().findAndRegisterModules(),
                manager);
    }

    @Test
    void aMarkIsCountedAfterTheCommitAndLoggedWithoutTheNameNorTheKey() {
        Bot bot = bot(BotState.STOPPED, BotMarket.PAPER);
        IdempotencyKey key = new IdempotencyKey(UUID.randomUUID());

        service(new BotDeletionMetrics(meters)).delete(PERSON, bot.botId(), Optional.empty(), key);

        assertThat(meters.get(BotDeletionMetrics.DELETIONS)
                        .tag("outcome", "MARKED")
                        .tag("market", "PAPER")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        assertThat(lines()).anyMatch(line -> line.contains("event=BOT_DELETED") && line.contains("outcome=MARKED"));
        assertThat(lines()).allSatisfy(line -> assertThat(line)
                .doesNotContain(SECRET_NAME)
                .doesNotContain(key.value().toString())
                .doesNotContainIgnoringCase("authorization")
                .doesNotContainIgnoringCase("idempotency-key"));
    }

    @Test
    void aRefusalIsCountedByItsReasonAndHandedToTheLimitedAudit() {
        Bot bot = bot(BotState.ACTIVE, BotMarket.PAPER);

        assertThatThrownBy(() -> service(new BotDeletionMetrics(meters))
                        .delete(PERSON, bot.botId(), Optional.empty(), new IdempotencyKey(UUID.randomUUID())))
                .isInstanceOf(BotDeletionRefused.class);

        assertThat(meters.get(BotDeletionMetrics.REFUSALS)
                        .tag("reason", "STATE_ACTIVE")
                        .tag("operation", "DELETE")
                        .counter()
                        .count())
                .isEqualTo(1.0);
        verify(refusals)
                .refused(
                        PERSON,
                        bot.botId(),
                        BotRefusalAuditExecutor.RefusedOperation.DELETE,
                        "STATE_ACTIVE",
                        "PAPER",
                        "ACTIVE");
        assertThat(lines())
                .anyMatch(line -> line.contains("event=BOT_DELETE_REFUSED") && line.contains("STATE_ACTIVE"));
    }

    @Test
    void aFailingMetricNeverUndoesTheDeletion() {
        Bot bot = bot(BotState.VALIDATED, BotMarket.PAPER);
        BotDeletionMetrics failing = mock(BotDeletionMetrics.class);
        doThrow(new IllegalStateException("registry down")).when(failing).deleted(anyString(), anyString());

        var response =
                service(failing).delete(PERSON, bot.botId(), Optional.empty(), new IdempotencyKey(UUID.randomUUID()));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.body()).contains("MARKED");
        verify(marks).insertMark(any(), any(), any(), any());
        assertThat(lines()).anyMatch(line -> line.contains("event=BOT_DELETION_METRIC_FAILED"));
    }

    @Test
    void aReadOfThePositionsThatFailsIsATechnicalFailureNeverNoPosition() {
        Bot bot = bot(BotState.STOPPED, BotMarket.PAPER);
        when(ledger.positions(bot.botId())).thenThrow(new org.springframework.dao.QueryTimeoutException("slow"));

        assertThatThrownBy(() -> service(new BotDeletionMetrics(meters))
                        .delete(PERSON, bot.botId(), Optional.empty(), new IdempotencyKey(UUID.randomUUID())))
                .isInstanceOf(BotTechnicalFailure.class);
        verify(marks, org.mockito.Mockito.never()).insertMark(any(), any(), any(), any());
    }

    private Bot bot(BotState state, BotMarket market) {
        UUID botId = UUID.randomUUID();
        Instant created = NOW.minusSeconds(3600);
        Bot bot = new Bot(
                botId,
                TenantScope.of(PERSON),
                SECRET_NAME,
                StrategyId.valueOf("MOMENTUM_VOLUME"),
                "1",
                Map.of(),
                TokenSelection.empty(),
                Optional.empty(),
                state == BotState.PAUSED
                        ? new BotStatus(state, java.util.EnumSet.of(com.memetrade.bots.api.PauseReason.PERSON))
                        : BotStatus.of(state),
                0,
                3,
                Optional.of(1),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                created,
                created,
                5,
                market);
        when(bots.find(botId, TenantScope.of(PERSON))).thenReturn(Optional.of(bot));
        when(locks.lockBotNoWait(botId, TenantScope.of(PERSON))).thenReturn(Optional.of(bot));
        return bot;
    }

    private List<String> lines() {
        return logs.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }
}
