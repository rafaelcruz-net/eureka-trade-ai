package com.memetrade.pnl.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * 261211-canvas-charts U1 (entities.md PnlSnapshot; BR1.1 to BR1.4, BR4.1): the P&L PAPER of an account in one whole UTC
 * hour, written once and never changed. Only the internal identifiers of the account, the hour, the value and the
 * instant of the write; no personal data. A written UNKNOWN is always {@code PRICE_UNKNOWN}: the other reasons exist
 * only in the read.
 */
public record PnlSnapshot(UUID tenantId, UUID userId, Instant hourStart, SeriesValue value, Instant recordedAt) {

    public PnlSnapshot {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(hourStart, "hourStart");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(recordedAt, "recordedAt");
        if (!hourStart.truncatedTo(ChronoUnit.HOURS).equals(hourStart)) {
            throw new IllegalArgumentException("A snapshot starts at a whole UTC hour");
        }
        if (value instanceof SeriesValue.Unknown unknown
                && unknown.reason() != SeriesValue.UnknownReason.PRICE_UNKNOWN) {
            throw new IllegalArgumentException("A written snapshot is unknown only for PRICE_UNKNOWN");
        }
    }
}
