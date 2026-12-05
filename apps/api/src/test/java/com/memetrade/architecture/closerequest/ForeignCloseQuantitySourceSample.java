package com.memetrade.architecture.closerequest;

import com.memetrade.realexecution.api.CloseQuantitySource;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4 (test sources only): an implementation of {@link CloseQuantitySource} outside the
 * {@code bots} module, as the REAL execution must never get the quantity of a bot from. The rule
 * {@code ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE} must fail on it.
 */
public final class ForeignCloseQuantitySourceSample implements CloseQuantitySource {

    @Override
    public Quantity available(UUID tenantId, UUID userId, UUID botId, String mint) {
        return new Quantity.Available(1);
    }
}
