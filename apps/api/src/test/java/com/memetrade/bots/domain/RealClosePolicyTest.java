package com.memetrade.bots.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 9, written BEFORE the code (rules.md BR1.5, BR2.2): what a close request of a
 * stopped REAL bot includes, from the positions of the bot read at the request. A position is open with 1 base unit or
 * more (no dust threshold); a position being sold (own quantity but nothing available) refuses the request; each open
 * mint becomes one item with the quantity available now.
 */
class RealClosePolicyTest {

    private static RealHolding holding(String mint, long own, long available) {
        return new RealHolding(mint, own, available);
    }

    @Test
    void eachOpenMintBecomesOneItemWithTheQuantityAvailableNow() {
        RealClosePolicy.Plan plan = RealClosePolicy.plan(List.of(holding("B", 500, 500), holding("A", 30, 20)));

        assertThat(plan)
                .isEqualTo(new RealClosePolicy.Plan.Items(
                        List.of(new RealClosePolicy.PlannedItem("A", 20), new RealClosePolicy.PlannedItem("B", 500))));
    }

    @Test
    void oneBaseUnitIsAnOpenPosition() {
        assertThat(RealClosePolicy.plan(List.of(holding("A", 1, 1))))
                .isEqualTo(new RealClosePolicy.Plan.Items(List.of(new RealClosePolicy.PlannedItem("A", 1))));
        assertThat(RealClosePolicy.openPositions(List.of(holding("A", 1, 0), holding("B", 0, 0))))
                .isEqualTo(1);
    }

    @Test
    void withoutAnyOpenPositionTheRequestIsRefusedAsNoOpenPositions() {
        assertThat(RealClosePolicy.plan(List.of(holding("A", 0, 0))))
                .isEqualTo(new RealClosePolicy.Plan.NoOpenPositions());
        assertThat(RealClosePolicy.plan(List.of())).isEqualTo(new RealClosePolicy.Plan.NoOpenPositions());
    }

    @Test
    void aPositionBeingSoldRefusesTheRequestAsOrderInProgress() {
        assertThat(RealClosePolicy.plan(List.of(holding("A", 10, 10), holding("B", 5, 0))))
                .isEqualTo(new RealClosePolicy.Plan.OrderInProgress());
    }

    @Test
    void aHoldingIsNeverNegativeNorAvailableAboveItsOwnQuantity() {
        assertThatThrownBy(() -> holding("A", -1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> holding("A", 1, 2)).isInstanceOf(IllegalArgumentException.class);
    }
}
