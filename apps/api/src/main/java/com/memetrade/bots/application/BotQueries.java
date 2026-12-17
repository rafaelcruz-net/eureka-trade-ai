package com.memetrade.bots.application;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotLimits;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.LastOrderMetrics;
import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.decision.infra.JdbcDecisionRepository;
import com.memetrade.identity.api.Principal;
import com.memetrade.ledger.api.LedgerReadModel;
import com.memetrade.realexecution.api.RealExecutionPort;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The reads of C4 (BR6.1, BR6.2): the bots of the person, one bot with its draft and limits, and its decisions. Every
 * read is filtered by the tenant and the person of the token (NFR5.1); another person's bot is not found.
 */
@Service
public class BotQueries {

    private final JdbcBotRepository bots;
    private final JdbcDecisionRepository decisions;
    private final CycleSelectionHistory history;

    private final com.memetrade.realexecution.api.PositionClose positionClose;
    private final LedgerReadModel ledger;
    private final RealExecutionPort realOrders;
    private final LastOrderMetrics lastOrderMetrics;

    public BotQueries(
            JdbcBotRepository bots,
            JdbcDecisionRepository decisions,
            CycleSelectionHistory history,
            com.memetrade.realexecution.api.PositionClose positionClose,
            LedgerReadModel ledger,
            RealExecutionPort realOrders,
            LastOrderMetrics lastOrderMetrics) {
        this.bots = bots;
        this.decisions = decisions;
        this.history = history;
        this.positionClose = positionClose;
        this.ledger = ledger;
        this.realOrders = realOrders;
        this.lastOrderMetrics = lastOrderMetrics;
    }

    /**
     * One bot of the person with the limits in force (or the draft limits before VALIDATED) and, for a REAL bot, its
     * open close request (261201-bot-delete-discovery U4, review iteration 1, finding 3: the screen follows it after a
     * reload).
     */
    public record BotDetail(Bot bot, Optional<BotLimits> limits, Optional<UUID> openCloseRequestId) {

        public BotDetail(Bot bot, Optional<BotLimits> limits) {
            this(bot, limits, Optional.empty());
        }
    }

    /**
     * @param matchingCount 261121-paper-real-unico U3 (BR1.5): the bots of the person that pass the filters of the page
     * @param totalCount 261121-paper-real-unico U3 (BR1.3): every bot of the person, without state nor market
     */
    public record BotList(
            JdbcBotRepository.BotPage page,
            long activeCount,
            long matchingCount,
            long totalCount,
            Map<UUID, BotLastOrderView> lastOrders) {

        public BotList(JdbcBotRepository.BotPage page, long activeCount, long matchingCount, long totalCount) {
            this(page, activeCount, matchingCount, totalCount, Map.of());
        }

        /** 261216-web-canvas-fidelity U2 (BR2.2): the last order of a bot of the page; NONE when it never operated. */
        public BotLastOrderView lastOrderOf(UUID botId) {
            return lastOrders.getOrDefault(botId, BotLastOrderView.NONE);
        }
    }

    public BotList list(Principal person, Optional<BotState> state, Optional<String> cursor, int limit) {
        return list(person, state, Optional.empty(), cursor, limit);
    }

    /**
     * 261121-paper-real-unico U3 (BR1.2, BR1.3, BR1.5, NFR1.2, NFR1.10): the page with the market as one more filter, and
     * the two counts, read in the same read-only transaction; no lock.
     *
     * @param market {@code PAPER} or {@code REAL}; empty for both
     */
    @Transactional(readOnly = true)
    public BotList list(
            Principal person, Optional<BotState> state, Optional<String> market, Optional<String> cursor, int limit) {
        TenantScope scope = TenantScope.of(person);
        JdbcBotRepository.BotPage page = bots.list(scope, state, market, cursor, limit);
        Map<UUID, BotLastOrderView> lastOrders = lastOrders(person, page.items());
        return new BotList(
                page,
                bots.countActive(scope),
                bots.count(scope, state, market),
                bots.count(scope, Optional.empty(), Optional.empty()),
                lastOrders);
    }

