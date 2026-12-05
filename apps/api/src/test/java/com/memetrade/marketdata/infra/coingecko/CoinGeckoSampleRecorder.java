package com.memetrade.marketdata.infra.coingecko;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.infra.coingecko.CoinGeckoSample.Replay;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 261201-bot-delete-discovery U5, Step 17 (FR3.5; BR5.1, BR5.2; security-design.md SD-6): the MANUAL recording of the
 * sample of the CoinGecko listing, run only by {@code scripts/record-coingecko-sample.sh} on the machine of the founder.
 *
 * <p>Out of the suite by default twice: the name does not match the test patterns of Surefire ({@code *Test}), and the
 * class runs only with the mandatory property {@code -Dcoingecko.sample.record=true}. The key is read ONLY from the
 * environment ({@code COINGECKO_API_KEY}, the {@code .env} of the founder) and travels only in the header of each call;
 * the file keeps the public bodies, the routes, the paths and the time of the recording. The same calls as the
 * collector: new and trending pools, the prices in batches of 30, then the details (holders and the creation of the
 * main pool) of every token. At the end it runs the filter version 1 over the sample and prints the coverage of each
 * field, which the founder reads before the invitations.
 */
@EnabledIfSystemProperty(named = "coingecko.sample.record", matches = "true")
class CoinGeckoSampleRecorder {

    private static final Logger log = LoggerFactory.getLogger(CoinGeckoSampleRecorder.class);

    private static final String NETWORK = "solana";
    private static final int MAX_TOKENS = 50;
    private static final int PRICE_BATCH = 30;
    /** A pause between calls, well inside the limits of the plan. */
    private static final long PAUSE_MS = 400;

    @Test
    void recordTheSampleAndShowTheCoverage() throws Exception {
        String key = System.getenv("COINGECKO_API_KEY");
        assertThat(key)
                .as("COINGECKO_API_KEY in the environment (.env of the founder)")
                .isNotBlank();
        String baseUrl = System.getenv().getOrDefault("COINGECKO_BASE_URL", "https://pro-api.coingecko.com/api/v3");
        CoinGeckoSample.RecordingHttp http = new CoinGeckoSample.RecordingHttp(baseUrl, key);
        Instant recordedAt = Instant.now();

        Set<String> mints = new LinkedHashSet<>();
        collect(http.newPools(NETWORK), mints);
        pause();
        collect(http.trendingPools(NETWORK), mints);
        List<String> tokens = new ArrayList<>(mints).subList(0, Math.min(MAX_TOKENS, mints.size()));
        for (int from = 0; from < tokens.size(); from += PRICE_BATCH) {
            pause();
            http.tokenPrices(NETWORK, tokens.subList(from, Math.min(tokens.size(), from + PRICE_BATCH)));
        }
        for (String mint : tokens) {
            pause();
            http.tokenInfo(NETWORK, mint);
            pause();
            http.tokenPools(NETWORK, mint);
        }
        CoinGeckoSample.write(CoinGeckoSample.FILE, recordedAt, http.recorded());

        Replay replay = CoinGeckoSample.replay(CoinGeckoSample.FILE);
        log.info(
                "CoinGecko sample recorded: tokens={}, passingVersionOne={}",
                replay.tokens().size(),
                replay.selection().selected().size());
        for (MarketField field : replay.coverage().keySet()) {
            log.info(
                    "Coverage of {}: {} of {} tokens known",
                    field,
                    replay.coverage().get(field),
                    replay.tokens().size());
        }
    }

    /** The base tokens of a pools answer (the same reading as the collector: {@code included[].attributes.address}). */
    private static void collect(JsonNode pools, Set<String> mints) {
        for (JsonNode included : pools.path("included")) {
            String address = included.path("attributes").path("address").asText("");
            if (!address.isEmpty()) {
                mints.add(address);
            }
        }
    }

    private static void pause() throws InterruptedException {
        Thread.sleep(PAUSE_MS);
    }
}
