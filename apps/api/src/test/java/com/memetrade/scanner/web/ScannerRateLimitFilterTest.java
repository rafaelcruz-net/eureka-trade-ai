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

    @Test
    void theDetailKeepsItsOwnGroupAndOtherPathsHaveNone() {
        assertThat(route("/api/v1/tokens/solana/FxCommonA1111111111111111111111111111111111/assessment"))
                .contains("assessment");
        assertThat(route("/api/v1/scanner/trends/extra")).isEmpty();
        assertThat(route("/api/v1/scanner")).isEmpty();
    }
}