    /**
     * 261216-web-canvas-fidelity U2 (C1, C3; BR2.1 to BR2.3; NFR8.4, NFR8.7): the last order of every bot of the page,
     * at most one batch read per mode and only when the page has bots of that mode, through the public interfaces of
     * the ledger and of the REAL execution, with the tenant and the person of the token. A read that failed makes every
     * bot of that mode UNKNOWN (logged and counted); the list still answers.
     */
    private Map<UUID, BotLastOrderView> lastOrders(Principal person, List<Bot> page) {
        Set<UUID> paper = new HashSet<>();
        Set<UUID> real = new HashSet<>();
        for (Bot bot : page) {
            (bot.real() ? real : paper).add(bot.botId());
        }
        Map<UUID, BotLastOrderView> last = new HashMap<>();
        if (!paper.isEmpty()) {
            switch (ledger.lastPaperExecutionByBot(person.tenantId(), person.userId(), paper)) {
                case com.memetrade.ledger.api.LastOrderRead.Available found ->
                    found.lastAt().forEach((botId, at) -> last.put(botId, BotLastOrderView.at(at)));
                case com.memetrade.ledger.api.LastOrderRead.Unavailable failed -> {
                    lastOrderMetrics.unknown("PAPER", failed.code());
                    paper.forEach(botId -> last.put(botId, BotLastOrderView.UNKNOWN));
                }
            }
        }
        if (!real.isEmpty()) {
            switch (realOrders.lastConfirmedRealOrderByBot(person.tenantId(), person.userId(), real)) {
                case com.memetrade.realexecution.api.LastOrderRead.Available found ->
                    found.lastAt().forEach((botId, at) -> last.put(botId, BotLastOrderView.at(at)));
                case com.memetrade.realexecution.api.LastOrderRead.Unavailable failed -> {
                    lastOrderMetrics.unknown("REAL", failed.code());
                    real.forEach(botId -> last.put(botId, BotLastOrderView.UNKNOWN));
                }
            }
        }
        return last;
    }

    /**
     * One bot of the person. 261201-bot-delete-discovery U2 (BR4.2, SD-1): a bot marked as deleted is not found, like
     * any unknown id, and nothing is audited (the reads of the bot below follow the same rule).
     */
    public BotDetail get(Principal person, UUID botId) {
        Bot bot = bots.findNotDeleted(botId, TenantScope.of(person)).orElseThrow(BotNotFoundException::new);
        Optional<BotLimits> limits = bot.currentLimitsVersion()
                .flatMap(version -> bots.limits(botId, version))
                .or(bot::draftLimits);
        Optional<UUID> openClose = bot.real() ? positionClose.openRequest(person.tenantId(), botId) : Optional.empty();
        return new BotDetail(bot, limits, openClose);
    }

    /**
     * 261201-bot-delete-discovery U1 (C1, US1.2): a bot of the person and the record of its last cycle, empty before
     * the first one.
     */
    public record LastCycleView(Bot bot, Optional<CycleSelectionHistory.LastCycle> lastCycle) {}

    /**
     * 261201-bot-delete-discovery U1 (C1, US1.2, NFR3.3; security-design.md SD-1): the filter and the tokens of the
     * last cycle of a bot of the person; a bot of another person or tenant is not found (404, the same answer as an
     * unknown id). Both reads filter by the tenant of the token.
     */
    @Transactional(readOnly = true)
    public LastCycleView lastCycle(Principal person, UUID botId) {
        Bot bot = bots.findNotDeleted(botId, TenantScope.of(person)).orElseThrow(BotNotFoundException::new);
        return new LastCycleView(bot, history.lastCycle(botId, person.tenantId()));
    }

    public JdbcDecisionRepository.DecisionPage decisions(
            Principal person, UUID botId, Optional<String> cursor, int limit) {
        bots.findNotDeleted(botId, TenantScope.of(person)).orElseThrow(BotNotFoundException::new);
        return decisions.page(botId, person.tenantId(), person.userId(), cursor, limit);
    }
}
