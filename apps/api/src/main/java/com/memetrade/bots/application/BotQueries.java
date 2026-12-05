package com.memetrade.bots.application;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotLimits;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.decision.infra.JdbcDecisionRepository;
import com.memetrade.identity.api.Principal;
import java.util.Optional;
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

    public BotQueries(
            JdbcBotRepository bots,
            JdbcDecisionRepository decisions,
            CycleSelectionHistory history,
            com.memetrade.realexecution.api.PositionClose positionClose) {
        this.bots = bots;
        this.decisions = decisions;
        this.history = history;
        this.positionClose = positionClose;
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
    public record BotList(JdbcBotRepository.BotPage page, long activeCount, long matchingCount, long totalCount) {}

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
        return new BotList(
                bots.list(scope, state, market, cursor, limit),
                bots.countActive(scope),
                bots.count(scope, state, market),
                bots.count(scope, Optional.empty(), Optional.empty()));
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
