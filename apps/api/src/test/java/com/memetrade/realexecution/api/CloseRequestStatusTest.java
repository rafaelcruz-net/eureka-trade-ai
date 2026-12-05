package com.memetrade.realexecution.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.realexecution.api.CloseRequestStatus.ItemFacts;
import com.memetrade.realexecution.api.CloseRequestStatus.PositionStatus;
import com.memetrade.realexecution.api.CloseRequestStatus.RequestStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * 261201-bot-delete-discovery U4, Step 7, written BEFORE the code (rules.md BR1.9; reliability-design.md RD-3): the
 * situation of each position and of the request is computed from the items and the orders, never stored. Every branch
 * of the computation is covered.
 */
class CloseRequestStatusTest {

    private static final UUID REQUEST = UUID.randomUUID();

    private static ItemFacts withOrder(String mint, RealOrderState state, String code) {
        return new ItemFacts(mint, Optional.empty(), Optional.empty(), Optional.of(state), Optional.ofNullable(code));
    }

    private static ItemFacts ended(String mint, String reason) {
        return new ItemFacts(mint, Optional.of(reason), Optional.empty(), Optional.empty(), Optional.empty());
    }

    private static ItemFacts waiting(String mint, Optional<String> waitReason) {
        return new ItemFacts(mint, Optional.empty(), waitReason, Optional.empty(), Optional.empty());
    }

    private static CloseRequestStatus.Position position(ItemFacts facts) {
        return CloseRequestStatus.positionOf(facts);
    }

