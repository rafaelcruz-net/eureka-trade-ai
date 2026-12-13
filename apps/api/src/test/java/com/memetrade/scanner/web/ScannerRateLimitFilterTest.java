package com.memetrade.scanner.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * 261211-canvas-charts U2, Step 9 (NFR4.3): the trend is mapped to the group {@code scanner} of the list by its exact
 * normalised path; other paths keep their group or none.
 */
class ScannerRateLimitFilterTest {

    private static Optional<String> route(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRequestURI(path);
        return ScannerRateLimitFilter.route(request);
    }

    @Test
    void theTrendAndTheListShareTheGroupScanner() {
        assertThat(route("/api/v1/scanner/trends")).contains("scanner");
        assertThat(route("/api/v1/scanner/tokens")).contains("scanner");
    }

    /** 261211-canvas-charts U3 (NFR4.3): the price series of the detail shares the group of the list and the trend. */
    @Test
    void thePriceSeriesSharesTheGroupScannerAndOnlyItsExactShapeMatches() {
        assertThat(route("/api/v1/tokens/solana/FxCommonA1111111111111111111111111111111111/price-history"))
                .contains("scanner");
        assertThat(route("/api/v1/tokens/solana/price-history")).isEmpty();
        assertThat(route("/api/v1/tokens/solana/x/price-history/extra")).isEmpty();
    }

    /**
     * 261211-canvas-charts U3 (NFR8.6, security-design.md): the label {@code window} of a 429 is the raw value only when
     * it is exactly one of the three windows; absent, empty, repeated or long values are {@code none}.
     */
    @Test
    void theWindowLabelIsOneOfTheThreeWindowsOrNone() {
        assertThat(ScannerMetrics.windowLabel(new String[] {"1h"})).isEqualTo("1h");
        assertThat(ScannerMetrics.windowLabel(new String[] {"4h"})).isEqualTo("4h");
        assertThat(ScannerMetrics.windowLabel(new String[] {"1D"})).isEqualTo("1D");
        assertThat(ScannerMetrics.windowLabel(null)).isEqualTo("none");
        assertThat(ScannerMetrics.windowLabel(new String[] {""})).isEqualTo("none");
        assertThat(ScannerMetrics.windowLabel(new String[] {"1h", "1h"})).isEqualTo("none");
        assertThat(ScannerMetrics.windowLabel(new String[] {"1d"})).isEqualTo("none");
        assertThat(ScannerMetrics.windowLabel(new String[] {"x".repeat(10_000)}))
                .isEqualTo("none");
    }

    @Test
    void theDetailKeepsItsOwnGroupAndOtherPathsHaveNone() {
        assertThat(route("/api/v1/tokens/solana/FxCommonA1111111111111111111111111111111111/assessment"))
                .contains("assessment");
        assertThat(route("/api/v1/scanner/trends/extra")).isEmpty();
        assertThat(route("/api/v1/scanner")).isEmpty();
    }
}
