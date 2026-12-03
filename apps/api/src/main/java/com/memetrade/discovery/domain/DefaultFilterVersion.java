package com.memetrade.discovery.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * One immutable version of the default filter of the automatic discovery (261201-bot-delete-discovery U1, BR3.1,
 * entities.md DefaultFilterVersion). Every bound is inclusive: liquidity, 24 h volume, holders and age are minimums,
 * the risk score a maximum. US$ values are exact decimals.
 */
public record DefaultFilterVersion(
        int version,
        BigDecimal liquidityMin,
        BigDecimal volume24hMin,
        int holdersMin,
        int ageMinutesMin,
        int riskScoreMax,
        int riskWeightSetVersion,
        String createdBy,
        Instant createdAt) {

    public DefaultFilterVersion {
        Objects.requireNonNull(liquidityMin, "liquidityMin");
        Objects.requireNonNull(volume24hMin, "volume24hMin");
        Objects.requireNonNull(createdBy, "createdBy");
        Objects.requireNonNull(createdAt, "createdAt");
        if (version < 1
                || liquidityMin.signum() < 0
                || volume24hMin.signum() < 0
                || holdersMin < 0
                || ageMinutesMin < 0
                || riskScoreMax < 0
                || riskScoreMax > 100) {
            throw new IllegalArgumentException("A default filter version has its values out of their domain");
        }
    }
}
