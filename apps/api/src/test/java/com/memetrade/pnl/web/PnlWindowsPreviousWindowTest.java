package com.memetrade.pnl.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.pnl.domain.PeriodTotals;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.web.QueryParameters;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * 261216-web-canvas-fidelity U3, Step 8 (test after the layer; C2; BR3.3; NFR8.22): the previous window of the
 * comparison is read from {@code previousFrom} and {@code previousTo} without the database, with the instant of the
 * fixed clock; each refusal is {@code 400 VALIDATION_FAILED} with its own reason, in the order of the rules.
 */
class PnlWindowsPreviousWindowTest {

    private static final Instant NOW = Instant.parse("2026-10-28T12:00:00Z");

    @Test
    void withoutBothParametersThereIsNoComparisonAndNoViolation() {
        assertThat(read(params())).isEmpty();
    }

    @Test
    void aValidWindowOfAtMostSevenDaysInsideTheRetentionIsAccepted() {
        Instant from = NOW.minus(Duration.ofDays(14));
        Instant to = from.plus(Duration.ofDays(7));

        assertThat(read(params("previousFrom", from.toString(), "previousTo", to.toString())))
                .contains(new PeriodTotals.Window(from, to));
    }

    @Test
    void onlyOneOfTheTwoParametersIsIncomplete() {
        assertRefused(params("previousFrom", NOW.minusSeconds(60).toString()), "PREVIOUS_WINDOW_INCOMPLETE");
        assertRefused(params("previousTo", NOW.toString()), "PREVIOUS_WINDOW_INCOMPLETE");
    }

    @Test
    void anInvertedOrEmptyWindowIsInverted() {
        assertRefused(
                params(
                        "previousFrom",
                        NOW.toString(),
                        "previousTo",
                        NOW.minusSeconds(60).toString()),
                "PREVIOUS_WINDOW_INVERTED");
        assertRefused(params("previousFrom", NOW.toString(), "previousTo", NOW.toString()), "PREVIOUS_WINDOW_INVERTED");
    }

    @Test
    void aWindowThatEndsAfterNowIsFuture() {
        assertRefused(
                params(
                        "previousFrom",
                        NOW.minusSeconds(60).toString(),
                        "previousTo",
                        NOW.plusSeconds(1).toString()),
                "PREVIOUS_WINDOW_FUTURE");
    }

    @Test
    void aWindowLongerThanSevenDaysIsTooLong() {
        assertRefused(
                params(
                        "previousFrom",
                        NOW.minus(Duration.ofDays(7)).minusSeconds(1).toString(),
                        "previousTo",
                        NOW.toString()),
                "PREVIOUS_WINDOW_TOO_LONG");
    }

    @Test
    void aStartOlderThanThe31DaysOfTheSnapshotsIsOutOfRetention() {
        Instant from = NOW.minus(Duration.ofDays(31)).minusSeconds(1);

        assertRefused(
                params(
                        "previousFrom",
                        from.toString(),
                        "previousTo",
                        from.plus(Duration.ofHours(2)).toString()),
                "PREVIOUS_WINDOW_OUT_OF_RETENTION");
        Instant limit = NOW.minus(Duration.ofDays(31));
        assertThat(read(params(
                        "previousFrom",
                        limit.toString(),
                        "previousTo",
                        limit.plus(Duration.ofHours(2)).toString())))
                .contains(new PeriodTotals.Window(limit, limit.plus(Duration.ofHours(2))));
    }

    @Test
    void anInstantThatIsNotIso8601IsRefusedOnItsField() {
        assertThatThrownBy(() -> read(params("previousFrom", "ontem", "previousTo", NOW.toString())))
                .isInstanceOf(ApiException.class)
                .satisfies(failure -> assertThat(((ApiException) failure).fields())
                        .anySatisfy(violation -> assertThat(violation.field()).isEqualTo("previousFrom")));
    }

    private static Optional<PeriodTotals.Window> read(MultiValueMap<String, String> values) {
        QueryParameters query = QueryParameters.of(values, Set.of("previousFrom", "previousTo"));
        Optional<PeriodTotals.Window> window = PnlWindows.readPrevious(query, NOW);
        query.validate();
        return window;
    }

    private static void assertRefused(MultiValueMap<String, String> values, String reason) {
        assertThatThrownBy(() -> read(values)).isInstanceOf(ApiException.class).satisfies(failure -> {
            ApiException refused = (ApiException) failure;
            assertThat(refused.code()).isEqualTo(ErrorCode.VALIDATION_FAILED);
            assertThat(refused.reason()).isEqualTo(reason);
        });
    }

    private static MultiValueMap<String, String> params(String... pairs) {
        MultiValueMap<String, String> values = new LinkedMultiValueMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.add(pairs[i], pairs[i + 1]);
        }
        return values;
    }
}
