package com.memetrade.bots.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.CycleAuthContext;
import com.memetrade.bots.infra.DeletedBotCycleMetrics;
import com.memetrade.bots.infra.JdbcBotDeletionRepository;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.JdbcCycleRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.decision.domain.DecisionEngine;
import com.memetrade.decision.domain.StrategyId;
import com.memetrade.decision.infra.DecisionJson;
import com.memetrade.decision.infra.JdbcDecisionRepository;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.riskcontrol.api.OrderGate;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

/**
 * 261201-bot-delete-discovery U2, Step 13 (BR4.4; RD-2; NFR10.3; OD-1, OD-2): a cycle already dispatched that finds the
 * deletion mark when it locks the bot is skipped: no decision, no order, no barrier, no row of {@code bot_cycle} (the
 * whole transaction is marked for rollback), one count of {@code bot_cycles_skipped_deleted}. A bot without a mark goes
 * on as before.
 */
class CycleSkipsDeletedBotTest {

    private static final Instant SLOT = Instant.parse("2026-12-03T12:00:00Z");
    private static final TenantScope SCOPE = new TenantScope(UUID.randomUUID(), UUID.randomUUID());

    private final JdbcCycleRepository cycles = mock(JdbcCycleRepository.class);
    private final JdbcDecisionRepository decisions = mock(JdbcDecisionRepository.class);
    private final LockOrder locks = mock(LockOrder.class);
    private final CycleMarketReader market = mock(CycleMarketReader.class);
    private final DecisionEngine engine = mock(DecisionEngine.class);
    private final OrderGate gate = mock(OrderGate.class);
    private final PaperExecution paper = mock(PaperExecution.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    private final JdbcBotDeletionRepository marks = mock(JdbcBotDeletionRepository.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final CycleRunner runner;

    CycleSkipsDeletedBotTest() {
        when(manager.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        when(cycles.tryStart(any(), any(), any(), any())).thenReturn(true);
        runner = new CycleRunner(
                new CycleAuthContext(),
                mock(JdbcBotRepository.class),
                cycles,
                decisions,
                locks,
                market,
                engine,
                new DecisionJson(),
                gate,
                paper,
                mock(LedgerReadModel.class),
                mock(BotAudit.class),
                mock(CycleFailureRecorder.class),
                Clock.fixed(SLOT.plusSeconds(60), ZoneOffset.UTC),
                manager,
                Optional.empty());
        runner.useDeletionMarks(marks, new DeletedBotCycleMetrics(meters));
    }

    @Test
    void aMarkedBotIsSkippedWithoutDecisionOrderNorCycleRow() {
        BotRef ref = new BotRef(UUID.randomUUID(), SCOPE);
        when(locks.lockBot(ref.botId(), SCOPE)).thenReturn(Optional.of(bot(ref, BotState.ACTIVE)));
        when(marks.isMarked(ref.botId(), SCOPE.tenantId())).thenReturn(true);

        CycleResult result = runner.run(ref, SLOT);

        assertThat(result.kind()).isEqualTo(CycleResult.Kind.SKIPPED);
        assertThat(result.skipReason()).contains("DELETED");
        verifyNoInteractions(engine, gate, paper, market, decisions);
        verify(cycles, never()).finish(any(), any(), any(), any(), any(), any());
        ArgumentCaptor<TransactionStatus> committed = ArgumentCaptor.forClass(TransactionStatus.class);
        verify(manager).commit(committed.capture());
        assertThat(committed.getValue().isRollbackOnly()).isTrue();
        assertThat(meters.get(DeletedBotCycleMetrics.SKIPPED).counter().count()).isEqualTo(1.0);
    }

    @Test
    void aPausedBotWithoutAMarkIsSkippedAsBeforeAndNotCounted() {
        BotRef ref = new BotRef(UUID.randomUUID(), SCOPE);
        when(locks.lockBot(ref.botId(), SCOPE)).thenReturn(Optional.of(bot(ref, BotState.PAUSED)));
        when(marks.isMarked(ref.botId(), SCOPE.tenantId())).thenReturn(false);

        CycleResult result = runner.run(ref, SLOT);

        assertThat(result.skipReason()).contains("PAUSED");
        verify(cycles).finish(any(), any(), any(), any(), any(), any());
        ArgumentCaptor<TransactionStatus> committed = ArgumentCaptor.forClass(TransactionStatus.class);
        verify(manager).commit(committed.capture());
        assertThat(committed.getValue().isRollbackOnly()).isFalse();
        assertThat(meters.get(DeletedBotCycleMetrics.SKIPPED).counter().count()).isZero();
    }

    @Test
    void aBotThatIsNoLongerThereIsNotReadForAMark() {
        BotRef ref = new BotRef(UUID.randomUUID(), SCOPE);
        when(locks.lockBot(ref.botId(), SCOPE)).thenReturn(Optional.empty());

        CycleResult result = runner.run(ref, SLOT);

        assertThat(result.skipReason()).contains("NOT_ACTIVE");
        verify(marks, never()).isMarked(any(), any());
        assertThat(meters.get(DeletedBotCycleMetrics.SKIPPED).counter().count()).isZero();
    }

    private static Bot bot(BotRef ref, BotState state) {
        Instant created = SLOT.minusSeconds(3600);
        return new Bot(
                ref.botId(),
                ref.scope(),
                "Bot",
                StrategyId.valueOf("MOMENTUM_VOLUME"),
                "1",
                Map.of(),
                TokenSelection.empty(),
                Optional.empty(),
                state == BotState.PAUSED
                        ? new BotStatus(state, java.util.EnumSet.of(com.memetrade.bots.api.PauseReason.PERSON))
                        : BotStatus.of(state),
                0,
                4,
                Optional.of(1),
                Optional.empty(),
                Optional.of(created),
                Optional.of(created),
                Optional.empty(),
                Optional.empty(),
                created,
                created,
                3,
                BotMarket.PAPER);
    }
}
