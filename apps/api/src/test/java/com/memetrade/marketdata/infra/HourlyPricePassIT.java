package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.shared.scheduling.PassOutcome;
import com.memetrade.testsupport.AbstractPostgresIT;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261211-canvas-charts U3, Step 6 (BR1.1 to BR1.8, BR2.1, BR2.2; NFR1.5, NFR7.3 to NFR7.8, NFR8.5; US4.2, US4.5): the
 * hourly price pass on the real PostgreSQL with the migrations of the application. Only the tokens of the scanner list
 * get a point, in every writable hour, oldest first; the closing price is the last valid sample of the hour (the smallest
 * source on a tie), an hour without one is UNKNOWN, a disabled source and an UNKNOWN sample never count; a second pass
 * writes nothing; an hour is not writable before {@code H + 1 h 5 min}; a failed hour keeps the earlier ones and the
 * later ones wait for the next pass; the purge deletes only what is older than 7 days; the write of one hour uses an
 * index of the samples; and the gauge shows the age of the latest hour.
 *
 * <p>The instants are in December 2026, far from the samples and observations of the other tests (October 2026), and
 * every test starts with an empty hourly table, because {@code L} is the latest hour of every token.
 */
class HourlyPricePassIT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2026-12-10T14:20:00Z");

    @Autowired
    private HourlyPricePass pass;

    @Autowired
    private JdbcHourlyPriceStore store;

    @Autowired
    private MeterRegistry meters;

    private String source;
    private String second;

    @BeforeEach
    void setUp() {
        jdbc.sql("delete from hourly_token_price").update();
        clock.set(NOW);
        source = PriceSamples.source(jdbc);
        second = PriceSamples.source(jdbc);
        if (second.compareTo(source) < 0) {
            String smaller = second;
            second = source;
            source = smaller;
        }
    }

    private static Instant at(String time) {
        return Instant.parse("2026-12-10T" + time + "Z");
    }

    private TokenId listedToken() {
        TokenId token = PriceSamples.token(jdbc, NOW.minus(Duration.ofDays(3)));
        PriceSamples.listed(jdbc, token, source, NOW.minus(Duration.ofMinutes(3)));
        return token;
    }

    private PassOutcome runAt(Instant now) {
        clock.set(now);
        jdbc.sql("update shedlock set lock_until = now() - interval '1 second' where name = :n")
                .param("n", HourlyPricePass.LOCK_NAME)
                .update();
        return pass.run(now);
    }

    /** The points of {@code token}: the hour and the price, {@code null} for UNKNOWN. */
    private Map<Instant, BigDecimal> points(TokenId token) {
        Map<Instant, BigDecimal> points = new TreeMap<>();
        jdbc.sql("""
                        select hour_start, status, price from hourly_token_price
                        where chain = :c and mint = :m order by hour_start""").param("c", token.chain()).param("m", token.mint()).query(rs -> {
            BigDecimal price = rs.getBigDecimal("price");
            assertThat(rs.getString("status")).isEqualTo(price == null ? "UNKNOWN" : "KNOWN");
            points.put(rs.getTimestamp("hour_start").toInstant(), price);
        });
        return points;
    }

    @Test
    void onlyTheListedTokensGetAPointInEveryWritableHourWithTheClosingPrice() {
        TokenId listed = listedToken();
        TokenId outside = PriceSamples.token(jdbc, NOW.minus(Duration.ofDays(3)));
        String disabled = PriceSamples.disabledSource(jdbc);
        PriceSamples.price(jdbc, listed, source, at("10:05:00"), "0.0100");
        PriceSamples.price(jdbc, listed, source, at("10:55:00"), "0.0104");
        PriceSamples.price(jdbc, listed, second, at("11:55:00"), "0.0201");
        PriceSamples.price(jdbc, listed, source, at("11:55:00"), "0.0200");
        PriceSamples.price(jdbc, listed, disabled, at("12:30:00"), "9.9999");
        PriceSamples.unknownPrice(jdbc, listed, source, at("12:40:00"));
        PriceSamples.price(jdbc, outside, source, at("10:30:00"), "5");

        PassOutcome outcome = runAt(NOW);

        Map<Instant, BigDecimal> points = points(listed);
        assertThat(points).hasSize(23);
        assertThat(points.keySet()).first().isEqualTo(Instant.parse("2026-12-09T15:00:00Z"));
        assertThat(points.keySet()).last().isEqualTo(at("13:00:00"));
        assertThat(points.get(at("10:00:00"))).isEqualByComparingTo("0.0104");
        assertThat(points.get(at("11:00:00")))
                .as("a tie goes to the smallest source")
                .isEqualByComparingTo("0.0200");
        assertThat(points.get(at("12:00:00")))
                .as("a disabled source and an UNKNOWN sample never count")
                .isNull();
        assertThat(points).containsEntry(at("09:00:00"), null);
        assertThat(points(outside)).as("a token outside the list").isEmpty();
        assertThat(jdbc.sql("select distinct recorded_at from hourly_token_price where mint = :m")
                        .param("m", listed.mint())
                        .query(Timestamp.class)
                        .list())
                .containsExactly(Timestamp.from(NOW));
        assertThat(outcome.failed()).isFalse();
        assertThat(outcome.knownWritten()).isGreaterThanOrEqualTo(2);
        assertThat(outcome.unknownWritten()).isGreaterThanOrEqualTo(21);
    }

    @Test
    void aSecondPassWritesNothingAndChangesNothing() {
        TokenId listed = listedToken();
        PriceSamples.price(jdbc, listed, source, at("13:10:00"), "1.50");
        runAt(NOW);
        Map<Instant, BigDecimal> first = points(listed);
        PriceSamples.price(jdbc, listed, source, at("13:50:00"), "7.00");

        PassOutcome again = runAt(NOW.plusSeconds(60));

        assertThat(points(listed)).isEqualTo(first);
        assertThat(points(listed).get(at("13:00:00"))).isEqualByComparingTo("1.50");
        assertThat(again.knownWritten()).isZero();
        assertThat(again.unknownWritten()).isZero();
    }

    @Test
    void anHourIsWrittenOnlyFromOneHourAndFiveMinutesAfterItsStart() {
        TokenId listed = listedToken();
        TokenId earlier = PriceSamples.token(jdbc, NOW.minus(Duration.ofDays(3)));
        PriceSamples.hourly(jdbc, earlier, at("09:00:00"), "1");
        PriceSamples.price(jdbc, listed, source, at("10:20:00"), "3.25");

        runAt(at("11:03:00"));
        assertThat(points(listed)).isEmpty();

        runAt(at("11:05:00"));
        assertThat(points(listed)).containsOnlyKeys(at("10:00:00"));
        assertThat(points(listed).get(at("10:00:00"))).isEqualByComparingTo("3.25");
    }

    @Test
    void aFailedHourKeepsTheEarlierOnesAndTheLaterOnesWaitForTheNextPass() throws Exception {
        TokenId listed = listedToken();
        TokenId earlier = PriceSamples.token(jdbc, NOW.minus(Duration.ofDays(3)));
        PriceSamples.hourly(jdbc, earlier, at("08:00:00"), "1");
        PriceSamples.hourly(
                jdbc, earlier, NOW.minus(Duration.ofDays(8)).truncatedTo(java.time.temporal.ChronoUnit.HOURS), "1");
        PassOutcome failed;
        // Another transaction holds the key (listed, 11:00): the write of that hour waits 1 s for it and rolls back.
        try (Connection other = DriverManager.getConnection(jdbcUrl(), APP.user(), APP.password())) {
            other.setAutoCommit(false);
            try (PreparedStatement insert = other.prepareStatement("""
                    insert into hourly_token_price (chain, mint, hour_start, status, price, recorded_at)
                    values (?, ?, ?, 'UNKNOWN', null, ?)""")) {
                insert.setString(1, listed.chain());
                insert.setString(2, listed.mint());
                insert.setTimestamp(3, Timestamp.from(at("11:00:00")));
                insert.setTimestamp(4, Timestamp.from(NOW));
                insert.executeUpdate();
            }
            failed = runAt(NOW);
            other.rollback();
        }

        assertThat(failed.failed()).isTrue();
        assertThat(points(listed)).containsOnlyKeys(at("09:00:00"), at("10:00:00"));
        assertThat(failed.purgedRows()).as("the purge runs after a failed hour").isEqualTo(1);

        PassOutcome next = runAt(NOW.plus(Duration.ofMinutes(5)));

        assertThat(next.failed()).isFalse();
        assertThat(points(listed))
                .containsOnlyKeys(at("09:00:00"), at("10:00:00"), at("11:00:00"), at("12:00:00"), at("13:00:00"));
    }

    @Test
    void thePurgeDeletesOnlyThePointsOlderThanSevenDays() {
        Instant now = at("14:00:00");
        TokenId token = PriceSamples.token(jdbc, now.minus(Duration.ofDays(10)));
        Instant sevenDays = now.minus(Duration.ofDays(7));
        PriceSamples.hourly(jdbc, token, sevenDays.minus(Duration.ofHours(1)), "1");
        PriceSamples.hourly(jdbc, token, sevenDays, "2");
        PriceSamples.hourly(jdbc, token, sevenDays.plus(Duration.ofHours(1)), null);

        PassOutcome outcome = runAt(now);

        assertThat(points(token)).containsOnlyKeys(sevenDays, sevenDays.plus(Duration.ofHours(1)));
        assertThat(outcome.purgedRows()).isEqualTo(1);
        assertThat(store.purgeBefore(now.minus(Duration.ofDays(7)), 10)).isZero();
    }

    @Test
    void theWriteOfOneHourUsesAnIndexOfTheSamples() {
        TokenId token = listedToken();
        jdbc.sql("""
                        insert into observation_sample (sample_id, chain, mint, source_id, field, status, value,
                          unknown_reason, observed_at, bucket_start)
                        select gen_random_uuid(), :c, :m, :s, 'PRICE', 'KNOWN', 1, null,
                               cast(:start as timestamptz) + make_interval(secs => g * 300),
                               cast(:start as timestamptz) + make_interval(secs => g * 300)
                        from generate_series(0, 4999) g
                        on conflict do nothing""")
                .param("c", token.chain())
                .param("m", token.mint())
                .param("s", source)
                .param("start", Timestamp.from(NOW.minus(Duration.ofDays(20))))
                .update();
        jdbc.sql("analyze observation_sample").update();

        String plan = store.explainWriteHour(at("10:00:00"), NOW, store.enabledSources());

        assertThat(plan).contains("observation_sample_");
        assertThat(plan).doesNotContainPattern("Seq Scan on observation_sample\\b");
    }

    @Test
    void theGaugeShowsTheAgeOfTheLatestHour() {
        TokenId listed = listedToken();
        PriceSamples.price(jdbc, listed, source, at("12:10:00"), "1");

        runAt(NOW);

        assertThat(store.latestHour()).contains(at("13:00:00"));
        assertThat(meters.get(LatestPriceHourTracker.GAUGE).gauge().value())
                .isEqualTo(Duration.between(at("14:00:00"), NOW).getSeconds());
        clock.advance(Duration.ofMinutes(10));
        assertThat(meters.get(LatestPriceHourTracker.GAUGE).gauge().value())
                .isEqualTo(Duration.ofMinutes(30).getSeconds());
    }

    @Test
    void theEnabledSourcesAreReadOnceFromTheConfiguration() {
        String disabled = PriceSamples.disabledSource(jdbc);

        List<String> enabled = store.enabledSources();

        assertThat(enabled).contains(source, second).doesNotContain(disabled);
        assertThat(store.latestHour()).isEqualTo(Optional.empty());
    }
}
