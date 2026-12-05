package com.memetrade.realexecution.api;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4, contract C9 (owner U4; the only caller is the {@code bots} module, ArchUnit
 * {@code ONLY_BOTS_CALLS_POSITION_CLOSE}): the items of a close request of a stopped REAL bot and their situation.
 * Tenant, person and bot always come from the authentication of the caller and the bot row read with them, never from
 * a request body; every read filters by them (SD-1).
 */
public interface PositionClose {

    /** One position of the request: the mint and the quantity of the bot read at the request (BR1.5). */
    record Item(String mint, long plannedBaseUnits) {
        public Item {
            Objects.requireNonNull(mint, "mint");
            if (plannedBaseUnits < 1) {
                throw new IllegalArgumentException("an item of a close request plans at least 1 base unit");
            }
        }
    }

    /**
     * BR1.5, BR1.6: records one item per mint of the request {@code requestId}, in the transaction of the caller
     * ({@code MANDATORY}), which also records the request and the new version of the bot. The sales are created later
     * by the job of the closing, one per item, with the key {@code requestId + ':' + mint}.
     *
     * @throws org.springframework.transaction.IllegalTransactionStateException without an active transaction
     */
    void requestClose(UUID tenantId, UUID userId, UUID botId, UUID requestId, List<Item> items);

    /**
     * BR1.9: the situation of the request, computed from its items and their orders; empty when the request is not of
     * this tenant and this bot (the route answers 404, NFR3.2).
     */
    Optional<CloseRequestStatus> status(UUID tenantId, UUID botId, UUID requestId);

    /**
     * BR1.3, BR4.1, BR4.4: the bot has a request with a position still closing (an item without end whose sale is not
     * final yet). Read in the transaction of the caller when there is one (under the lock of the bot), by index.
     */
    boolean hasOpen(UUID tenantId, UUID botId);

    /**
     * Review iteration 1, finding 3 (F6 "Ver encerramento"): the id of the open request of {@link #hasOpen}, so the
     * screen follows it after a reload and the 409 {@code CLOSE_REQUEST_ALREADY_OPEN} names it; empty when there is
     * none or the bot is not of this tenant.
     */
    Optional<UUID> openRequest(UUID tenantId, UUID botId);
}
