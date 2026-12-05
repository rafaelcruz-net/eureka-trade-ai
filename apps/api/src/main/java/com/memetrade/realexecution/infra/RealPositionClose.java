package com.memetrade.realexecution.infra;

import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.PositionClose;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 261201-bot-delete-discovery U4 (contract C9): {@link PositionClose} over the items of the REAL execution. The items
 * are written in the transaction of the request of the bots module; the situation is computed from the items and the
 * orders (BR1.9), filtered by tenant, bot and request (NFR3.2).
 */
@Service
public class RealPositionClose implements PositionClose {

    private final JdbcCloseItemRepository items;
    private final Clock clock;

    public RealPositionClose(JdbcCloseItemRepository items, Clock clock) {
        this.items = items;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void requestClose(UUID tenantId, UUID userId, UUID botId, UUID requestId, List<Item> requested) {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(botId, "botId");
        Objects.requireNonNull(requestId, "requestId");
        if (requested.isEmpty()) {
            throw new IllegalArgumentException("a close request has at least one position");
        }
        items.insertItems(tenantId, userId, botId, requestId, requested, clock.instant());
    }

    @Override
    public Optional<CloseRequestStatus> status(UUID tenantId, UUID botId, UUID requestId) {
        List<JdbcCloseItemRepository.ItemRow> rows = items.items(tenantId, botId, requestId);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(CloseRequestStatus.of(
                requestId,
                rows.stream().map(JdbcCloseItemRepository.ItemRow::facts).toList()));
    }

    @Override
    public boolean hasOpen(UUID tenantId, UUID botId) {
        return items.hasOpen(tenantId, botId);
    }

    @Override
    public Optional<UUID> openRequest(UUID tenantId, UUID botId) {
        return items.openRequest(tenantId, botId);
    }
}
