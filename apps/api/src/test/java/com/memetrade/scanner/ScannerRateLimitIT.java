package com.memetrade.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.AuthFlow;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestWallet;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** The real limit of 60 per person and route through the filter chain (NFR6.3, Step 12). */
@Tag("u4")
@TestPropertySource(properties = "memetrade.scanner.rate-limit-per-minute=60")
class ScannerRateLimitIT extends AbstractPostgresIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private io.micrometer.core.instrument.MeterRegistry meters;

    private String token;

    @BeforeEach
    void signIn() throws Exception {
        TestWallet wallet = TestWallet.generate();
        TestAccounts.betaUser(jdbc, wallet.address());
        AuthFlow auth = new AuthFlow(mvc, json);
        token = auth.accessToken(auth.login(wallet));
    }

    @Test
    void theSixtyFirstListInAMinuteIs429WithRetryAfterAndRateLimited() throws Exception {
        for (int i = 0; i < 60; i++) {
            assertThat(list(token).getStatus()).as("request %d", i + 1).isNotEqualTo(429);
        }

        MockHttpServletResponse refused = list(token);

        assertThat(refused.getStatus()).isEqualTo(429);
        assertThat(refused.getHeader("Retry-After")).isEqualTo("60");
        assertThat(json.readTree(refused.getContentAsString()).get("code").asText())
                .isEqualTo("RATE_LIMITED");
        assertThat(refused.getContentAsString()).doesNotContain("60 ").contains("correlationId");
        clock.advance(Duration.ofSeconds(60));
        assertThat(list(token).getStatus()).isNotEqualTo(429);
    }

    @Test
    void theDetailHasItsOwnCounter() throws Exception {
        for (int i = 0; i < 60; i++) {
            list(token);
        }

        assertThat(mvc.perform(get("/api/v1/tokens/solana/FxCommonA1111111111111111111111111111111111/assessment")
                                .header("Authorization", "Bearer " + token))
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isNotEqualTo(429);
    }

    @Test
    void withoutASessionTheAnswerIs401AndNothingIsCounted() throws Exception {
        for (int i = 0; i < 70; i++) {
            assertThat(mvc.perform(get("/api/v1/scanner/tokens"))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .isEqualTo(401);
        }

        assertThat(list(token).getStatus()).isNotEqualTo(429);
    }

    /**
     * 261211-canvas-charts U2 (NFR4.3, NFR8.1): the trend shares the group scanner with the list, one bucket of 60 reads
     * per person; only a 429 on the path of the trend counts as a rate-limited read of the trend.
     */
    @Test
    void theListAndTheTrendShareTheSixtyReadsAndOnlyTheTrendCountsItsOwn429() throws Exception {
        double trendLimited =
                meters.counter("scanner.trend.reads", "result", "rate_limited").count();
        for (int i = 0; i < 30; i++) {
            assertThat(list(token).getStatus()).as("list %d", i + 1).isNotEqualTo(429);
            assertThat(trend(token).getStatus()).as("trend %d", i + 1).isNotEqualTo(429);
        }

        MockHttpServletResponse refusedTrend = trend(token);
        MockHttpServletResponse refusedList = list(token);

        assertThat(refusedTrend.getStatus()).isEqualTo(429);
        assertThat(refusedTrend.getHeader("Retry-After")).isNotBlank();
        assertThat(json.readTree(refusedTrend.getContentAsString()).get("code").asText())
                .isEqualTo("RATE_LIMITED");
        assertThat(refusedList.getStatus()).isEqualTo(429);
        assertThat(meters.counter("scanner.trend.reads", "result", "rate_limited")
                        .count())
                .isEqualTo(trendLimited + 1);
    }

    @Test
    void aTrendWithoutASessionIs401AndIsNeverCounted() throws Exception {
        for (int i = 0; i < 70; i++) {
            assertThat(mvc.perform(get("/api/v1/scanner/trends").param("tokens", TREND_TOKEN))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .isEqualTo(401);
        }

        assertThat(trend(token).getStatus()).isNotEqualTo(429);
    }

    /**
     * 261211-canvas-charts U3 (NFR4.3, NFR8.6): the list, the trend and the price series share the 60 reads of the
     * group scanner; a 429 of the series counts {@code charts_price_reads_total{result="rate_limited"}} with the window
     * label taken from the exact raw value, {@code none} for an absent, empty, repeated or long one.
     */
    @Test
    void theListTheTrendAndThePriceSeriesShareTheSixtyReadsAndThe429LabelsTheWindow() throws Exception {
        double oneHour = priceLimited("1h");
        double none = priceLimited("none");
        for (int i = 0; i < 20; i++) {
            assertThat(list(token).getStatus()).as("list %d", i + 1).isNotEqualTo(429);
            assertThat(trend(token).getStatus()).as("trend %d", i + 1).isNotEqualTo(429);
            assertThat(series(token, "1h").getStatus()).as("series %d", i + 1).isNotEqualTo(429);
        }

        MockHttpServletResponse refused = series(token, "1h");
        series(token, null);
        series(token, "");
        mvc.perform(get(SERIES_PATH).param("window", "1h", "1h").header("Authorization", "Bearer " + token));
        series(token, "y".repeat(2_000));

        assertThat(refused.getStatus()).isEqualTo(429);
        assertThat(refused.getHeader("Retry-After")).isNotBlank();
        assertThat(list(token).getStatus()).isEqualTo(429);
        assertThat(priceLimited("1h")).isEqualTo(oneHour + 1);
        assertThat(priceLimited("none")).isEqualTo(none + 4);
    }

    @Test
    void aPriceSeriesWithoutASessionIs401AndIsNeverCounted() throws Exception {
        for (int i = 0; i < 70; i++) {
            assertThat(series(null, "1h").getStatus()).isEqualTo(401);
        }

        assertThat(series(token, "1h").getStatus()).isNotEqualTo(429);
    }

    private static final String SERIES_PATH =
            "/api/v1/tokens/solana/FxCommonA1111111111111111111111111111111111/price-history";

    private double priceLimited(String window) {
        return meters.counter("charts.price.reads", "result", "rate_limited", "window", window)
                .count();
    }

    private MockHttpServletResponse series(String bearer, String window) throws Exception {
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request = get(SERIES_PATH);
        if (window != null) {
            request = request.param("window", window);
        }
        if (bearer != null) {
            request = request.header("Authorization", "Bearer " + bearer);
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private static final String TREND_TOKEN = "solana:FxCommonA1111111111111111111111111111111111";

    private MockHttpServletResponse trend(String bearer) throws Exception {
        return mvc.perform(get("/api/v1/scanner/trends")
                        .param("tokens", TREND_TOKEN)
                        .header("Authorization", "Bearer " + bearer))
                .andReturn()
                .getResponse();
    }

    private MockHttpServletResponse list(String bearer) throws Exception {
        return mvc.perform(get("/api/v1/scanner/tokens").header("Authorization", "Bearer " + bearer))
                .andReturn()
                .getResponse();
    }
}
