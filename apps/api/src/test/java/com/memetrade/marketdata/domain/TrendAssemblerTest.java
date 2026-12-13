package com.memetrade.marketdata.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.api.TokenTrendView;
import com.memetrade.marketdata.api.TrendDirection;
import com.memetrade.marketdata.api.TrendPoint;
import com.memetrade.marketdata.domain.TrendAssembler.TrendSample;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 261211-canvas-charts U2, Step 3, written BEFORE the code (BR2.1, BR2.2, BR2.4, BR3.2; NFR2.2, NFR12.1): the trend of
 * the last 24 UTC hours (23 closed hours and the current one) and the single direction rule of 1% without a division.
 * Fixed instant 12:30:00 UTC: the first hour starts at 13:00 of the day before and the current one at 12:00.
 */
class TrendAssemblerTest {

    private static final Instant NOW = Instant.parse("2026-12-13T12:30:00Z");
    private static final Instant FIRST_HOUR = Instant.parse("2026-12-12T13:00:00Z");
    private static final Instant CURRENT_HOUR = Instant.parse("2026-12-13T12:00:00Z");
    private static final TokenId TOKEN = new TokenId("solana", "So11111111111111111111111111111111111111112");
    private static final TokenId OTHER = new TokenId("solana", "Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB");

    private static TrendSample sample(TokenId token, String source, Instant at, String value) {
        return new TrendSample(token, source, at, new BigDecimal(value));
    }

    private static TokenTrendView only(List<TokenTrendView> trends) {
        assertThat(trends).hasSize(1);
        return trends.getFirst();
    }

    private static TrendDirection direction(String first, String last) {
        return TrendDirections.of(new BigDecimal(first), new BigDecimal(last));
    }

    @Test
    void theTrendHasTheTwentyThreeClosedHoursAndTheCurrentOne() {
        List<TrendSample> samples = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            samples.add(sample(
                    TOKEN, "sim-a", FIRST_HOUR.plus(Duration.ofHours(hour)).plusSeconds(60), "1." + hour));
        }
        // One hour before the first one never counts.
        samples.add(sample(TOKEN, "sim-a", FIRST_HOUR.minusSeconds(1), "9"));

        TokenTrendView trend = only(TrendAssembler.assemble(List.of(TOKEN), samples, NOW));

