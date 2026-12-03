package com.memetrade.bots.worker;

import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.shared.config.ProcessRole;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
 *   <li>when there are rules (of the filter or of the bot), the candidates filtered in the database; a TOKENS bot
 *       without rules reads nothing.
 * </ol>
 *
 * A failure or the deadline gives {@link SelectionSnapshot.Unavailable}; it never reaches the write transaction, so that
 * one is never aborted by it, and it is never thrown.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class DiscoverySelectionReader {

    private static final Logger log = LoggerFactory.getLogger(DiscoverySelectionReader.class);

    private final JdbcBotRepository bots;
    private final DefaultFilterQuery filters;
    private final CycleMarketReader market;
    private final JdbcClient jdbc;
    private final Clock clock;
    private final TransactionTemplate transactions;
    private final long timeoutMillis;

    public DiscoverySelectionReader(
            JdbcBotRepository bots,
            DefaultFilterQuery filters,
            CycleMarketReader market,
            JdbcClient jdbc,
            Clock clock,
            PlatformTransactionManager manager,
            @Value("${memetrade.discovery.selection-read-timeout:1s}") Duration timeout) {
        this.bots = bots;
        this.filters = filters;
        this.market = market;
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
        List<SelectionRule> rules = filter.map(DiscoverySelectionReader::rules).orElse(selection.rules());
        List<ListedToken> candidates = List.of();
        if (!rules.isEmpty()) {
            try {
                candidates = transactions.execute(status -> {
                    applyTimeout();
                    return market.candidates(rules, now);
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
                candidates,
                now);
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
