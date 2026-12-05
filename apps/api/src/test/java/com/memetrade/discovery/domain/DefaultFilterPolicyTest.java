package com.memetrade.discovery.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.discovery.api.DefaultFilterCommands.Draft;
import com.memetrade.discovery.api.DefaultFilterCommands.DraftRule;
import com.memetrade.discovery.api.DefaultFilterRefused.Code;
import com.memetrade.discovery.api.DefaultFilterRefused.Problem;
import com.memetrade.discovery.api.DefaultFilterRefused.Violation;
import com.memetrade.discovery.domain.DefaultFilterPolicy.Accepted;
import com.memetrade.discovery.domain.DefaultFilterPolicy.Outcome;
import com.memetrade.discovery.domain.DefaultFilterPolicy.Violations;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Step 3 of 261201-bot-delete-discovery U5 (BR1.2, BR1.3, BR1.5, BR1.6, BR2.1; NFR3.4; security-design.md SD-2): the
 * pure policy of a new version, without a database. The version in force is the version 1 of the migration (50000,
 * 100000, 200, 60 and risk 69) and the MEDIUM bound of the ACTIVE weights is 69.
 */
class DefaultFilterPolicyTest {

    private static final int MEDIUM_MAX = 69;

    private static final DefaultFilterVersion V1 = new DefaultFilterVersion(
            1,
            new BigDecimal("50000"),
            new BigDecimal("100000"),
            200,
            60,
            69,
            1,
            "migration",
            Instant.parse("2026-12-02T00:00:00Z"));

    private static Draft draft(int base, String liquidity, String volume, String holders, String age, String risk) {
        return new Draft(
                base,
                List.of(
                        new DraftRule("LIQUIDITY", "GTE", liquidity),
                        new DraftRule("VOLUME_24H", "GTE", volume),
                        new DraftRule("HOLDERS", "GTE", holders),
                        new DraftRule("AGE_MINUTES", "GTE", age),
                        new DraftRule("RISK_SCORE", "LTE", risk)));
    }

    private static Violations refused(Outcome outcome) {
        assertThat(outcome).isInstanceOf(Violations.class);
        return (Violations) outcome;
    }

    /** One field a step below its minimum and the others at the minimum: only that field, with the minimum. */
    @ParameterizedTest
    @CsvSource({
        "LIQUIDITY,   9999.999999, 10000,  50, 10, 69, 10000",
        "VOLUME_24H,  10000,  9999.99,     50, 10, 69, 10000",
        "HOLDERS,     10000,  10000,       49, 10, 69, 50",
        "AGE_MINUTES, 10000,  10000,       50,  9, 69, 10",
        "RISK_SCORE,  10000,  10000,       50, 10, 70, 69"
    })
    void aFieldOneStepBelowItsMinimumIsRefusedWithTheMinimum(
            String field, String liquidity, String volume, String holders, String age, String risk, String minimum) {
        Violations refusal =
                refused(DefaultFilterPolicy.check(draft(1, liquidity, volume, holders, age, risk), V1, MEDIUM_MAX));

        assertThat(refusal.code()).isEqualTo(Code.FILTER_BELOW_MINIMUM);
        assertThat(refusal.violations())
                .containsExactly(new Violation(field, Problem.BELOW_MINIMUM, Optional.of(minimum)));
    }

    @Test
    void everyFieldExactlyAtItsMinimumIsAcceptedAndLoosens() {
        Outcome outcome = DefaultFilterPolicy.check(draft(1, "10000", "10000.00", "50", "10", "69"), V1, MEDIUM_MAX);

        assertThat(outcome).isInstanceOf(Accepted.class);
        Accepted accepted = (Accepted) outcome;
        assertThat(accepted.version()).isEqualTo(2);
        assertThat(accepted.loosened()).isTrue();
        assertThat(accepted.values().volume24hMin()).isEqualByComparingTo("10000");
        assertThat(accepted.values().riskScoreMax()).isEqualTo(69);
    }

    @Test
    void aRiskAboveTheMediumBoundOfTheActiveWeightsIsBelowTheMinimum() {
        Violations refusal = refused(DefaultFilterPolicy.check(draft(1, "60000", "120000", "250", "90", "60"), V1, 55));

        assertThat(refusal.code()).isEqualTo(Code.FILTER_BELOW_MINIMUM);
        assertThat(refusal.violations())
                .containsExactly(new Violation("RISK_SCORE", Problem.BELOW_MINIMUM, Optional.of("55")));
    }

