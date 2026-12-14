package com.memetrade.scanner.domain;

import com.memetrade.marketdata.api.MarketListingQuery.Filters;
import com.memetrade.marketdata.api.MarketListingQuery.SortField;
import com.memetrade.marketdata.api.MarketListingQuery.SortOrder;
import com.memetrade.marketdata.api.MarketListingQuery.TokenSearch;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * A validated request of the scanner list (BR2.7): filters, order, page size, the cursor of the next page and, since
 * 261213-canvas-fidelity U2 (C1, BR1.6), the token search.
 */
public record ScannerQuery(
        Filters filters,
        SortField sort,
        SortOrder order,
        Optional<String> cursor,
        int limit,
        Optional<TokenSearch> search) {

    public ScannerQuery {
        search = search == null ? Optional.empty() : search;
    }

    /** The request of today, without a token search (C2: the signature is kept). */
    public ScannerQuery(Filters filters, SortField sort, SortOrder order, Optional<String> cursor, int limit) {
        this(filters, sort, order, cursor, limit, Optional.empty());
    }

    /**
     * Default direction when {@code order} is not given: AGE ascending (youngest first), RISK_SCORE ascending (lowest
     * risk first), the other fields descending (largest first).
     */
    public static SortOrder defaultOrder(SortField sort) {
        return sort == SortField.AGE || sort == SortField.RISK_SCORE ? SortOrder.ASC : SortOrder.DESC;
    }

    /**
     * Summary of the filters, kept in the cursor: a cursor of another query is refused (BR2.7). With a search
     * (261213-canvas-fidelity U2, BR1.6, NFR8.6) the prefix goes in lower case and the mint with its own case; without
     * one the text, and so the digest, is the one of today, byte for byte.
     */
    public String filtersDigest() {
        String canonical = "minLiquidity=" + text(filters.minLiquidity())
                + "|maxAgeMinutes="
                + filters.maxAgeMinutes().map(String::valueOf).orElse("")
                + "|minVolume24h=" + text(filters.minVolume24h())
                + "|minHolders=" + text(filters.minHolders())
                + "|maxRiskScore=" + filters.maxRiskScore().map(String::valueOf).orElse("")
                + "|sourceId=" + filters.sourceId().orElse("")
                + search.map(s -> "|search=" + s.symbolPrefix().toLowerCase(Locale.ROOT) + "|mint="
                                + s.mint().orElse(""))
                        .orElse("");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 is required by the Java platform", unavailable);
        }
    }

    private static String text(Optional<BigDecimal> value) {
        return value.map(v -> v.stripTrailingZeros().toPlainString()).orElse("");
    }
}
