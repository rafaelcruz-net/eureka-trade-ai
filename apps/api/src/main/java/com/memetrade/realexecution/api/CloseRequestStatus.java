package com.memetrade.realexecution.api;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4 (contract C2/C9 {@code CloseRequest}; rules.md BR1.9): the situation of a close request
 * and of each of its positions, computed from the items and their orders, never stored.
 *
 * <ul>
 *   <li>CLOSED: the sale CONFIRMED, or the item ended with NOTHING_TO_SELL (counts as sold);
 *   <li>NO_ROUTE: the sale FAILED with NO_ROUTE;
 *   <li>FAILED: the sale FAILED with another code, CANCELLED, or the item ended with another reason;
 *   <li>CLOSING: everything else (an item without sale nor end, or a sale PROPOSED to SENT or AMBIGUOUS).
 * </ul>
 *
 * The request is OPEN while a position is CLOSING, COMPLETED when every position is CLOSED, else PARTIALLY_FAILED. The
 * {@code failureReason} is the code of the sale ({@link RealFailureCode}, untranslated) or the reason of the item (its
 * end, or the wait in progress of a CLOSING item).
 */
public record CloseRequestStatus(UUID requestId, RequestStatus status, List<Position> positions) {

    public enum RequestStatus {
        OPEN,
        COMPLETED,
        PARTIALLY_FAILED
    }

    public enum PositionStatus {
        CLOSING,
        CLOSED,
        FAILED,
        NO_ROUTE
    }

    /** The reason of an item that ended without a sale and counts as sold. */
    public static final String NOTHING_TO_SELL = "NOTHING_TO_SELL";

    private static final Set<RealOrderState> FINAL_FAILURES = Set.of(RealOrderState.FAILED, RealOrderState.CANCELLED);

    public CloseRequestStatus {
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(status, "status");
        positions = List.copyOf(positions);
    }

    /**
     * One position of the request, with its situation, the reason of its failure or of its wait and (review iteration
     * 1, finding 2) the quantity of the bot planned at the request, in base units.
     */
    public record Position(String mint, PositionStatus status, Optional<String> failureReason, long plannedBaseUnits) {
        public Position {
            Objects.requireNonNull(mint, "mint");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(failureReason, "failureReason");
            if (plannedBaseUnits < 0) {
                throw new IllegalArgumentException("a planned quantity is never negative");
            }
        }

        /** A position without its planned quantity (0), for the computation of the situation alone. */
        public Position(String mint, PositionStatus status, Optional<String> failureReason) {
            this(mint, status, failureReason, 0L);
        }

        Position planned(long baseUnits) {
            return new Position(mint, status, failureReason, baseUnits);
        }
    }

    /**
     * What the computation reads of one item: its end, its wait, and the state and code of its sale, if it has one.
     *
     * @param endReason the reason recorded when the item ended without a sale
     * @param waitReason the reason of the last wait of an item without sale
     * @param orderState the state of the sale of the item ({@code requestId:mint})
     * @param orderFailureCode the failure code of that sale
     */
    public record ItemFacts(
            String mint,
            Optional<String> endReason,
            Optional<String> waitReason,
            Optional<RealOrderState> orderState,
            Optional<String> orderFailureCode,
            long plannedBaseUnits) {
        public ItemFacts {
            Objects.requireNonNull(mint, "mint");
            Objects.requireNonNull(endReason, "endReason");
            Objects.requireNonNull(waitReason, "waitReason");
            Objects.requireNonNull(orderState, "orderState");
            Objects.requireNonNull(orderFailureCode, "orderFailureCode");
        }

        /** The facts without the planned quantity (0). */
        public ItemFacts(
                String mint,
                Optional<String> endReason,
                Optional<String> waitReason,
                Optional<RealOrderState> orderState,
                Optional<String> orderFailureCode) {
            this(mint, endReason, waitReason, orderState, orderFailureCode, 0L);
        }
    }

    /** BR1.9: the situation of the request from the facts of its items; the positions in the order of the mint. */
    public static CloseRequestStatus of(UUID requestId, List<ItemFacts> items) {
        List<Position> positions = items.stream()
                .map(CloseRequestStatus::positionOf)
                .sorted(Comparator.comparing(Position::mint))
                .toList();
        RequestStatus status;
        if (positions.stream().anyMatch(position -> position.status() == PositionStatus.CLOSING)) {
            status = RequestStatus.OPEN;
        } else if (positions.stream().allMatch(position -> position.status() == PositionStatus.CLOSED)) {
            status = RequestStatus.COMPLETED;
        } else {
            status = RequestStatus.PARTIALLY_FAILED;
        }
        return new CloseRequestStatus(requestId, status, positions);
    }

    /** BR1.9: the situation of one position, with its planned quantity. */
    public static Position positionOf(ItemFacts item) {
        return situationOf(item).planned(item.plannedBaseUnits());
    }

    private static Position situationOf(ItemFacts item) {
        if (item.orderState().isPresent()) {
            RealOrderState state = item.orderState().get();
            if (state == RealOrderState.CONFIRMED) {
                return new Position(item.mint(), PositionStatus.CLOSED, Optional.empty());
            }
            if (FINAL_FAILURES.contains(state)) {
                boolean noRoute = state == RealOrderState.FAILED
                        && item.orderFailureCode()
                                .filter(RealFailureCode.NO_ROUTE.name()::equals)
                                .isPresent();
                return new Position(
                        item.mint(),
                        noRoute ? PositionStatus.NO_ROUTE : PositionStatus.FAILED,
                        item.orderFailureCode());
            }
            return new Position(item.mint(), PositionStatus.CLOSING, Optional.empty());
        }
        if (item.endReason().isPresent()) {
            return NOTHING_TO_SELL.equals(item.endReason().get())
                    ? new Position(item.mint(), PositionStatus.CLOSED, Optional.empty())
                    : new Position(item.mint(), PositionStatus.FAILED, item.endReason());
        }
        return new Position(item.mint(), PositionStatus.CLOSING, item.waitReason());
    }

    /** How many positions are in {@code status} (the log and the event of the end, OD-2). */
    public long count(PositionStatus status) {
        return positions.stream()
                .filter(position -> position.status() == status)
                .count();
    }
}
