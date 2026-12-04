package com.memetrade.bots.worker;

import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotMarket;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.marketdata.api.MarketListingQuery;
import com.memetrade.riskcontrol.api.RealRiskGate;
import com.memetrade.shared.config.ProcessRole;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The read of the selection BEFORE the cycle transaction (261201-bot-delete-discovery U1; performance-design.md PD-2,
 * PD-5; NFR4.5, NFR4.6, NFR4.8, NFR5.7), as the owner, in a transaction of its own, read only, with a
 * {@code statement_timeout} of {@code memetrade.discovery.selection-read-timeout} (1 s):
 *
 * <ol>
 *   <li>the row of the bot without any row lock (its kind, rules and mints);
 *   <li>for DISCOVERY, the default filter in force ({@link DefaultFilterQuery#current()}, one read by key);
 *   <li>261201-bot-delete-discovery U3 (BR2.1, BR2.5; SD-3): ONLY for a REAL bot in discovery, the block list of the
 *       REAL ({@link RealRiskGate#blockedSolanaMints()}, only the mints), in a step of its own between the filter and
 *       the candidates;
 *   <li>when there are rules (of the filter or of the bot), the candidates filtered in the database, without the
 *       blocked mints and with how many of them passed (BR2.2); a TOKENS bot without rules reads nothing.
 * </ol>
 *
 * The read stops at the first step that fails, and the state is the one of that step (BR2.4): {@code FILTER_UNAVAILABLE},
 * {@code BLOCKLIST_UNAVAILABLE} or {@code LISTING_UNAVAILABLE}. A failure or the deadline gives
 * {@link SelectionSnapshot.Unavailable}; it never reaches the write transaction, so that one is never aborted by it, and
 * it is never thrown.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class DiscoverySelectionReader {

    private static final Logger log = LoggerFactory.getLogger(DiscoverySelectionReader.class);

    private final JdbcBotRepository bots;
    private final DefaultFilterQuery filters;
    private final CycleMarketReader market;
    private final RealRiskGate realRisk;
    private final JdbcClient jdbc;
    private final Clock clock;
    private final TransactionTemplate transactions;
    private final long timeoutMillis;

    public DiscoverySelectionReader(
            JdbcBotRepository bots,
            DefaultFilterQuery filters,
            CycleMarketReader market,
            RealRiskGate realRisk,
            JdbcClient jdbc,
            Clock clock,
            PlatformTransactionManager manager,
            @Value("${memetrade.discovery.selection-read-timeout:1s}") Duration timeout) {
        this.bots = bots;
        this.filters = filters;
        this.market = market;
        this.realRisk = realRisk;
        this.jdbc = jdbc;
        this.clock = clock;
        this.timeoutMillis = Math.max(1, timeout.toMillis());
        this.transactions = new TransactionTemplate(manager);
        this.transactions.setReadOnly(true);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /** The snapshot of {@code bot}; empty when the bot is not found for its owner (the cycle skips it anyway). */
    public Optional<SelectionSnapshot> read(BotRef bot) {
        Optional<Bot> row;
        try {
            row = transactions.execute(status -> {
                applyTimeout();
                return bots.find(bot.botId(), bot.scope());
            });
        } catch (RuntimeException failure) {
            log.warn(
                    "Discovery selection unavailable: botId={}, reason={}, exceptionClass={}",
                    bot.botId(),
                    SelectionStatus.LISTING_UNAVAILABLE,
                    failure.getClass().getSimpleName());
            return Optional.empty();
        }
        return row.map(this::read);
    }

    /** PD-2 for a bot already read; {@code Unavailable} on any failure of the filter or of the listing. */
    SelectionSnapshot read(Bot bot) {
        TokenSelection selection = bot.selection();
        SelectionSnapshot.Fingerprint print = SelectionSnapshot.Fingerprint.of(selection);
        Instant now = clock.instant();
        Optional<DefaultFilterQuery.DefaultFilter> filter = Optional.empty();
        if (selection.kind() == SelectionKind.DISCOVERY) {
            try {
                filter = Optional.of(transactions.execute(status -> {
                    applyTimeout();
                    return filters.current();
                }));
            } catch (RuntimeException failure) {
                return unavailable(bot, print, SelectionStatus.FILTER_UNAVAILABLE, failure);
            }
        }
        Set<String> blocked = Set.of();
        if (readsBlockList(bot)) {
            try {
                blocked = transactions.execute(status -> {
                    applyTimeout();
                    return realRisk.blockedSolanaMints();
                });
            } catch (RuntimeException failure) {
                return unavailable(bot, print, SelectionStatus.BLOCKLIST_UNAVAILABLE, failure);
            }
        }
        List<SelectionRule> rules = filter.map(DiscoverySelectionReader::rules).orElse(selection.rules());
        MarketListingQuery.CandidateSelection candidates = new MarketListingQuery.CandidateSelection(List.of(), 0);
        if (!rules.isEmpty()) {
            Set<String> excluded = blocked;
            try {
                candidates = transactions.execute(status -> {
                    applyTimeout();
                    return market.candidates(rules, now, excluded);
                });
            } catch (RuntimeException failure) {
                return unavailable(bot, print, SelectionStatus.LISTING_UNAVAILABLE, failure);
            }
        }
        return new SelectionSnapshot.Read(
                print,
                filter.map(DefaultFilterQuery.DefaultFilter::version),
                filter.map(DiscoverySelectionReader::riskScoreMax),
                rules,
                candidates.tokens(),
                now,
                candidates.excludedCount());
    }

    /** BR2.5, NFR2.1: only a REAL bot in discovery reads the block list; the PAPER never reaches it. */
    private static boolean readsBlockList(Bot bot) {
        return bot.market() == BotMarket.REAL && bot.selection().kind() == SelectionKind.DISCOVERY;
    }

    /** The five rules of the default filter as selection rules of the decision. */
    static List<SelectionRule> rules(DefaultFilterQuery.DefaultFilter filter) {
        return filter.rules().stream()
                .map(rule -> new SelectionRule(
                        SelectionRule.Field.valueOf(rule.field().name()),
                        SelectionRule.Operator.valueOf(rule.operator().name()),
                        rule.value()))
                .toList();
    }

    private static Integer riskScoreMax(DefaultFilterQuery.DefaultFilter filter) {
        return filter.rules().stream()
                .filter(rule -> rule.field() == DefaultFilterQuery.Field.RISK_SCORE)
                .map(rule -> rule.value().intValueExact())
                .findFirst()
                .orElseThrow();
    }

    private void applyTimeout() {
        jdbc.sql("set local statement_timeout = " + timeoutMillis).update();
    }

    private static SelectionSnapshot unavailable(
            Bot bot, SelectionSnapshot.Fingerprint print, SelectionStatus reason, RuntimeException failure) {
        log.warn(
                "Discovery selection unavailable: botId={}, reason={}, exceptionClass={}",
                bot.botId(),
                reason,
                failure.getClass().getSimpleName());
        return new SelectionSnapshot.Unavailable(print, reason);
    }
}
