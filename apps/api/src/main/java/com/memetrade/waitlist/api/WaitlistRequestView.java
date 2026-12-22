package com.memetrade.waitlist.api;

import java.time.Instant;
import java.util.UUID;

/** One request for an invite. The e-mail is personal data and never appears in {@link #toString()}. */
public record WaitlistRequestView(UUID requestId, String email, Instant requestedAt) {

    @Override
    public String toString() {
        return "WaitlistRequestView[requestId=" + requestId + ", requestedAt=" + requestedAt + "]";
    }
}
