package com.memetrade.scanner.domain;

import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.riskassessment.api.AssessmentResult;
import java.util.Objects;

/**
 * One scanner line (C2 ScannerRow): the four market fields resolved between the sources (with divergence), the age,
 * the coverage of the 5 fields (price, liquidity, 24 h volume, holders and age) and the risk summary. Since
 * 261211-canvas-charts U2 (BR1.7), also the 24 h change of the token, always present (KNOWN or UNKNOWN with reason).
 */
public record ScannerRow(
        String chain,
        String mint,
        String symbol,
        String name,
        int coverageInformed,
        int coverageTotal,
        ResolvedField price,
        ResolvedField liquidity,
        ResolvedField volume24h,
        ResolvedField holders,
        MarketValue ageMinutes,
        AssessmentResult risk,
        PriceChange change24h) {

    public ScannerRow {
        Objects.requireNonNull(change24h, "change24h");
    }

    /** The same line with the 24 h change read after the list (BR1.2). */
    public ScannerRow withChange24h(PriceChange change) {
        return new ScannerRow(
                chain,
                mint,
                symbol,
                name,
                coverageInformed,
                coverageTotal,
                price,
                liquidity,
                volume24h,
                holders,
                ageMinutes,
                risk,
                change);
    }
}