    @Test
    void aConfirmedSaleIsClosedWithoutReason() {
        assertThat(position(withOrder("A", RealOrderState.CONFIRMED, null)))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.CLOSED, Optional.empty()));
    }

    @Test
    void nothingToSellCountsAsSold() {
        assertThat(position(ended("A", "NOTHING_TO_SELL")))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.CLOSED, Optional.empty()));
    }

    @Test
    void aSaleWithoutRouteIsNoRoute() {
        assertThat(position(withOrder("A", RealOrderState.FAILED, "NO_ROUTE")))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.NO_ROUTE, Optional.of("NO_ROUTE")));
    }

    @Test
    void aSaleFailedWithAnotherCodeOrCancelledIsFailedWithTheCodeOfTheOrder() {
        assertThat(position(withOrder("A", RealOrderState.FAILED, "SIGNING_REFUSED")))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.FAILED, Optional.of("SIGNING_REFUSED")));
        assertThat(position(withOrder("A", RealOrderState.CANCELLED, "LIQUIDATION")))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.FAILED, Optional.of("LIQUIDATION")));
        assertThat(position(withOrder("A", RealOrderState.CANCELLED, "MODE_LOWERED"))
                        .status())
                .isEqualTo(PositionStatus.FAILED);
    }

    @Test
    void anItemEndedByAWaitIsFailedWithItsReason() {
        assertThat(position(ended("A", "REAL_DISABLED")))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.FAILED, Optional.of("REAL_DISABLED")));
        assertThat(position(ended("A", "OTHER_SALE_IN_PROGRESS")).failureReason())
                .contains("OTHER_SALE_IN_PROGRESS");
    }

    @ParameterizedTest
    @EnumSource(
            value = RealOrderState.class,
            names = {"PROPOSED", "QUOTED", "SIGNED", "SENT", "AMBIGUOUS"})
    void aSaleInProgressOrAmbiguousKeepsThePositionClosing(RealOrderState state) {
        assertThat(position(withOrder("A", state, null)).status()).isEqualTo(PositionStatus.CLOSING);
    }

    @Test
    void anItemWithoutOrderNorEndIsClosingWithTheReasonOfItsWaitIfAny() {
        assertThat(position(waiting("A", Optional.empty())))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.CLOSING, Optional.empty()));
        assertThat(position(waiting("A", Optional.of("REAL_DISABLED"))))
                .isEqualTo(new CloseRequestStatus.Position("A", PositionStatus.CLOSING, Optional.of("REAL_DISABLED")));
    }

    @Test
    void theRequestIsOpenWhileAnyPositionIsClosing() {
        CloseRequestStatus status = CloseRequestStatus.of(
                REQUEST,
                List.of(withOrder("B", RealOrderState.CONFIRMED, null), withOrder("A", RealOrderState.SENT, null)));

        assertThat(status.status()).isEqualTo(RequestStatus.OPEN);
        assertThat(status.positions())
                .extracting(CloseRequestStatus.Position::mint)
                .containsExactly("A", "B");
    }

    @Test
    void theRequestIsCompletedWhenEveryPositionIsClosedNothingToSellIncluded() {
        CloseRequestStatus status = CloseRequestStatus.of(
                REQUEST, List.of(withOrder("A", RealOrderState.CONFIRMED, null), ended("B", "NOTHING_TO_SELL")));

        assertThat(status.status()).isEqualTo(RequestStatus.COMPLETED);
        assertThat(status.requestId()).isEqualTo(REQUEST);
    }

    @Test
    void theRequestIsPartiallyFailedWhenNothingIsClosingAndSomethingFailedOrHadNoRoute() {
        assertThat(CloseRequestStatus.of(
                                REQUEST,
                                List.of(
                                        withOrder("A", RealOrderState.CONFIRMED, null),
                                        withOrder("B", RealOrderState.FAILED, "NO_ROUTE")))
                        .status())
                .isEqualTo(RequestStatus.PARTIALLY_FAILED);
        assertThat(CloseRequestStatus.of(REQUEST, List.of(ended("A", "EXIT_GUARD_WAIT")))
                        .status())
                .isEqualTo(RequestStatus.PARTIALLY_FAILED);
        assertThat(CloseRequestStatus.of(
                                REQUEST,
                                List.of(
                                        withOrder("A", RealOrderState.FAILED, "NO_ROUTE"),
                                        withOrder("B", RealOrderState.AMBIGUOUS, null)))
                        .status())
                .as("an AMBIGUOUS sale keeps the request OPEN")
                .isEqualTo(RequestStatus.OPEN);
    }

    @Test
    void theCountsOfTheEndAreTakenFromThePositions() {
        CloseRequestStatus status = CloseRequestStatus.of(
                REQUEST,
                List.of(
                        withOrder("A", RealOrderState.CONFIRMED, null),
                        ended("B", "NOTHING_TO_SELL"),
                        withOrder("C", RealOrderState.FAILED, "NO_ROUTE"),
                        withOrder("D", RealOrderState.CANCELLED, "LIQUIDATION")));

        assertThat(status.count(PositionStatus.CLOSED)).isEqualTo(2);
        assertThat(status.count(PositionStatus.NO_ROUTE)).isEqualTo(1);
        assertThat(status.count(PositionStatus.FAILED)).isEqualTo(1);
        assertThat(status.count(PositionStatus.CLOSING)).isZero();
    }

    /** Review iteration 1, finding 2: every position carries the quantity planned at the request, whatever its fate. */
    @Test
    void eachPositionCarriesItsPlannedQuantity() {
        CloseRequestStatus status = CloseRequestStatus.of(
                REQUEST,
                List.of(
                        new ItemFacts(
                                "B",
                                Optional.empty(),
                                Optional.empty(),
                                Optional.of(RealOrderState.CONFIRMED),
                                Optional.empty(),
                                9_007_199_254_740_993L),
                        new ItemFacts(
                                "A",
                                Optional.of("POSITIONS_UNAVAILABLE"),
                                Optional.empty(),
                                Optional.empty(),
                                Optional.empty(),
                                7L)));

        assertThat(status.positions())
                .extracting(CloseRequestStatus.Position::mint, CloseRequestStatus.Position::plannedBaseUnits)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("A", 7L),
                        org.assertj.core.groups.Tuple.tuple("B", 9_007_199_254_740_993L));
        assertThat(status.positions().get(0).status()).isEqualTo(PositionStatus.FAILED);
        assertThat(status.positions().get(1).status()).isEqualTo(PositionStatus.CLOSED);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> new CloseRequestStatus.Position("A", PositionStatus.CLOSED, Optional.empty(), -1L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