    @Test
    void aSwappedOperatorAMissingFieldOrARepeatedFieldIsInvalid() {
        List<DraftRule> swapped =
                new ArrayList<>(draft(1, "60000", "120000", "250", "90", "60").rules());
        swapped.set(4, new DraftRule("RISK_SCORE", "GTE", "60"));
        Violations operator = refused(DefaultFilterPolicy.check(new Draft(1, swapped), V1, MEDIUM_MAX));
        assertThat(operator.code()).isEqualTo(Code.FILTER_INVALID);
        assertThat(operator.violations()).extracting(Violation::field).containsExactly("RISK_SCORE");

        List<DraftRule> repeated = new ArrayList<>(swapped);
        repeated.set(4, new DraftRule("HOLDERS", "GTE", "300"));
        Violations twice = refused(DefaultFilterPolicy.check(new Draft(1, repeated), V1, MEDIUM_MAX));
        assertThat(twice.violations()).extracting(Violation::field).containsExactly("HOLDERS", "RISK_SCORE");

        Violations missing = refused(DefaultFilterPolicy.check(new Draft(null, repeated.subList(0, 4)), V1, 69));
        assertThat(missing.code()).isEqualTo(Code.FILTER_INVALID);
        assertThat(missing.violations()).extracting(Violation::field).contains("baseVersion", "rules");
    }

    /** BR1.2: holders, age and risk are whole numbers; no value is negative, signed or written as an exponent. */
    @ParameterizedTest
    @CsvSource({
        "HOLDERS,     60000, 120000, 250.0, 90,   60",
        "AGE_MINUTES, 60000, 120000, 250,   90.5, 60",
        "RISK_SCORE,  60000, 120000, 250,   90,   60.00",
        "LIQUIDITY,   -60000, 120000, 250,  90,   60",
        "VOLUME_24H,  60000, 1.2E5,  250,   90,   60",
        "LIQUIDITY,   60000.1234567, 120000, 250, 90, 60"
    })
    void decimalsWhereNoneIsAllowedOrANonExactNumberAreInvalid(
            String field, String liquidity, String volume, String holders, String age, String risk) {
        Violations refusal =
                refused(DefaultFilterPolicy.check(draft(1, liquidity, volume, holders, age, risk), V1, MEDIUM_MAX));

        assertThat(refusal.code()).isEqualTo(Code.FILTER_INVALID);
        assertThat(refusal.violations()).containsExactly(new Violation(field, Problem.INVALID, Optional.empty()));
    }

    @Test
    void anOldBaseVersionIsAConflictAfterTheShapeAndTheMinimums() {
        Violations conflict =
                refused(DefaultFilterPolicy.check(draft(0, "60000", "120000", "250", "90", "60"), V1, MEDIUM_MAX));
        assertThat(conflict.code()).isEqualTo(Code.FILTER_VERSION_CONFLICT);
        assertThat(conflict.violations()).isEmpty();

        Violations minimumFirst =
                refused(DefaultFilterPolicy.check(draft(0, "60000", "120000", "10", "90", "60"), V1, MEDIUM_MAX));
        assertThat(minimumFirst.code()).isEqualTo(Code.FILTER_BELOW_MINIMUM);
    }

    @Test
    void theSameValuesWithAnotherScaleAreUnchanged() {
        Violations unchanged = refused(
                DefaultFilterPolicy.check(draft(1, "50000.00", "100000.000000", "200", "60", "69"), V1, MEDIUM_MAX));

        assertThat(unchanged.code()).isEqualTo(Code.FILTER_UNCHANGED);
    }

    @Test
    void loosenOneFieldAndTightenAnotherIsALoosening() {
        Accepted mixed =
                (Accepted) DefaultFilterPolicy.check(draft(1, "40000", "500000", "1000", "600", "30"), V1, MEDIUM_MAX);
        assertThat(mixed.loosened()).isTrue();

        Accepted tighter =
                (Accepted) DefaultFilterPolicy.check(draft(1, "50000.01", "100000", "200", "60", "69"), V1, MEDIUM_MAX);
        assertThat(tighter.loosened()).isFalse();
        assertThat(tighter.values().liquidityMin()).isEqualByComparingTo("50000.01");
    }
}
