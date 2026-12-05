package com.memetrade.realexecution.api;

/**
 * 261201-bot-delete-discovery U4 (security-design.md SD-3): the origin of a REAL order as the callers of
 * {@link RealExecutionPort#cancelUnsent(CancelScope, RealFailureCode, java.util.Set)} name it, without depending on the
 * barrier: the cycle of a bot, the "vender tudo e sacar" of the person, or a close request of a stopped bot.
 */
public enum RealOrderOrigin {
    BOT,
    USER_LIQUIDATION,
    CLOSE_REQUEST
}