        assertThat(trend.points()).hasSize(24);
        assertThat(trend.points().getFirst().at()).isEqualTo(FIRST_HOUR.plusSeconds(60));
        assertThat(trend.points().getLast().at()).isEqualTo(CURRENT_HOUR.plusSeconds(60));
        assertThat(trend.points()).extracting(TrendPoint::at).isSorted();
        assertThat(TrendAssembler.firstHourStart(NOW)).isEqualTo(FIRST_HOUR);
    }

    @Test
    void eachPointIsTheLastSampleOfItsHourUpToNow() {
        Instant early = CURRENT_HOUR.plus(Duration.ofMinutes(5));
        Instant last = CURRENT_HOUR.plus(Duration.ofMinutes(25));
        Instant future = NOW.plusSeconds(1);

        TokenTrendView trend = only(TrendAssembler.assemble(
                List.of(TOKEN),
                List.of(
                        sample(TOKEN, "sim-a", early, "1.00"),
                        sample(TOKEN, "sim-a", last, "1.05"),
                        sample(TOKEN, "sim-a", future, "7.00")),
                NOW));

        assertThat(trend.points()).containsExactly(new TrendPoint(last, new BigDecimal("1.05")));
    }

    @Test
    void aTieOfTheInstantGoesToTheSmallestSource() {
        Instant at = CURRENT_HOUR.plus(Duration.ofMinutes(10));

        TokenTrendView trend = only(TrendAssembler.assemble(
                List.of(TOKEN), List.of(sample(TOKEN, "sim-b", at, "2.00"), sample(TOKEN, "sim-a", at, "1.00")), NOW));

        assertThat(trend.points()).containsExactly(new TrendPoint(at, new BigDecimal("1.00")));
    }

    @Test
    void anHourWithoutASampleHasNoPointAndNothingIsInventedNorZero() {
        Instant third = FIRST_HOUR.plus(Duration.ofHours(2)).plusSeconds(30);
        Instant sixth = FIRST_HOUR.plus(Duration.ofHours(5)).plusSeconds(30);

        TokenTrendView trend = only(TrendAssembler.assemble(
                List.of(TOKEN),
                List.of(sample(TOKEN, "sim-a", third, "1.00"), sample(TOKEN, "sim-a", sixth, "1.20")),
                NOW));

        assertThat(trend.points())
                .containsExactly(
                        new TrendPoint(third, new BigDecimal("1.00")), new TrendPoint(sixth, new BigDecimal("1.20")));
        assertThat(trend.points()).noneMatch(point -> point.price().signum() == 0);
        assertThat(trend.direction()).isEqualTo(TrendDirection.UP);
    }

    @Test
    void aTokenWithoutSamplesHasAnEmptyListAndInsufficientInTheOrderAsked() {
        List<TokenTrendView> trends = TrendAssembler.assemble(
                List.of(OTHER, TOKEN), List.of(sample(TOKEN, "sim-a", CURRENT_HOUR.plusSeconds(5), "1.00")), NOW);

        assertThat(trends).extracting(TokenTrendView::token).containsExactly(OTHER, TOKEN);
        assertThat(trends.getFirst().points()).isEmpty();
        assertThat(trends.getFirst().direction()).isEqualTo(TrendDirection.INSUFFICIENT);
        assertThat(trends.get(1).points()).hasSize(1);
        assertThat(trends.get(1).direction()).isEqualTo(TrendDirection.INSUFFICIENT);
    }

    @Test
    void theSamplesOfEachTokenStayWithTheirToken() {
        List<TokenTrendView> trends = TrendAssembler.assemble(
                List.of(TOKEN, OTHER),
                List.of(
                        sample(OTHER, "sim-a", FIRST_HOUR.plusSeconds(5), "2.00"),
                        sample(TOKEN, "sim-a", FIRST_HOUR.plusSeconds(5), "1.00"),
                        sample(OTHER, "sim-a", CURRENT_HOUR.plusSeconds(5), "1.00"),
                        sample(TOKEN, "sim-a", CURRENT_HOUR.plusSeconds(5), "1.50")),
                NOW);

        assertThat(trends.getFirst().direction()).isEqualTo(TrendDirection.UP);
        assertThat(trends.get(1).direction()).isEqualTo(TrendDirection.DOWN);
    }

    @Test
    void ninetyNineHundredthsOfOnePercentIsFlat() {
        assertThat(direction("1.0000", "1.0099")).isEqualTo(TrendDirection.FLAT);
        assertThat(direction("1.0000", "0.9901")).isEqualTo(TrendDirection.FLAT);
        assertThat(direction("1.0000", "1.0000")).isEqualTo(TrendDirection.FLAT);
    }

    @Test
    void exactlyOnePercentIsUpOrDown() {
        assertThat(direction("1.0000", "1.0100")).isEqualTo(TrendDirection.UP);
        assertThat(direction("1.0000", "0.9900")).isEqualTo(TrendDirection.DOWN);
        // Tiny prices keep the exact comparison: no division, no rounding.
        assertThat(direction("0.00000003", "0.0000000303")).isEqualTo(TrendDirection.UP);
        assertThat(direction("0.00000003", "0.0000000302")).isEqualTo(TrendDirection.FLAT);
    }

    @Test
    void oneSinglePointOrAFirstPriceOfZeroIsInsufficient() {
        TrendPoint one = new TrendPoint(CURRENT_HOUR, new BigDecimal("1.00"));
        TrendPoint zero = new TrendPoint(FIRST_HOUR, BigDecimal.ZERO);

        assertThat(TrendDirections.of(List.of())).isEqualTo(TrendDirection.INSUFFICIENT);
        assertThat(TrendDirections.of(List.of(one))).isEqualTo(TrendDirection.INSUFFICIENT);
        assertThat(TrendDirections.of(List.of(zero, one))).isEqualTo(TrendDirection.INSUFFICIENT);
        assertThat(direction("0", "1.00")).isEqualTo(TrendDirection.INSUFFICIENT);
    }

    @Test
    void theDirectionOfASeriesComparesOnlyItsFirstAndLastPoints() {
        List<TrendPoint> points = List.of(
                new TrendPoint(FIRST_HOUR, new BigDecimal("1.00")),
                new TrendPoint(FIRST_HOUR.plusSeconds(3600), new BigDecimal("5.00")),
                new TrendPoint(CURRENT_HOUR, new BigDecimal("0.98")));

        assertThat(TrendDirections.of(points)).isEqualTo(TrendDirection.DOWN);
    }
}
