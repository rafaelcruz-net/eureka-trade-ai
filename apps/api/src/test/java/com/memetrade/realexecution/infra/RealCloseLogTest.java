package com.memetrade.realexecution.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.bots.api.RealBotOwnership;
import com.memetrade.botwallet.api.RealExecutionWallet;
import com.memetrade.botwallet.api.RealOperationMode;
import com.memetrade.botwallet.api.RealWalletInfo;
import com.memetrade.ledger.api.RealCost;
import com.memetrade.ledger.api.RealLedger;
import com.memetrade.ledger.api.RealPosition;
import com.memetrade.realexecution.api.CloseQuantitySource;
import com.memetrade.realexecution.api.PositionExitGuard;
import com.memetrade.riskcontrol.api.GateDecision;
import com.memetrade.riskcontrol.api.RealRiskGate;
import com.memetrade.testsupport.SyntheticIds;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

/**
 * 261201-bot-delete-discovery U4, Step 17 (observability-design.md OD-2; NFR5.5): the log lines of the close requests
 * carry ids, counts and reasons only: never a mint, a quantity, an address, a signature, a key nor the name of a bot.
 * The job runs on doubles of its ports; the lines of the request and of the deletion in the bots are read from their
 * source.
 */
class RealCloseLogTest {

    private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");
    private static final long UNITS = 123_456_789L;
    private static final String MINT = SyntheticIds.mint();
    private static final String BOT_WALLET = SyntheticIds.mint();
    private static final String MAIN_WALLET = SyntheticIds.mint();

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(CloseRequestJob.class);

