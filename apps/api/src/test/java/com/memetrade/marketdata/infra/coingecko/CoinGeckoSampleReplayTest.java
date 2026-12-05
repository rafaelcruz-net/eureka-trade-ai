package com.memetrade.marketdata.infra.coingecko;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.infra.coingecko.CoinGeckoSample.Call;
import com.memetrade.marketdata.infra.coingecko.CoinGeckoSample.Replay;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 261201-bot-delete-discovery U5, Step 17 (BR5.1, BR5.2; reliability-design.md RD-6): the machinery of the sample of the
 * CoinGecko listing, proven on a SYNTHETIC sample (the mints of {@link CoinGeckoFixtures}, never real ones), so the
 * test of the real sample, committed later by the founder, starts from a working reader. Three tokens: one passes the
 * filter version 1, one is below the liquidity of the version 1, and one has no holders (unknown, never zero).
 */
class CoinGeckoSampleReplayTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Instant RECORDED = Instant.parse("2026-12-04T12:00:00Z");

    @TempDir
    Path folder;

    @Test
    void theSyntheticSampleGoesThroughTheReaderAndTheSelectionOfTheVersionOne() throws Exception {
        String passing = CoinGeckoFixtures.mint(501);
        String poor = CoinGeckoFixtures.mint(502);
        String unknown = CoinGeckoFixtures.mint(503);
        List<String> mints = List.of(passing, poor, unknown);
        Path sample = folder.resolve("coingecko-sample.json");
        CoinGeckoSample.write(
                sample,
                RECORDED,
                List.of(
                        call(
                                "new_pools",
                                "/onchain/networks/solana/new_pools?include=base_token&page=1",
                                CoinGeckoFixtures.pools(mints)),
                        call(
                                "trending_pools",
                                "/onchain/networks/solana/trending_pools?include=base_token&page=1",
                                CoinGeckoFixtures.pools(List.of())),
                        call(
                                "token_prices",
                                "/onchain/simple/networks/solana/token_price/" + String.join(",", mints)
                                        + "?include_24hr_vol=true&include_total_reserve_in_usd=true",
                                CoinGeckoFixtures.prices(
                                        Map.of(passing, "0.01", poor, "0.01", unknown, "0.01"),
                                        Map.of(passing, "200000", poor, "200000", unknown, "200000"),
                                        Map.of(passing, "60000", poor, "20000", unknown, "60000"))),
                        call(
                                "token_info",
                                "/onchain/networks/solana/tokens/" + passing + "/info",
                                CoinGeckoFixtures.info(passing, "500")),
                        call(
                                "token_info",
                                "/onchain/networks/solana/tokens/" + poor + "/info",
                                CoinGeckoFixtures.info(poor, "500")),
                        call(
                                "token_pools",
                                "/onchain/networks/solana/tokens/" + passing + "/pools?page=1",
                                CoinGeckoFixtures.tokenPools("2026-12-02T08:00:00Z")),
                        call(
                                "token_pools",
                                "/onchain/networks/solana/tokens/" + poor + "/pools?page=1",
                                CoinGeckoFixtures.tokenPools("2026-12-02T08:00:00Z")),
                        call(
                                "token_pools",
                                "/onchain/networks/solana/tokens/" + unknown + "/pools?page=1",
                                CoinGeckoFixtures.tokenPools("2026-12-02T08:00:00Z"))));

        Replay replay = CoinGeckoSample.replay(sample);

        assertThat(replay.tokens()).hasSize(3);
        assertThat(replay.selection().selected())
                .extracting(token -> token.token().mint())
                .containsExactly(passing);
        assertThat(replay.coverage().get(MarketField.LIQUIDITY)).isEqualTo(3);
        assertThat(replay.coverage().get(MarketField.HOLDERS)).isEqualTo(2);
        String written = Files.readString(sample, StandardCharsets.UTF_8);
        assertThat(written).doesNotContain("\r\n").doesNotContain(CoinGeckoFixtures.TEST_KEY);
        assertThat(written).doesNotContainIgnoringCase(CoinGeckoSample.KEY_HEADER);
    }

    private static Call call(String route, String path, String body) throws Exception {
        return new Call(route, path, JSON.readTree(body));
    }
}
