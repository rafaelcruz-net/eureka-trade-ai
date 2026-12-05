package com.memetrade.architecture.closerequest;

import com.memetrade.realexecution.api.PositionClose;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4 (test sources only): a class outside the {@code bots} module that asks the REAL
 * execution whether a bot has an open close request. The rule {@code ONLY_BOTS_CALLS_POSITION_CLOSE} must fail on it.
 */
public final class CallingPositionCloseSample {

    private final PositionClose positionClose;

    public CallingPositionCloseSample(PositionClose positionClose) {
        this.positionClose = positionClose;
    }

    public boolean closing(UUID tenantId, UUID botId) {
        return positionClose.hasOpen(tenantId, botId);
    }
}
