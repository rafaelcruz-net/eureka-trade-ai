package com.memetrade.marketdata.infra.coingecko;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.infra.coingecko.CoinGeckoSample.Replay;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U5, Step 17 (FR3.5, AC5.3.1; BR5.1, BR5.2; NFR3.12, NFR7.2; security-design.md SD-6,
 * reliability-design.md RD-6): the recorded sample of the CoinGecko listing goes through the reader of the collector
 * and the selection of the discovery with the default filter version 1, and at least one token passes; the file holds no
 * key. No network: the sample is a file.
 *
 * <p>PENDING FILE: it lives in {@code apps/api/src/test/pending/coingecko/} (outside the sources Maven compiles) until
 * the founder records the sample. {@code scripts/record-coingecko-sample.sh} copies it to
 * {@code apps/api/src/test/java/com/memetrade/marketdata/infra/coingecko/} after the recording and runs it; the founder
 * commits the test together with {@code coingecko-sample.json}, so the CI never runs it without the sample and never
 * skips it in silence. From then on it is part of the unit command of the Unit.
 */
@Tag("u5-admin-filter")
class CoinGeckoSampleFilterTest {

    @Test
    void atLeastOneTokenOfTheSamplePassesTheVersionOneAndTheCoverageIsRecorded() throws Exception {
        Replay replay = CoinGeckoSample.replay(CoinGeckoSample.FILE);

        assertThat(replay.tokens()).as("tokens read from the sample").isNotEmpty();
        assertThat(replay.selection().selected())
                .as("tokens of the sample that pass the default filter version 1 (BR5.1)")
                .isNotEmpty()
                .allSatisfy(token -> assertThat(token.fields()).doesNotContainKey(MarketField.PRICE));
        for (MarketField field : replay.coverage().keySet()) {
            System.out.printf(
                    "Coverage of %s: %d of %d tokens known%n",
                    field, replay.coverage().get(field), replay.tokens().size());
        }
    }

    @Test
    void theSampleHoldsNoKeyNorItsHeader() throws Exception {
        String sample = Files.readString(CoinGeckoSample.FILE, StandardCharsets.UTF_8);

        assertThat(sample)
                .doesNotContainIgnoringCase(CoinGeckoSample.KEY_HEADER)
                .doesNotContainIgnoringCase("x-cg-demo-api-key")
                .doesNotContainPattern("CG-[A-Za-z0-9]{20,}")
                .doesNotContain("\r\n");
        String key = System.getenv("COINGECKO_API_KEY");
        if (key != null && !key.isBlank()) {
            assertThat(sample).doesNotContain(key);
        }
    }
}
