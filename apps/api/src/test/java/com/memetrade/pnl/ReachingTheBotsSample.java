package com.memetrade.pnl;

import com.memetrade.bots.domain.BotMarket;

/**
 * 261201-bot-delete-discovery U2 (test sources only): a class of the {@code pnl} that reaches a class of the
 * {@code bots} other than {@code bots.api.BotOwnership}. {@code PnlViewsArchitectureTest.PNL_SEES_ONLY_BOT_OWNERSHIP}
 * must fail on it.
 */
public final class ReachingTheBotsSample {

    private ReachingTheBotsSample() {}

    public static String market() {
        return BotMarket.PAPER.name();
    }
}
