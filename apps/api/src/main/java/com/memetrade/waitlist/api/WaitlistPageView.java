package com.memetrade.waitlist.api;

import java.util.List;
import java.util.Optional;

/**
 * One page of the list.
 *
 * @param nextCursor opaque, points at the last request of this page; empty on the last page
 */
public record WaitlistPageView(List<WaitlistRequestView> items, Optional<String> nextCursor) {

    public WaitlistPageView {
        items = List.copyOf(items);
    }
}
