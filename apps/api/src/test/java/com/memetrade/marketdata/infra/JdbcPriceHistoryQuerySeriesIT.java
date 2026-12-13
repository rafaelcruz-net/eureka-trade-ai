package com.memetrade.marketdata.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.PriceHistoryUnavailableException;
import com.memetrade.marketdata.api.PriceSeriesPoint;
import com.memetrade.marketdata.api.PriceSeriesValue;
import com.memetrade.marketdata.api.PriceSeriesValue.Reason;
import com.memetrade.marketdata.api.PriceSeriesView;
import com.memetrade.marketdata.api.PriceWindow;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TrendDirection;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261211-canvas-charts U3, Step 7 (F2; BR1.1, BR3.1 to BR3.7, BR4.2, BR4.4; NFR1.6 to NFR1.8, NFR1.11, NFR2.3): the
 * series of {@link JdbcPriceHistoryQuery#series} on the real PostgreSQL. The three windows from samples and hourly
 * points written inside MarketData, the three reasons of the unknown, a token without a record is empty, a known token
 * without data is a series of BEFORE_HISTORY, a source disabled after the hour changes the 4h but never the 1D, the
 * deadline is {@link PriceHistoryUnavailableException}, and the statements of the three windows never scan a table
 * sequentially.
 */
class JdbcPriceHistoryQuerySeriesIT extends AbstractPostgresIT {

    private static final Instant READ_AT = at("11:07:30");

    @Autowired
    private JdbcPriceHistoryQuery query;

    private String source;
    private String second;

    @BeforeEach
    void setUp() {
        jdbc.sql("delete from hourly_token_price").update();
        source = PriceSamples.source(jdbc);
        second = PriceSamples.source(jdbc);
    }

    @AfterEach
    void cleanUp() {
        jdbc.sql("delete from hourly_token_price").update();
    }

    private static Instant at(String time) {
        return Instant.parse("2026-12-10T" + time + "Z");
    }

    private TokenId token() {
        return PriceSamples.token(jdbc, at("00:00:00").minus(Duration.ofDays(3)));
    }

    private static List<PriceSeriesValue> values(PriceSeriesView view) {
        return view.points().stream().map(PriceSeriesPoint::value).toList();
    }

    private static PriceSeriesValue known(String price) {
        return new PriceSeriesValue.Known(new BigDecimal(price));
    }

    private static PriceSeriesValue gap(Reason reason) {
        return new PriceSeriesValue.Unknown(reason);
    }

    @Test
    void theHourWindowHasTwelveBucketsOfTheLastValidSampleWithoutTheCurrentOne() {
        TokenId token = token();
        PriceSamples.price(jdbc, token, source, at("09:00:00"), "0.9");
        for (int minute = 5; minute <= 60; minute += 5) {
            PriceSamples.price(
                    jdbc,
                    token,
                    source,
                    at("10:00:00").plus(Duration.ofMinutes(minute)).plusSeconds(20),
                    "1." + minute);
        }
        PriceSamples.price(jdbc, token, second, at("10:33:00"), "2.5");
        PriceSamples.price(jdbc, token, source, at("11:05:10"), "9");

        PriceSeriesView view = query.series(token, PriceWindow.H1, READ_AT).orElseThrow();

        assertThat(view.points()).hasSize(12);
        assertThat(view.points().getFirst().at()).isEqualTo(at("10:05:00"));
        assertThat(view.points().getLast().at()).isEqualTo(at("11:00:00"));
        assertThat(view.points().getLast().value()).isEqualTo(known("1.60"));
        assertThat(values(view).get(5))
                .as("the later sample of the bucket of 10:30")
                .isEqualTo(known("2.5"));
        assertThat(view.firstPointAt()).contains(at("10:05:00"));
        assertThat(view.direction()).isEqualTo(TrendDirection.UP);
    }

    @Test
    void theFourHourWindowStartsBeforeHistoryAndKeepsTheGapsAsNoSample() {
        TokenId token = token();
        PriceSamples.price(jdbc, token, source, at("10:41:00"), "0.5000");
        PriceSamples.price(jdbc, token, source, at("10:56:00"), "0.5100");

        PriceSeriesView view = query.series(token, PriceWindow.H4, READ_AT).orElseThrow();

        List<PriceSeriesValue> values = values(view);
        assertThat(values).hasSize(48);
        assertThat(view.points().getFirst().at()).isEqualTo(at("07:05:00"));
        assertThat(values.subList(0, 43)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
        assertThat(values.get(43)).isEqualTo(known("0.5000"));
        assertThat(values.get(44)).isEqualTo(gap(Reason.NO_SAMPLE));
        assertThat(values.get(46)).isEqualTo(known("0.5100"));
        assertThat(view.firstPointAt()).contains(at("10:40:00"));
        assertThat(view.direction()).isEqualTo(TrendDirection.UP);
    }

    @Test
    void theDayEndsAtTheLatestHourWithTheThreeReasons() {
        TokenId token = token();
        TokenId other = token();
        PriceSamples.hourly(jdbc, other, at("13:00:00"), "1");
        PriceSamples.hourly(jdbc, token, at("08:00:00"), "1.0000");
        PriceSamples.hourly(jdbc, token, at("10:00:00"), null);
        PriceSamples.hourly(jdbc, token, at("11:00:00"), "1.0050");
        PriceSamples.hourly(jdbc, token, at("13:00:00"), "1.0300");
        // Older than the 24 hours of the window: only the first point of the token.
        PriceSamples.hourly(jdbc, token, Instant.parse("2026-12-09T09:00:00Z"), "0.9");

        PriceSeriesView view =
                query.series(token, PriceWindow.D1, at("14:20:00")).orElseThrow();

        List<PriceSeriesValue> values = values(view);
        assertThat(view.bucket()).isEqualTo(Duration.ofHours(1));
        assertThat(view.points()).hasSize(24);
        assertThat(view.points().getLast().at()).isEqualTo(at("13:00:00"));
        assertThat(values.get(18)).as("08:00").isEqualTo(known("1.0000"));
        assertThat(values.get(19)).as("09:00").isEqualTo(gap(Reason.NOT_RECORDED));
        assertThat(values.get(20)).as("10:00").isEqualTo(gap(Reason.NO_SAMPLE));
        assertThat(values.get(22)).as("12:00").isEqualTo(gap(Reason.NOT_RECORDED));
        assertThat(values.get(23)).as("13:00").isEqualTo(known("1.0300"));
        assertThat(values.getFirst()).as("14:00 of the day before").isEqualTo(gap(Reason.NOT_RECORDED));
        assertThat(view.firstPointAt()).contains(at("08:00:00"));
        assertThat(view.direction()).isEqualTo(TrendDirection.UP);

        TokenId fresh = token();
        PriceSamples.hourly(jdbc, fresh, at("11:00:00"), "2");
        PriceSamples.hourly(jdbc, fresh, at("12:00:00"), "2");
        PriceSamples.hourly(jdbc, fresh, at("13:00:00"), "2");
        PriceSeriesView recent =
                query.series(fresh, PriceWindow.D1, at("14:20:00")).orElseThrow();
        assertThat(values(recent).subList(0, 21)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
        assertThat(recent.firstPointAt()).contains(at("11:00:00"));
        assertThat(recent.direction()).isEqualTo(TrendDirection.FLAT);
    }

    @Test
    void aTokenWithoutARecordIsEmptyAndAKnownTokenWithoutDataIsBeforeHistory() {
        TokenId unknown = new TokenId("solana", SyntheticIds.mint());
        TokenId quiet = token();

        for (PriceWindow window : PriceWindow.values()) {
            assertThat(query.series(unknown, window, READ_AT)).as(window.wire()).isEmpty();
            PriceSeriesView view = query.series(quiet, window, READ_AT).orElseThrow();
            assertThat(view.points()).hasSize(window.points());
            assertThat(values(view)).allMatch(gap(Reason.BEFORE_HISTORY)::equals);
            assertThat(view.firstPointAt()).isEmpty();
            assertThat(view.direction()).isEqualTo(TrendDirection.INSUFFICIENT);
        }
    }

    @Test
    void aSourceDisabledAfterTheHourChangesTheFourHourWindowButNeverTheDay() {
        TokenId token = token();
        PriceSamples.price(jdbc, token, second, at("10:20:00"), "3.00");
        PriceSamples.hourly(jdbc, token, at("10:00:00"), "3.00");
        jdbc.sql("update data_source set enabled = false where source_id = :s")
                .param("s", second)
                .update();

        PriceSeriesView day =
                query.series(token, PriceWindow.D1, at("11:22:00")).orElseThrow();
        PriceSeriesView fourHours =
                query.series(token, PriceWindow.H4, at("11:22:00")).orElseThrow();

        assertThat(values(day).getLast()).isEqualTo(known("3.00"));
        assertThat(values(fourHours)).doesNotContain(known("3.00"));
        assertThat(fourHours.firstPointAt()).isEmpty();
    }

    @Test
    void theDeadlineOfTheQueryIsUnavailableNeverAnUnknownSeries() throws Exception {
        TokenId token = token();
        PriceSamples.price(jdbc, token, source, at("10:40:00"), "1");
        List<Throwable> failures = new ArrayList<>();

        PriceSamples.whileSamplesLocked(jdbcUrl(), SUPERUSER.user(), SUPERUSER.password(), () -> {
            try {
                query.series(token, PriceWindow.H1, READ_AT);
            } catch (PriceHistoryUnavailableException failure) {
                failures.add(failure);
            }
        });

        assertThat(failures).hasSize(1);
        assertThat(((PriceHistoryUnavailableException) failures.getFirst()).reason())
                .isEqualTo(PriceHistoryUnavailableException.Reason.TIMEOUT);
        assertThat(failures.getFirst().getMessage()).doesNotContain(token.mint());
        assertThat(query.series(token, PriceWindow.H1, READ_AT)).isPresent();
    }

    @Test
    void theStatementsOfTheThreeWindowsNeverScanATableSequentially() {
        TokenId token = token();
        jdbc.sql("""
                        insert into hourly_token_price (chain, mint, hour_start, status, price, recorded_at)
                        select 'solana', 'explain' || (g / 24), h, 'KNOWN', 1, h + interval '2 hours'
                        from generate_series(0, 4799) g,
                             lateral (select cast(:start as timestamptz) + make_interval(hours => g % 24) as h) hours""")
                .param("start", Timestamp.from(at("00:00:00").minus(Duration.ofDays(1))))
                .update();
        TokenId busy = token();
        jdbc.sql("""
                        insert into observation_sample (sample_id, chain, mint, source_id, field, status, value,
                          unknown_reason, observed_at, bucket_start)
                        select gen_random_uuid(), :c, :m, :s, 'PRICE', 'KNOWN', 1, null,
                               cast(:start as timestamptz) + make_interval(secs => g * 300),
                               cast(:start as timestamptz) + make_interval(secs => g * 300)
                        from generate_series(0, 4999) g""")
                .param("c", busy.chain())
                .param("m", busy.mint())
                .param("s", source)
                .param("start", Timestamp.from(at("00:00:00").minus(Duration.ofDays(20))))
                .update();
        jdbc.sql("analyze hourly_token_price").update();
        jdbc.sql("analyze observation_sample").update();

        for (PriceWindow window : PriceWindow.values()) {
            String plan = query.explainSeries(token, window, READ_AT);
            assertThat(plan)
                    .as(window.wire() + "\n" + plan)
                    .doesNotContainPattern("Seq Scan on observation_sample\\b")
                    .doesNotContainPattern("Seq Scan on hourly_token_price\\b");
        }
    }
}