    private final JdbcCloseItemRepository items = mock(JdbcCloseItemRepository.class);
    private final JdbcRealExecutionStore store = mock(JdbcRealExecutionStore.class);
    private final RealBotOwnership bots = mock(RealBotOwnership.class);
    private final RealExecutionWallet wallets = mock(RealExecutionWallet.class);
    private final RealLedger ledger = mock(RealLedger.class);
    private final RealRiskGate gate = mock(RealRiskGate.class);
    private final JdbcCloseItemRepository.OpenRequest request = new JdbcCloseItemRepository.OpenRequest(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

    @BeforeEach
    void capture() {
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void release() {
        logger.detachAppender(appender);
    }

    @SuppressWarnings("unchecked")
    private CloseRequestJob job(boolean flagsOn) {
        PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        Environment environment = mock(Environment.class);
        when(environment.getProperty(anyString(), eq(Boolean.class), eq(false))).thenReturn(flagsOn);
        ObjectProvider<CloseQuantitySource> sources = mock(ObjectProvider.class);
        when(sources.getIfAvailable())
                .thenReturn((tenant, user, bot, mint) -> new CloseQuantitySource.Quantity.Available(UNITS));
        when(gate.withPersonLock(any(), any(), any())).thenAnswer(call -> ((Supplier<?>) call.getArgument(2)).get());
        when(gate.evaluate(any())).thenReturn(new GateDecision.Approved(UUID.randomUUID(), Optional.empty()));
        when(wallets.wallet(any(), any()))
                .thenReturn(Optional.of(new RealWalletInfo(
                        UUID.randomUUID(), BOT_WALLET, MAIN_WALLET, RealOperationMode.AUTO_FULL, 100, 5_000_000_000L)));
        when(ledger.positions(any(), any()))
                .thenReturn(List.of(new RealPosition(MINT, UNITS, new RealCost.Known(1_000L))));
        when(items.openRequests(anyInt())).thenReturn(List.of(request));
        when(items.claim(any(), any(), anyString(), anyString())).thenReturn(true);
        when(items.lockLeased(any(), any(), anyString(), anyString())).thenReturn(true);
        when(store.insertCloseOrder(any(), any(), anyString(), any())).thenReturn(false);
        return new CloseRequestJob(
                items,
                store,
                sources,
                bots,
                wallets,
                ledger,
                gate,
                (tenant, user, mint) -> PositionExitGuard.ExitRelease.READY,
                mock(RealExecutionEvents.class),
                new CloseRequestMetrics(new SimpleMeterRegistry()),
                mock(AuditEventPublisher.class),
                environment,
                Clock.fixed(NOW, ZoneOffset.UTC),
                manager);
    }

    private static int anyInt() {
        return org.mockito.ArgumentMatchers.anyInt();
    }

    private static JdbcCloseItemRepository.ItemRow open() {
        return new JdbcCloseItemRepository.ItemRow(
                MINT,
                UNITS,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    private static JdbcCloseItemRepository.ItemRow ended(String reason) {
        return new JdbcCloseItemRepository.ItemRow(
                MINT,
                UNITS,
                Optional.of(NOW),
                Optional.of(reason),
                Optional.of(NOW),
                Optional.of(reason),
                Optional.empty(),
                Optional.empty());
    }

    private List<String> lines() {
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    private void assertNothingSecret(List<String> lines) {
        assertThat(lines).isNotEmpty();
        assertThat(lines).allSatisfy(line -> assertThat(line)
                .doesNotContain(MINT)
                .doesNotContain(Long.toString(UNITS))
                .doesNotContain(BOT_WALLET)
                .doesNotContain(MAIN_WALLET)
                .doesNotContain("robo"));
    }

    @Test
    void aWaitThatExpiresAndTheEndOfTheRequestLogOnlyIdsReasonsAndCounts() {
        when(items.items(request.tenantId(), request.requestId()))
                .thenReturn(List.of(open()), List.of(ended("REAL_DISABLED")));
        when(items.waitOrEnd(any(), any(), anyString(), anyString(), any(), any()))
                .thenReturn(true);
        when(items.finish(any(), any(), any(), any())).thenReturn(true);

        job(false).runOnce();

        List<String> lines = lines();
        assertThat(lines).anySatisfy(line -> assertThat(line)
                .contains("wait expired")
                .contains(request.requestId().toString())
                .contains("REAL_DISABLED"));
        assertThat(lines).anySatisfy(line -> assertThat(line)
                .contains("Real close request finished")
                .contains("result=PARTIALLY_FAILED")
                .contains("failed=1"));
        assertNothingSecret(lines);
    }

    @Test
    void anItemOfABotThatIsNotAStoppedRealBotLogsOnlyTheRequest() {
        when(items.items(request.tenantId(), request.requestId())).thenReturn(List.of(open()));
        when(bots.stoppedRealBotOf(any(), any(), any())).thenReturn(false);

        job(true).runOnce();

        assertThat(lines()).anySatisfy(line -> assertThat(line).contains("not a stopped REAL bot"));
        assertNothingSecret(lines());
    }

    @Test
    void aSaleCreatedLogsNothingOfTheSale() {
        when(items.items(request.tenantId(), request.requestId())).thenReturn(List.of(open()));
        when(bots.stoppedRealBotOf(any(), any(), any())).thenReturn(true);
        when(store.insertCloseOrder(any(), any(), anyString(), any())).thenReturn(false);

        job(true).runOnce();

        assertThat(lines()).noneMatch(line -> line.contains(MINT) || line.contains(Long.toString(UNITS)));
    }

    /** The lines of the request and of the deletion of the bots name only ids, reasons and counts. */
    @Test
    void theLinesOfTheRequestAndOfTheDeletionNeverTakeAMintAQuantityAnAddressNorAName() throws Exception {
        Pattern call = Pattern.compile("log\\.(info|warn|debug|error)\\((?s)(.*?)\\);");
        for (String file : List.of(
                "com/memetrade/bots/application/PositionCloseService.java",
                "com/memetrade/bots/application/BotDeletionService.java",
                "com/memetrade/realexecution/infra/CloseRequestJob.java")) {
            String code = Files.readString(Path.of("src", "main", "java").resolve(file), StandardCharsets.UTF_8);
            Matcher matcher = call.matcher(code);
            int lines = 0;
            while (matcher.find()) {
                lines++;
                String arguments = matcher.group(2).toLowerCase(java.util.Locale.ROOT);
                assertThat(arguments)
                        .as(file + ": " + matcher.group(2))
                        .doesNotContain("mint")
                        .doesNotContain("units")
                        .doesNotContain("address")
                        .doesNotContain("signature")
                        .doesNotContain(".name()")
                        .doesNotContain("key");
            }
            assertThat(lines).as(file).isGreaterThan(0);
        }
    }
}
