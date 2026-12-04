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
import com.memetrade.bots.domain.BotConfigValidator.RawSelection;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.StrategyTemplates;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.BotAudit;
import com.memetrade.bots.infra.BotRefusalAuditExecutor;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.JdbcRealDiscoveryAcceptanceRepository;
import com.memetrade.bots.infra.LockOrder;
import com.memetrade.bots.infra.RealDiscoveryAcceptanceMetrics;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.IdempotentOutcome;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.ledger.api.PaperExecution;
import com.memetrade.pnl.api.PortfolioRiskView;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Step 15 of 261201-bot-delete-discovery U3 (observability-design.md OD-2; NFR3.8, NFR5.3): the log lines of the
 * acceptance carry only the bot and the origin or the route, never the name of the bot, the key, the tenant nor the
 * text of the warning; the refusal is counted by its route. The command runs on doubles of its ports.
 */
class RealDiscoveryLogTest {

    private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");
    private static final String BOT_NAME = "Meu robo secreto";

    private final Principal person = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);
    private final JdbcBotRepository bots = mock(JdbcBotRepository.class);
    private final LockOrder locks = mock(LockOrder.class);
    private final IdempotencyGuard idempotency = mock(IdempotencyGuard.class);
    private final JdbcRealDiscoveryAcceptanceRepository acceptances = mock(JdbcRealDiscoveryAcceptanceRepository.class);
    private final BotRefusalAuditExecutor refusals = mock(BotRefusalAuditExecutor.class);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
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
        ObjectProvider<BotRefusalAuditExecutor> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(refusals);
        commands.useRealDiscoveryAcceptance(acceptances, new RealDiscoveryAcceptanceMetrics(meters), provider);
        when(idempotency.execute(any(), any())).thenAnswer(call -> ((Supplier<IdempotentOutcome>) call.getArgument(1))
                .get()
                .response());
        when(bots.saveSelection(any(), anyLong(), any())).thenReturn(1);
        when(acceptances.record(any(), any(), any(), any(), any())).thenReturn(true);
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
    }

    @Test
    void anAcceptanceLogsOnlyTheBotAndTheOrigin() {
        Bot bot = realBot(new TokenSelection(SelectionKindHolder.CUSTOM, List.of(), List.of(SelectionKindHolder.RULE)));
        when(locks.lockBot(bot.botId(), TenantScope.of(person))).thenReturn(Optional.of(bot));
        IdempotencyKey key = key();

        commands.changeSelection(
                person, bot.botId(), new RawSelection("DISCOVERY", List.of(), List.of(), true), Optional.empty(), key);

        ILoggingEvent recorded = appender.list.stream()
                .filter(event -> event.getFormattedMessage().startsWith("Real discovery acceptance recorded"))
                .findFirst()
                .orElseThrow();
        assertThat(recorded.getFormattedMessage())
                .isEqualTo("Real discovery acceptance recorded: botId=" + bot.botId() + ", origin=EDIT_SELECTION");
        assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                .doesNotContain(BOT_NAME)
                .doesNotContain(key.toString())
                .doesNotContain(person.tenantId().toString())
                .doesNotContain("escolhe sozinho"));
        assertThat(meters.get(RealDiscoveryAcceptanceMetrics.ACCEPTANCES)
                        .tag("origin", "EDIT_SELECTION")
                        .counter()
                        .count())
                .isEqualTo(1.0);
    }

    @Test
    void aRefusalLogsOnlyTheBotAndTheRouteAndIsHandedToTheLimitedAudit() {
        Bot bot = realBot(new TokenSelection(SelectionKindHolder.CUSTOM, List.of(), List.of(SelectionKindHolder.RULE)));
        when(locks.lockBot(bot.botId(), TenantScope.of(person))).thenReturn(Optional.of(bot));

        assertThatThrownBy(() -> commands.changeSelection(
                        person,
                        bot.botId(),
                        new RawSelection("DISCOVERY", List.of(), List.of()),
                        Optional.empty(),
                        key()))
                .isInstanceOf(RealDiscoveryAcceptanceRequired.class);

        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .containsExactly("Real discovery acceptance missing: botId=" + bot.botId() + ", route=SELECTION");
        org.mockito.Mockito.verify(refusals).acceptanceMissing(person, bot.botId(), "SELECTION");
        assertThat(meters.get(RealDiscoveryAcceptanceMetrics.REFUSALS)
                        .tag("route", "SELECTION")
                        .counter()
                        .count())
                .isEqualTo(1.0);
    }

    /** Holder of the values of a selection of the bot before the edit. */
    private static final class SelectionKindHolder {
        static final com.memetrade.decision.api.SelectionKind CUSTOM =
                com.memetrade.decision.api.SelectionKind.CUSTOM_RULES;
        static final com.memetrade.decision.domain.SelectionRule RULE = new com.memetrade.decision.domain.SelectionRule(
                com.memetrade.decision.domain.SelectionRule.Field.LIQUIDITY,
                com.memetrade.decision.domain.SelectionRule.Operator.GTE,
                new java.math.BigDecimal("60000"));
    }

    private Bot realBot(TokenSelection selection) {
        return new Bot(
                UUID.randomUUID(),
                TenantScope.of(person),
                BOT_NAME,
                StrategyTemplates.ALL.get(0).templateId(),
                StrategyTemplates.ALL.get(0).version(),
                StrategyTemplates.ALL.get(0).defaults(),
                selection,
                Optional.empty(),
                BotStatus.of(BotState.VALIDATED),
                0,
                3,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                NOW,
                NOW,
                4,
                BotMarket.REAL);
    }

    private static IdempotencyKey key() {
        return IdempotencyKey.parse(UUID.randomUUID().toString());
    }
}
