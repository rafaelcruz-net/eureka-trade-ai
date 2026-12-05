package com.memetrade.riskcontrol.api;

/**
 * 261113-trading-real-bot U3 (entities.md OrderIntent, BR1.1): who asks for a REAL order. {@code BOT} is the cycle of a
 * bot (buy or sell); {@code USER_LIQUIDATION} is the "vender tudo e sacar" of the person (sell only), which passes the
 * pauses USER, DAILY_LOSS, ADMIN and UPSTREAM and stops only on KILL_SWITCH and DIVERGENCE.
 *
 * <p>261201-bot-delete-discovery U4 (BR3.1, SD-3): {@code CLOSE_REQUEST} is the sale of one position of a stopped REAL
 * bot asked by the person ("Encerrar posições", sell only). It is treated like the liquidation, without the kill switch
 * and without the release: it stops only on DIVERGENCE, RESTORE and RESTORE_CHECK_PENDING.
 */
public enum OrderOrigin {
    BOT,
    USER_LIQUIDATION,
    CLOSE_REQUEST
}
