package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.MarketListingQuery.Bound;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionCriterion;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionField;
import com.memetrade.marketdata.api.MarketListingQuery.SelectionRequest;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.DiscoveryRows;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Step 12 of 261201-bot-delete-discovery U1 (NFR4.3, NFR4.4, NFR4.7; performance-design.md PD-4): 10.000 tokens in the
 * resolved model, 2.000 with liquidity at or above 50.000, 100 passing every rule of the default filter v1, 20% of the
 * 2.000 with a NULL field. The plan must be an Index Scan on {@code market_token_resolved_liq_idx} without an aggregate,
 * returning at most 11 rows; the p50 and p95 of 1.000 runs (after 50 warm-ups) and the rows examined go to the log
 * only. The test fails only for a wrong result, never for the time.
 */
@Tag("discovery-measurement")
class DiscoveryListingMeasurementIT extends AbstractPostgresIT {

    private static final Logger log = LoggerFactory.getLogger(DiscoveryListingMeasurementIT.class);
    private static final Pattern INDEX_ROWS =
            Pattern.compile("Index Scan[^\\n]*market_token_resolved_liq_idx[^\\n]*actual[^\\n]*rows=(\\d+)");

    private static final List<SelectionCriterion> FILTER_V1 = List.of(
            new SelectionCriterion(SelectionField.LIQUIDITY, Bound.GTE, new BigDecimal("50000")),
            new SelectionCriterion(SelectionField.VOLUME_24H, Bound.GTE, new BigDecimal("100000")),
            new SelectionCriterion(SelectionField.HOLDERS, Bound.GTE, new BigDecimal("200")),
            new SelectionCriterion(SelectionField.AGE_MINUTES, Bound.GTE, new BigDecimal("60")),
            new SelectionCriterion(SelectionField.RISK_SCORE, Bound.LTE, new BigDecimal("69")));

    @Autowired
    private JdbcMarketListingQuery listing;

    @BeforeEach
    void clear() {
        new DiscoveryRows(jdbc).clearResolved();
    }

    @Test
    void theSeedOfPd4UsesTheLiquidityIndexAndStopsAtElevenRows() {
        seed("i % 20 = 0");

        measure("spread");
    }

    @Test
    void theWorstArrangementPutsThePassingTokensAtTheEndOfTheLiquidityRange() {
        seed("i > 1900");

        measure("worst");
    }

    private void measure(String arrangement) {
        SelectionRequest request = new SelectionRequest(clock.instant(), FILTER_V1, 11);
        String plan = listing.explainSelect(request, true);
        assertThat(plan).contains("market_token_resolved_liq_idx").doesNotContain("Aggregate");
        assertThat(listing.select(request)).hasSize(11);
        for (int i = 0; i < 50; i++) {
            listing.select(request);
        }
        long[] nanos = new long[1000];
        for (int i = 0; i < nanos.length; i++) {
            long started = System.nanoTime();
            listing.select(request);
            nanos[i] = System.nanoTime() - started;
        }
        Arrays.sort(nanos);
        Matcher examined = INDEX_ROWS.matcher(plan);
        log.info(
                "Discovery listing measurement: arrangement={}, p50Ms={}, p95Ms={}, indexRows={}, plan={}",
                arrangement,
                nanos[499] / 1_000_000.0,
                nanos[949] / 1_000_000.0,
                examined.find() ? examined.group(1) : "?",
                plan.replace('\n', '|'));
    }

    /** 10.000 synthetic tokens; the top 2.000 by liquidity hold the 100 passing ones where {@code passing} holds. */
    private void seed(String passing) {
        String prefix = "Meas" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        Timestamp now = Timestamp.from(clock.instant());
        Timestamp created = Timestamp.from(clock.instant().minusSeconds(2 * 86_400));
        jdbc.sql("""
                        insert into token (chain, mint, symbol, name, decimals, first_seen_at)
                        select 'solana', :p || lpad(i::text, 6, '0'), 'MEA', 'Measure', 6, :now
                        from generate_series(1, 10000) i""").param("p", prefix).param("now", now).update();
        jdbc.sql(("""
                        insert into market_token_resolved (chain, mint, liquidity, liquidity_at, volume_24h,
                            volume_24h_at, holders, holders_at, token_created_at, token_created_at_at, resolved_at)
                        select 'solana', :p || lpad(i::text, 6, '0'),
                               case when i <= 2000 then 50000 + (2000 - i) * 100 else 1000 + i end, :now,
                               case when i <= 2000 and i % 5 = 1 then null else 900000 end,
                               case when i <= 2000 and i % 5 = 1 then null else cast(:now as timestamptz) end,
                               case when i <= 2000 and not (PASSING) then 100 else 900 end, :now,
                               :created, :now, :now
                        from generate_series(1, 10000) i""").replace("PASSING", passing))
                .param("p", prefix)
                .param("now", now)
                .param("created", created)
                .update();
        jdbc.sql("""
                        insert into risk_assessment (chain, mint, assessment_id, weight_set_version, status, score, band,
                            coverage, decision_hint, factors, inputs_fingerprint, computed_at)
                        select 'solana', :p || lpad(i::text, 6, '0'), gen_random_uuid(), 1, 'AVAILABLE', 10, 'LOW',
                               100, 'ELIGIBLE', '[]', 'measure', :now
                        from generate_series(1, 10000) i""").param("p", prefix).param("now", now).update();
        // Fresh statistics, as autovacuum keeps them in an environment that runs; only the owner may analyze.
        var owner = AbstractPostgresIT.connect(AbstractPostgresIT.OWNER);
        for (String table : List.of("market_token_resolved", "risk_assessment", "token")) {
            owner.sql("analyze " + table).update();
        }
    }
}
