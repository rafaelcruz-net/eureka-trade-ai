package com.memetrade.scanner.web;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * 261211-canvas-charts U3 (NFR4.4; security-design.md "Uma só regra de entrada"): THE rule of a token received by the
 * routes of the charts of the scanner, the trend ({@link ScannerTrendsController}) and the price series
 * ({@link TokenPriceHistoryController}), never copied: a known chain (today only {@code solana}, the chains of
 * {@code ScannerRow.chain}) and a Base58 mint of 32 to 44 characters. The {@code AssessmentController} keeps its own
 * pattern in this Unit.
 */
final class TokenInput {

    /** The chains of {@code ScannerRow.chain}; today only {@code solana}. */
    static final Set<String> KNOWN_CHAINS = Set.of("solana");

    private static final Pattern MINT = Pattern.compile("[1-9A-HJ-NP-Za-km-z]{32,44}");

    private TokenInput() {}

    static boolean knownChain(String chain) {
        return chain != null && KNOWN_CHAINS.contains(chain);
    }

    static boolean validMint(String mint) {
        return mint != null && MINT.matcher(mint).matches();
    }
}
