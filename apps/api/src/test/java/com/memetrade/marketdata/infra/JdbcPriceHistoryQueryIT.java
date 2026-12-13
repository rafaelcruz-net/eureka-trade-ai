package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.marketdata.api.CurrentPrice;
import com.memetrade.marketdata.api.PriceChange;
import com.memetrade.marketdata.api.PriceChangeReason;
import com.memetrade.marketdata.api.PriceHistoryQuery;
import com.memetrade.marketdata.api.PriceHistoryUnavailableException;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.marketdata.api.TrendDirection;
import com.memetrade.marketdata.api.TrendPoint;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261211-canvas-charts U2, Step 5 (BR1.1 to BR1.3, BR2.1; NFR1.6, NFR1.8, NFR1.12, NFR5.2, NFR5.3): the reads of
 * {@link JdbcPriceHistoryQuery} over real PostgreSQL with the migrations of the application. Each test creates its own
 * sources, tokens and samples with synthetic mints, so it never depends on another test.
 */
class JdbcPriceHistoryQueryIT extends AbstractPostgresIT {

    @Autowired
    private PriceHistoryQuery history;

    private Instant now() {
        // Exact UTC instants keep the window ends readable: hh:30:00.
        return clock.instant().truncatedTo(ChronoUnit.HOURS).plus(Duration.ofMinutes(30));
    }

    private String source(boolean enabled, String status) {
        String id = "u2-" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.sql("""
                        insert into data_source (source_id, name, simulated, status, enabled)
                        values (:id, :id, true, :status, :enabled)""")
                .param("id", id)
                .param("status", status)
                .param("enabled", enabled)
                .update();
        return id;
    }

