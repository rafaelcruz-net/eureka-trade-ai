package com.memetrade.realexecution.api;

import java.util.Objects;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4, contract C9 (BR2.1, SD-2): the quantity of one REAL bot in one mint, declared by the
 * REAL execution and implemented by the {@code bots} module only (ArchUnit
 * {@code ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE}) with the read of the P&L REAL ({@code pnl.api.RealBotHoldings}),
 * so the REAL execution never depends on the P&L. Called OUTSIDE any transaction, before the sale of an item is created.
 */
@FunctionalInterface
public interface CloseQuantitySource {

    /**
     * The base units of {@code mint} the bot may sell now ({@code availableTokenBaseUnits}: its own quantity minus its
     * open sales); {@link Quantity.Available} with 0 when it holds nothing of it; {@link Quantity.Unavailable} when the
     * read failed, never a quantity of zero in its place.
     */
    Quantity available(UUID tenantId, UUID userId, UUID botId, String mint);

    /** The answer of the read: available with the quantity, or unavailable with the reason. */
    sealed interface Quantity permits Quantity.Available, Quantity.Unavailable {

        record Available(long baseUnits) implements Quantity {
            public Available {
                if (baseUnits < 0) {
                    throw new IllegalArgumentException("a quantity is never negative");
                }
            }
        }

        record Unavailable(String reason) implements Quantity {
            public Unavailable {
                Objects.requireNonNull(reason, "reason");
            }
        }
    }
}
