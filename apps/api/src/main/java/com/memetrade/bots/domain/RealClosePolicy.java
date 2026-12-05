package com.memetrade.bots.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 261201-bot-delete-discovery U4 (rules.md BR1.5, BR2.2): what a close request of a stopped REAL bot includes, from the
 * positions of the bot read at the request. Pure: no infrastructure.
 *
 * <ul>
 *   <li>a position being sold (own quantity, nothing available) refuses the request: {@link Plan.OrderInProgress};
 *   <li>no open position refuses it: {@link Plan.NoOpenPositions};
 *   <li>else one item per open mint, with the quantity available now, in the order of the mint.
 * </ul>
 */
public final class RealClosePolicy {

    private RealClosePolicy() {}

    /** One position of the request: the mint and the quantity to sell. */
    public record PlannedItem(String mint, long plannedBaseUnits) {
        public PlannedItem {
            Objects.requireNonNull(mint, "mint");
            if (plannedBaseUnits < 1) {
                throw new IllegalArgumentException("a planned item sells at least 1 base unit");
            }
        }
    }

    /** What the request does with the positions of the bot. */
    public sealed interface Plan {

        record Items(List<PlannedItem> items) implements Plan {
            public Items {
                items = List.copyOf(items);
            }
        }

        record NoOpenPositions() implements Plan {}

        record OrderInProgress() implements Plan {}
    }

    /** BR1.5. */
    public static Plan plan(List<RealHolding> holdings) {
        List<RealHolding> open = holdings.stream().filter(RealHolding::open).toList();
        if (open.stream().anyMatch(holding -> holding.availableBaseUnits() == 0)) {
            return new Plan.OrderInProgress();
        }
        if (open.isEmpty()) {
            return new Plan.NoOpenPositions();
        }
        return new Plan.Items(open.stream()
                .sorted(Comparator.comparing(RealHolding::mint))
                .map(holding -> new PlannedItem(holding.mint(), holding.availableBaseUnits()))
                .toList());
    }

    /** BR2.2: how many positions of the bot are open (the {@code openPositions} of the refusal of a deletion). */
    public static int openPositions(List<RealHolding> holdings) {
        return (int) holdings.stream().filter(RealHolding::open).count();
    }
}
