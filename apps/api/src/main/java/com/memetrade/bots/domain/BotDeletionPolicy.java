package com.memetrade.bots.domain;

import com.memetrade.bots.api.BotState;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntSupplier;

/**
 * 261201-bot-delete-discovery U2 (rules.md BR1.2 to BR1.5, BR2.1, BR2.3, BR3.1): the rules of the deletion of a bot.
 * Pure: no infrastructure, the instant comes from the injectable clock of the caller and the open PAPER positions are
 * read lazily, only when the rules need them. The order is the one of the flow F1: an existing mark first (BR2.3), then
 * REAL (BR1.4, without reading positions), then the state (BR1.2), then the open positions (BR1.2, BR1.5), then the
 * draft that never operated (BR1.3), else the mark (BR2.1).
 */
public final class BotDeletionPolicy {

    private BotDeletionPolicy() {}

    /**
     * @param openPaperPositions the PAPER positions OPEN or CLOSE_PENDING of the bot, read only when needed
     * @param now the instant of the injectable clock (UTC)
     * @param undoWindow the window of the undo ({@code memetrade.bots.deletion.undo-window}, 15 s by default)
     */
    public static DeletionOutcome decide(
            DeletionFacts facts, IntSupplier openPaperPositions, Instant now, Duration undoWindow) {
        return decide(facts, openPaperPositions, RealDeletionFacts.none(), now, undoWindow);
    }

    /**
     * 261201-bot-delete-discovery U4 (BR4.1, BR4.2): the same rules for both modes. A REAL bot never reads the PAPER
     * positions; stopped or validated, it is refused with CLOSE_PENDING (a close request is selling its positions), then
     * ORDER_IN_PROGRESS, then OPEN_POSITION (with the count of its open REAL positions), else it follows the U2 (the
     * draft that never operated is really deleted, any other is marked). The refusal REAL_DELETE_NOT_AVAILABLE of the U2
     * is gone.
     *
     * @param real the facts of a REAL bot ({@link RealDeletionFacts#none()} for a PAPER bot)
     */
    public static DeletionOutcome decide(
            DeletionFacts facts,
            IntSupplier openPaperPositions,
            RealDeletionFacts real,
            Instant now,
            Duration undoWindow) {
        Objects.requireNonNull(facts, "facts");
        Objects.requireNonNull(openPaperPositions, "openPaperPositions");
        Objects.requireNonNull(real, "real");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(undoWindow, "undoWindow");
        if (facts.mark().isPresent()) {
            DeletionFacts.ExistingMark mark = facts.mark().get();
            return new DeletionOutcome.Marked(mark.deletedAt(), mark.undoDeadline(), facts.state(), true);
        }
        IntSupplier openPositions = facts.market() == BotMarket.REAL ? () -> 0 : openPaperPositions;
        if (facts.market() == BotMarket.REAL && facts.state() != BotState.DRAFT) {
            Optional<DeletionOutcome> refused = realRefusal(facts.state(), real);
            if (refused.isPresent()) {
                return refused.get();
            }
        }
        return byStateAndPositions(facts, openPositions, now, undoWindow);
    }

    /** BR4.1: the refusals of a REAL bot that is stopped or validated; the other states follow the U2. */
    private static Optional<DeletionOutcome> realRefusal(BotState state, RealDeletionFacts real) {
        if (state != BotState.STOPPED && state != BotState.VALIDATED) {
            return Optional.empty();
        }
        if (real.closePending()) {
            return Optional.of(refusedByState(DeletionRefusal.Reason.CLOSE_PENDING, state, real.openPositions()));
        }
        if (real.orderInProgress()) {
            return Optional.of(refusedByState(DeletionRefusal.Reason.ORDER_IN_PROGRESS, state, real.openPositions()));
        }
        if (real.openPositions() > 0) {
            return Optional.of(refusedByState(DeletionRefusal.Reason.OPEN_POSITION, state, real.openPositions()));
        }
        return Optional.empty();
    }

    /** The rules of the U2 (BR1.2, BR1.3, BR1.5, BR2.1) by state and open positions. */
    private static DeletionOutcome byStateAndPositions(
            DeletionFacts facts, IntSupplier openPaperPositions, Instant now, Duration undoWindow) {
        switch (facts.state()) {
            case ACTIVE -> {
                return refusedByState(DeletionRefusal.Reason.STATE_ACTIVE, facts.state(), 0);
            }
            case PAUSED -> {
                return refusedByState(DeletionRefusal.Reason.STATE_PAUSED, facts.state(), 0);
            }
            case CLOSING_PENDING -> {
                // BR1.5: the positions are being closed automatically; the dialog says how many are left.
                return refusedByState(
                        DeletionRefusal.Reason.STATE_CLOSING_PENDING,
                        facts.state(),
                        Math.max(0, openPaperPositions.getAsInt()));
            }
            case DRAFT, VALIDATED, STOPPED -> {
                // BR1.2: may be deleted when no position is open.
            }
        }
        int open = openPaperPositions.getAsInt();
        if (open > 0) {
            return refusedByState(DeletionRefusal.Reason.OPEN_POSITION, facts.state(), open);
        }
        if (facts.state() == BotState.DRAFT && !facts.hasLimitsVersion() && !facts.hasOrders()) {
            return new DeletionOutcome.HardDeleted();
        }
        return new DeletionOutcome.Marked(now, now.plus(undoWindow), facts.state(), false);
    }

    /** BR3.1: the undo is accepted until the deadline recorded in the mark, inclusive; never a recomputed deadline. */
    public static boolean undoAllowed(Instant undoDeadline, Instant now) {
        return !now.isAfter(undoDeadline);
    }

    /**
     * C5 (BR7.1): the kind of deletion the list and the screen of the bot show. A draft without a version of limits
     * never had an order (an order needs an ACTIVE bot, which always has limits), so the positions and the orders are not
     * read here; the deletion checks everything again under the lock.
     */
    public static DeletionKind kindOf(BotMarket market, BotState state, boolean hasLimitsVersion) {
        // 261201-bot-delete-discovery U4 (BR4.2): a REAL bot follows the same kinds; its positions, its close request
        // and its orders are checked by the deletion itself.
        Objects.requireNonNull(market, "market");
        return switch (state) {
            case ACTIVE, PAUSED, CLOSING_PENDING -> DeletionKind.REFUSED;
            case DRAFT -> hasLimitsVersion ? DeletionKind.MARK : DeletionKind.HARD_DELETE;
            case VALIDATED, STOPPED -> DeletionKind.MARK;
        };
    }

    private static DeletionOutcome refusedByState(DeletionRefusal.Reason reason, BotState state, int openPositions) {
        return refused(DeletionRefusal.Code.BOT_DELETE_NOT_ALLOWED, reason, state, openPositions);
    }

    private static DeletionOutcome refused(
            DeletionRefusal.Code code, DeletionRefusal.Reason reason, BotState state, int openPositions) {
        return new DeletionOutcome.Refused(new DeletionRefusal(code, reason, state, openPositions));
    }
}
