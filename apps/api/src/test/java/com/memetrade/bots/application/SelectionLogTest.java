package com.memetrade.bots.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotConfigValidator;
import com.memetrade.bots.domain.BotConfigValidator.RawRule;
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import com.memetrade.bots.domain.BotConfigValidator.RawToken;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.StrategyTemplates;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.pnl.api.PortfolioRiskView;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.testsupport.SyntheticIds;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Step 16 of 261201-bot-delete-discovery U1 (security-design.md SD-3, SD-6; NFR3.6, NFR3.10): the log of a selection
 * change carries only {@code botId}, {@code kind} and the {@code correlationId} of the MDC, never a mint, a rule nor a
 * value received; a refused selection logs nothing of the body. The command runs on doubles of its ports.
 */
class SelectionLogTest {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");
    private static final String SECRET_VALUE = "987654.321";

    private final Principal person = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);
    private final JdbcBotRepository bots = mock(JdbcBotRepository.class);
    private final LockOrder locks = mock(LockOrder.class);
    private final IdempotencyGuard idempotency = mock(IdempotencyGuard.class);
    private final ObjectMapper json = JsonMapper.builder().findAndAddModules().build();
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(BotCommandService.class);
    private BotCommandService commands;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        commands = new BotCommandService(
                bots,
                locks,
                mock(BotAudit.class),
                idempotency,
                mock(PaperExecution.class),
                mock(LedgerReadModel.class),
                mock(PortfolioRiskView.class),
                new BotConfigValidator(new java.math.BigDecimal("10"), new java.math.BigDecimal("10000")),
                Clock.fixed(NOW, ZoneOffset.UTC),
                json,
                mock(PlatformTransactionManager.class));
        when(idempotency.execute(any(), any())).thenAnswer(call -> ((Supplier<IdempotentOutcome>) call.getArgument(1))
                .get()
                .response());
        when(bots.saveSelection(any(), anyLong(), any())).thenReturn(1);
        appender.start();
        logger.addAppender(appender);
        MDC.put(CorrelationId.MDC_KEY, "corr-selection-log");
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        MDC.remove(CorrelationId.MDC_KEY);
    }

    @Test
    void aChangeLogsOnlyTheBotTheKindAndTheCorrelationId() {
        Bot bot = bot(BotState.VALIDATED);
        String mint = SyntheticIds.mint();
        when(locks.lockBot(bot.botId(), TenantScope.of(person))).thenReturn(Optional.of(bot));

        commands.changeSelection(person, bot.botId(), tokensWithRule(mint), Optional.empty(), key());

        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.get(0);
        assertThat(event.getArgumentArray())
                .containsExactly(bot.botId(), com.memetrade.decision.api.SelectionKind.TOKENS);
        assertThat(event.getFormattedMessage())
                .contains(bot.botId().toString())
                .contains("TOKENS")
                .doesNotContain(mint)
                .doesNotContain(SECRET_VALUE)
                .doesNotContain("LIQUIDITY")
                .doesNotContain(person.tenantId().toString());
        assertThat(event.getMDCPropertyMap()).containsEntry(CorrelationId.MDC_KEY, "corr-selection-log");
    }

    @Test
    void anUnchangedSelectionLogsNothing() {
        Bot bot = bot(BotState.PAUSED);
        when(locks.lockBot(bot.botId(), TenantScope.of(person))).thenReturn(Optional.of(bot));

        commands.changeSelection(
                person, bot.botId(), new RawSelection("DISCOVERY", List.of(), List.of()), Optional.empty(), key());

        assertThat(appender.list).isEmpty();
    }

    @Test
    void aRefusedSelectionLogsNothingOfTheBody() {
        Bot bot = bot(BotState.VALIDATED);
        String mint = SyntheticIds.mint();
        when(locks.lockBot(bot.botId(), TenantScope.of(person))).thenReturn(Optional.of(bot));
        RawSelection invalid = new RawSelection(
                "DISCOVERY",
                List.of(new RawToken("solana", mint)),
                List.of(new RawRule("LIQUIDITY", "GTE", SECRET_VALUE)));

        assertThatThrownBy(() -> commands.changeSelection(person, bot.botId(), invalid, Optional.empty(), key()))
                .isInstanceOf(BotValidationException.class);

        assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                .doesNotContain(mint)
                .doesNotContain(SECRET_VALUE));
    }

    @Test
    void anActiveBotIsRefusedWithoutLoggingTheSelection() {
        Bot bot = bot(BotState.ACTIVE);
        String mint = SyntheticIds.mint();
        when(locks.lockBot(bot.botId(), TenantScope.of(person))).thenReturn(Optional.of(bot));

        assertThatThrownBy(() ->
                        commands.changeSelection(person, bot.botId(), tokensWithRule(mint), Optional.empty(), key()))
                .isInstanceOf(SelectionEditRefused.class)
                .hasMessage("Pause o bot para editar a seleção.");

        assertThat(appender.list).isEmpty();
    }

    // ----- helpers -----

    private RawSelection tokensWithRule(String mint) {
        return new RawSelection(
                "TOKENS",
                List.of(new RawToken("solana", mint)),
                List.of(new RawRule("LIQUIDITY", "GTE", SECRET_VALUE)));
    }

    private Bot bot(BotState state) {
        return new Bot(
                UUID.randomUUID(),
                TenantScope.of(person),
                "Bot",
                StrategyTemplates.ALL.get(0).templateId(),
                StrategyTemplates.ALL.get(0).version(),
                StrategyTemplates.ALL.get(0).defaults(),
                TokenSelection.empty(),
                Optional.empty(),
                state == BotState.PAUSED
                        ? BotStatus.of(state, com.memetrade.bots.api.PauseReason.PERSON)
                        : BotStatus.of(state),
                0,
                3,
                Optional.of(1),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                NOW,
                NOW,
                4,
                BotMarket.PAPER);
    }

    private static IdempotencyKey key() {
        return IdempotencyKey.parse(UUID.randomUUID().toString());
    }
}