    private TokenId token() {
        TokenId token = new TokenId("solana", SyntheticIds.mint());
        jdbc.sql("""
                        insert into token (chain, mint, symbol, decimals, first_seen_at)
                        values (:chain, :mint, 'TST', 6, :at)""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("at", Timestamp.from(now().minus(Duration.ofDays(2))))
                .update();
        return token;
    }

    private void sample(TokenId token, String source, Instant at, String value) {
        Instant bucket = Instant.ofEpochSecond(at.getEpochSecond() - Math.floorMod(at.getEpochSecond(), 300));
        jdbc.sql("""
                        insert into observation_sample (sample_id, chain, mint, source_id, field, status, value,
                          unknown_reason, observed_at, bucket_start)
                        values (:id, :chain, :mint, :source, 'PRICE', :status, :value, :reason, :at, :bucket)""")
                .param("id", UUID.randomUUID())
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("source", source)
                .param("status", value == null ? "UNKNOWN" : "KNOWN")
                .param("value", value == null ? null : new BigDecimal(value))
                .param("reason", value == null ? "NOT_PROVIDED" : null)
                .param("at", Timestamp.from(at))
                .param("bucket", Timestamp.from(bucket))
                .update();
    }

    private static CurrentPrice price(String value, String source) {
        return new CurrentPrice.Known(new BigDecimal(value), source, false);
    }

    private PriceChange changeOf(TokenId token, CurrentPrice current) {
        return history.change24h(Map.of(token, current), now()).get(token);
    }

    @Test
    void theReferenceIsTheOldestSampleOfTheSourceOfTheCurrentPriceInTheWindow() {
        String a = source(true, "OK");
        String b = source(true, "OK");
        TokenId token = token();
        // One sample per 5-minute bucket: 12:31 (the reference), 12:36, and 12:29:59 and 12:41 out of the window.
        Instant oldest = now().minus(Duration.ofHours(24)).plus(Duration.ofMinutes(1));
        sample(token, a, oldest, "0.0100");
        sample(token, a, oldest.plus(Duration.ofMinutes(5)), "0.0104");
        sample(token, b, now().minus(Duration.ofHours(24)), "0.0105");
        // Out of the window on both sides.
        sample(token, a, now().minus(Duration.ofHours(24)).minusSeconds(1), "0.0050");
        sample(token, a, now().minus(Duration.ofHours(23).plusMinutes(49)), "0.0200");

        PriceChange change = changeOf(token, price("0.0110", a));

        assertThat(change).isInstanceOfSatisfying(PriceChange.Known.class, known -> {
            assertThat(known.ratio().toPlainString()).isEqualTo("0.10000000");
            assertThat(known.referenceObservedAt()).isEqualTo(oldest);
        });
    }

    @Test
    void theEndsOfTheWindowAreIncluded() {
        String a = source(true, "OK");
        TokenId atTwentyFour = token();
        TokenId atTwentyThreeFifty = token();
        sample(atTwentyFour, a, now().minus(Duration.ofHours(24)), "0.0100");
        sample(atTwentyThreeFifty, a, now().minus(Duration.ofHours(23).plusMinutes(50)), "0.0100");

        Map<TokenId, PriceChange> changes = history.change24h(
                Map.of(atTwentyFour, price("0.0110", a), atTwentyThreeFifty, price("0.0110", a)), now());

        assertThat(changes.values()).allSatisfy(change -> assertThat(change).isInstanceOf(PriceChange.Known.class));
    }

    @Test
    void aDisabledSourceAndAnUnknownSampleAreIgnoredButAFailedSourceStillCounts() {
        String disabled = source(false, "OK");
        String failedNow = source(true, "FAILED");
        TokenId fromDisabled = token();
        TokenId unknownSample = token();
        TokenId fromFailed = token();
        Instant reference = now().minus(Duration.ofHours(24)).plus(Duration.ofMinutes(1));
        sample(fromDisabled, disabled, reference, "0.0100");
        sample(unknownSample, failedNow, reference, null);
        sample(fromFailed, failedNow, reference, "0.0100");

        Map<TokenId, PriceChange> changes = history.change24h(
                Map.of(
                        fromDisabled, price("0.0110", disabled),
                        unknownSample, price("0.0110", failedNow),
                        fromFailed, price("0.0110", failedNow)),
                now());

        assertThat(((PriceChange.Unknown) changes.get(fromDisabled)).reason())
                .isEqualTo(PriceChangeReason.NO_REFERENCE);
        assertThat(((PriceChange.Unknown) changes.get(unknownSample)).reason())
                .isEqualTo(PriceChangeReason.NO_REFERENCE);
        assertThat(changes.get(fromFailed)).isInstanceOf(PriceChange.Known.class);
    }

    @Test
    void aTokenWithoutAUsableCurrentPriceIsNoCurrentPriceAndAnEmptyPageReadsNothing() {
        String a = source(true, "OK");
        TokenId token = token();
        sample(token, a, now().minus(Duration.ofHours(24)), "0.0100");

        Map<TokenId, PriceChange> changes =
                history.change24h(Map.of(token, new CurrentPrice.Known(new BigDecimal("0.0110"), a, true)), now());

        assertThat(((PriceChange.Unknown) changes.get(token)).reason()).isEqualTo(PriceChangeReason.NO_CURRENT_PRICE);
        assertThat(history.change24h(Map.of(), now())).isEmpty();
        assertThat(history.trends(List.of(), now())).isEmpty();
    }

    @Test
    void theTrendTakesTheLastSampleOfEachHourAndLeavesAnHourWithoutSampleOut() {
        String a = source(true, "OK");
        String b = source(true, "OK");
        String disabled = source(false, "OK");
        TokenId token = token();
        Instant firstHour = now().truncatedTo(ChronoUnit.HOURS).minus(Duration.ofHours(23));
        Instant firstLast = firstHour.plus(Duration.ofMinutes(55));
        sample(token, a, firstHour.plus(Duration.ofMinutes(5)), "1.00");
        sample(token, a, firstLast, "1.01");
        // A tie of the instant in the current hour goes to the smallest source.
        Instant tie = now().truncatedTo(ChronoUnit.HOURS).plus(Duration.ofMinutes(10));
        String smaller = a.compareTo(b) < 0 ? a : b;
        String larger = smaller.equals(a) ? b : a;
        sample(token, larger, tie, "9.00");
        sample(token, smaller, tie, "1.50");
        // A disabled source and an unknown sample never become a point.
        sample(token, disabled, firstHour.plus(Duration.ofHours(5)).plusSeconds(10), "3.00");
        sample(token, a, firstHour.plus(Duration.ofHours(6)).plusSeconds(10), null);
        // Before the first hour.
        sample(token, a, firstHour.minusSeconds(1), "0.50");

        TokenTrendView trend = history.trends(List.of(token), now()).getFirst();

        assertThat(trend.points())
                .containsExactly(
                        new TrendPoint(firstLast, new BigDecimal("1.01")), new TrendPoint(tie, new BigDecimal("1.50")));
        assertThat(trend.direction()).isEqualTo(TrendDirection.UP);
    }

    @Test
    void aHundredTokensAreReadAtOnceAndAnUnknownTokenHasNoPoint() {
        String a = source(true, "OK");
        List<TokenId> tokens = new ArrayList<>();
        for (int index = 0; index < 99; index++) {
            TokenId token = token();
            sample(token, a, now().minus(Duration.ofMinutes(10)), "1.00");
            tokens.add(token);
        }
        TokenId neverSeen = new TokenId("solana", SyntheticIds.mint());
        tokens.add(neverSeen);

        List<TokenTrendView> trends = history.trends(tokens, now());

        assertThat(trends).extracting(TokenTrendView::token).containsExactlyElementsOf(tokens);
        assertThat(trends.subList(0, 99))
                .allSatisfy(trend -> assertThat(trend.points()).hasSize(1));
        assertThat(trends.getLast().points()).isEmpty();
        assertThat(trends.getLast().direction()).isEqualTo(TrendDirection.INSUFFICIENT);
        assertThatThrownBy(() -> history.trends(
                        java.util.stream.Stream.concat(tokens.stream(), java.util.stream.Stream.of(token()))
                                .toList(),
                        now()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void bothQueriesUseTheLookupIndexAndNeverScanTheSamples() throws Exception {
        String a = source(true, "OK");
        List<TokenId> tokens = new ArrayList<>();
        for (int index = 0; index < 100; index++) {
            tokens.add(token());
        }
        // The page of 100 tokens among 900 other listed tokens: 24 hours of 5-minute samples of every one of them
        // (288 per token, the volume of the mainnet, NFR5.2), written time after time like the collection does.
        String tag = "u2bg" + UUID.randomUUID().toString().substring(0, 6);
        jdbc.sql("""
                        insert into token (chain, mint, symbol, decimals, first_seen_at)
                        select 'solana', cast(:tag as text) || lpad(g::text, 6, '0'), 'BG', 6, :at
                        from generate_series(1, 900) g""")
                .param("tag", tag)
                .param("at", Timestamp.from(now().minus(Duration.ofDays(2))))
                .update();
        Instant start = now().minus(Duration.ofHours(24));
        jdbc.sql("""
                        insert into observation_sample (sample_id, chain, mint, source_id, field, status, value,
                          unknown_reason, observed_at, bucket_start)
                        select gen_random_uuid(), t.chain, t.mint, :source, 'PRICE', 'KNOWN', 1 + g * 0.001, null,
                               cast(:start as timestamptz) + g * interval '5 minutes', cast(:start as timestamptz) + g * interval '5 minutes'
                        from generate_series(0, 287) g cross join token t
                        where t.mint like cast(:tag as text) || '%' or t.mint = any(string_to_array(:mints, ','))
                        order by g""")
                .param("source", a)
                .param("start", Timestamp.from(start))
                .param("tag", tag)
                .param(
                        "mints",
                        String.join(",", tokens.stream().map(TokenId::mint).toList()))
                .update();
        connect(SUPERUSER).sql("analyze observation_sample").update();
        String chains = "'solana'";
        String mints = "'" + String.join(",", tokens.stream().map(TokenId::mint).toList()) + "'";

        String trend = JdbcPriceHistoryQuery.TREND_SQL
                .replace(":chains", chains)
                .replace(":mints", mints)
                .replace(":from", "'" + start.plus(Duration.ofHours(1)) + "'::timestamptz")
                .replace(":now", "'" + now() + "'::timestamptz");
        String change = JdbcPriceHistoryQuery.CHANGE_SQL
                .replace(":chains", chains)
                .replace(":mints", mints)
                .replace(":from", "'" + start + "'::timestamptz")
                .replace(":to", "'" + now().minus(Duration.ofHours(23).plusMinutes(50)) + "'::timestamptz");

        // The trend uses observation_sample_lookup_idx (NFR1.6). The change reads a window of 10 minutes, so the
        // planner
        // may also pick the index of today on observed_at (observation_sample_observed_idx); either is an index of
        // today and never a scan of the table (NFR1.8, no new index in this Unit).
        Map<String, List<String>> accepted = Map.of(
                trend, List.of("observation_sample_lookup_idx"),
                change, List.of("observation_sample_lookup_idx", "observation_sample_observed_idx"));
        for (String sql : List.of(trend, change)) {
            List<JsonNode> nodes = plan(sql);
            assertThat(nodes).as(sql).anySatisfy(node -> assertThat(
                            node.path("Index Name").asText())
                    .isIn(accepted.get(sql)));
            assertThat(nodes).as(sql).noneSatisfy(node -> {
                assertThat(node.path("Node Type").asText()).isEqualTo("Seq Scan");
                assertThat(node.path("Relation Name").asText()).isEqualTo("observation_sample");
            });
        }
        List<TokenTrendView> trends = history.trends(tokens, now());
        assertThat(trends).allSatisfy(view -> assertThat(view.points()).hasSizeLessThanOrEqualTo(24));
        Map<TokenId, CurrentPrice> page = new LinkedHashMap<>();
        tokens.forEach(token -> page.put(token, price("2", a)));
        assertThat(history.change24h(page, now()).values())
                .allSatisfy(value -> assertThat(value).isInstanceOf(PriceChange.Known.class));
    }

    @Test
    void theDeadlineOfTheTrendBecomesTheTechnicalFailureAndTheConnectionIsReusable() throws Exception {
        String a = source(true, "OK");
        TokenId token = token();
        sample(token, a, now().minus(Duration.ofMinutes(10)), "1.00");
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            try (Connection connection =
                    DriverManager.getConnection(jdbcUrl(), SUPERUSER.user(), SUPERUSER.password())) {
                connection.setAutoCommit(false);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("lock table observation_sample in access exclusive mode");
                    locked.countDown();
                    release.await(30, TimeUnit.SECONDS);
                }
                connection.rollback();
            } catch (Exception failure) {
                locked.countDown();
                throw new IllegalStateException(failure);
            }
        });
        holder.start();
        try {
            assertThat(locked.await(30, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> history.trends(List.of(token), now()))
                    .isInstanceOfSatisfying(
                            PriceHistoryUnavailableException.class, failure -> assertThat(failure.reason())
                                    .isEqualTo(PriceHistoryUnavailableException.Reason.TIMEOUT));
        } finally {
            release.countDown();
            holder.join(30_000);
        }
        // The set local ended with its transaction: the next read works and reads the point.
        assertThat(history.trends(List.of(token), now()).getFirst().points()).hasSize(1);
    }

    private List<JsonNode> plan(String sql) throws Exception {
        String plan =
                jdbc.sql("explain (format json) " + sql).query(String.class).single();
        List<JsonNode> nodes = new ArrayList<>();
        collect(new ObjectMapper().readTree(plan), nodes);
        return nodes;
    }

    private static void collect(JsonNode node, List<JsonNode> nodes) {
        if (node.isObject() && node.has("Node Type")) {
            nodes.add(node);
        }
        node.elements().forEachRemaining(child -> collect(child, nodes));
    }
}
