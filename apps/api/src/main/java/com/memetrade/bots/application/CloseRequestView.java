package com.memetrade.bots.application;

import com.memetrade.realexecution.api.CloseRequestStatus;
import java.util.List;
import java.util.UUID;

/**
 * 261201-bot-delete-discovery U4 (contract C2/C4 {@code CloseRequest}; entities.md CloseRequestView): the request as the
 * routes answer it, computed from the items and the orders (BR1.9). {@code failureReason} is the code of the sale or
 * the reason of the item, untranslated (the screen translates it), null when there is none; {@code botVersion} is the
 * new version of the bot after the request (null on the read).
 */
public record CloseRequestView(UUID requestId, String status, List<PositionView> positions, Long botVersion) {

    public CloseRequestView {
        positions = List.copyOf(positions);
    }

    /**
     * One position of the request; {@code plannedBaseUnits} is the quantity planned at the request, in base units, as
     * text (exact; review iteration 1, finding 2).
     */
    public record PositionView(String mint, String status, String failureReason, String plannedBaseUnits) {}

    static CloseRequestView of(CloseRequestStatus status, Long botVersion) {
        return new CloseRequestView(
                status.requestId(),
                status.status().name(),
                status.positions().stream()
                        .map(position -> new PositionView(
                                position.mint(),
                                position.status().name(),
                                position.failureReason().orElse(null),
                                Long.toString(position.plannedBaseUnits())))
                        .toList(),
                botVersion);
    }
}
