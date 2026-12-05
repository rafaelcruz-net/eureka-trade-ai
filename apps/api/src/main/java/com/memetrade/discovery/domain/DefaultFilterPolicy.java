package com.memetrade.discovery.domain;

import com.memetrade.discovery.api.DefaultFilterCommands.Draft;
import com.memetrade.discovery.api.DefaultFilterCommands.DraftRule;
import com.memetrade.discovery.api.DefaultFilterQuery.Field;
import com.memetrade.discovery.api.DefaultFilterQuery.Operator;
import com.memetrade.discovery.api.DefaultFilterRefused.Code;
import com.memetrade.discovery.api.DefaultFilterRefused.Problem;
import com.memetrade.discovery.api.DefaultFilterRefused.Violation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The policy of a new version of the default filter (261201-bot-delete-discovery U5; BR1.2, BR1.3, BR1.5, BR1.6, BR2.1;
 * security-design.md SD-2). A PURE function: no I/O, no clock. The checks run in a fixed order and the first one that
 * fails decides the answer: the shape (BR1.2), the fixed minimums (BR1.3, the risk up to the MEDIUM bound of the ACTIVE
 * weights), the base version (BR1.5) and the equal values (BR1.6). An accepted draft says whether it loosens any field
 * (BR2.1), even when another field tightens. Every comparison is decimal ({@code compareTo}): 50000 equals 50000.00.
 */
public final class DefaultFilterPolicy {

    /** BR1.3: the fixed minimums of a version created by an administrator. */
    public static final BigDecimal LIQUIDITY_MIN = new BigDecimal("10000");

    public static final BigDecimal VOLUME_24H_MIN = new BigDecimal("10000");
    public static final int HOLDERS_MIN = 50;
    public static final int AGE_MINUTES_MIN = 10;

    /** A non-negative exact decimal as text: digits, optionally a point and digits (no sign, no exponent). */
    private static final Pattern DECIMAL = Pattern.compile("^\\d{1,20}(\\.\\d{1,20})?$");

    /** The US$ columns are {@code numeric(38,6)}: a seventh decimal would be rounded by the database. */
    private static final int MAX_SCALE = 6;

    /** The integer columns ({@code integer}, {@code smallint}): at most 9 digits so the value fits an int. */
    private static final Pattern WHOLE = Pattern.compile("^\\d{1,9}$");

    private DefaultFilterPolicy() {}

    /** The five values of a version, in exact units. */
    public record FilterValues(
            BigDecimal liquidityMin, BigDecimal volume24hMin, int holdersMin, int ageMinutesMin, int riskScoreMax) {

        public static FilterValues of(DefaultFilterVersion version) {
            return new FilterValues(
                    version.liquidityMin(),
                    version.volume24hMin(),
                    version.holdersMin(),
                    version.ageMinutesMin(),
                    version.riskScoreMax());
        }
    }

    /** The answer of the policy. */
    public sealed interface Outcome permits Accepted, Violations {}

    /**
     * @param version the number of the new version, always the version in force + 1
     * @param values the five values to write
     * @param loosened whether any field became less demanding than in the version in force (BR2.1)
     */
    public record Accepted(int version, FilterValues values, boolean loosened) implements Outcome {}

    /** A refusal with its code and the field of each problem (empty for a conflict or equal values). */
    public record Violations(Code code, List<Violation> violations) implements Outcome {

        public Violations {
            violations = List.copyOf(violations);
        }
    }

    /**
     * @param draft what the administrator sent
     * @param current the version in force
     * @param mediumMax the upper bound of the MEDIUM band of the ACTIVE weights (BR1.3, BR1.4)
     */
    public static Outcome check(Draft draft, DefaultFilterVersion current, int mediumMax) {
        List<Violation> shape = new ArrayList<>();
        Map<Field, String> texts = shape(draft, shape);
        if (!shape.isEmpty()) {
            return new Violations(Code.FILTER_INVALID, shape);
        }
        FilterValues values = new FilterValues(
                new BigDecimal(texts.get(Field.LIQUIDITY)),
                new BigDecimal(texts.get(Field.VOLUME_24H)),
                Integer.parseInt(texts.get(Field.HOLDERS)),
                Integer.parseInt(texts.get(Field.AGE_MINUTES)),
                Integer.parseInt(texts.get(Field.RISK_SCORE)));
        List<Violation> minimums = minimums(values, mediumMax);
        if (!minimums.isEmpty()) {
            return new Violations(Code.FILTER_BELOW_MINIMUM, minimums);
        }
        if (draft.baseVersion() != current.version()) {
            return new Violations(Code.FILTER_VERSION_CONFLICT, List.of());
        }
        FilterValues now = FilterValues.of(current);
        if (equal(values, now)) {
            return new Violations(Code.FILTER_UNCHANGED, List.of());
        }
        return new Accepted(current.version() + 1, values, loosens(values, now));
    }

    /** BR2.1: a field is loosened when it becomes less demanding, whatever the other fields do. */
    public static boolean loosens(FilterValues proposed, FilterValues current) {
        return proposed.liquidityMin().compareTo(current.liquidityMin()) < 0
                || proposed.volume24hMin().compareTo(current.volume24hMin()) < 0
                || proposed.holdersMin() < current.holdersMin()
                || proposed.ageMinutesMin() < current.ageMinutesMin()
                || proposed.riskScoreMax() > current.riskScoreMax();
    }

    private static boolean equal(FilterValues proposed, FilterValues current) {
        return proposed.liquidityMin().compareTo(current.liquidityMin()) == 0
                && proposed.volume24hMin().compareTo(current.volume24hMin()) == 0
                && proposed.holdersMin() == current.holdersMin()
                && proposed.ageMinutesMin() == current.ageMinutesMin()
                && proposed.riskScoreMax() == current.riskScoreMax();
    }

    /** BR1.2: exactly five rules, one per field, with the fixed operator and an exact, non-negative value. */
    private static Map<Field, String> shape(Draft draft, List<Violation> violations) {
        Map<Field, String> texts = new EnumMap<>(Field.class);
        if (draft == null || draft.baseVersion() == null) {
            violations.add(invalid("baseVersion"));
        }
        List<DraftRule> rules = draft == null ? null : draft.rules();
        if (rules == null || rules.size() != Field.values().length) {
            violations.add(invalid("rules"));
        }
        if (rules == null) {
            return texts;
        }
        for (int index = 0; index < rules.size(); index++) {
            DraftRule rule = rules.get(index);
            Optional<Field> field = field(rule);
            if (field.isEmpty()) {
                violations.add(invalid("rules[" + index + "].field"));
                continue;
            }
            Field named = field.get();
            if (texts.containsKey(named)) {
                violations.add(invalid(named.name()));
                continue;
            }
            texts.put(named, rule.value());
            if (!operatorOf(named).name().equals(rule.operator()) || !valueFits(named, rule.value())) {
                violations.add(invalid(named.name()));
            }
        }
        for (Field missing : Field.values()) {
            if (!texts.containsKey(missing) && rules.size() == Field.values().length) {
                violations.add(invalid(missing.name()));
            }
        }
        return texts;
    }

    private static Optional<Field> field(DraftRule rule) {
        if (rule == null || rule.field() == null) {
            return Optional.empty();
        }
        for (Field candidate : Field.values()) {
            if (candidate.name().equals(rule.field())) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    /** The fixed operator: a minimum for the four market fields, a maximum for the risk. */
    public static Operator operatorOf(Field field) {
        return field == Field.RISK_SCORE ? Operator.LTE : Operator.GTE;
    }

    private static boolean valueFits(Field field, String value) {
        if (value == null) {
            return false;
        }
        return switch (field) {
            case LIQUIDITY, VOLUME_24H ->
                DECIMAL.matcher(value).matches() && new BigDecimal(value).scale() <= MAX_SCALE;
            case HOLDERS, AGE_MINUTES, RISK_SCORE -> WHOLE.matcher(value).matches();
        };
    }

    /** BR1.3: every field below its minimum is listed with the minimum (the maximum for the risk). */
    private static List<Violation> minimums(FilterValues values, int mediumMax) {
        List<Violation> violations = new ArrayList<>();
        if (values.liquidityMin().compareTo(LIQUIDITY_MIN) < 0) {
            violations.add(below(Field.LIQUIDITY, LIQUIDITY_MIN.toPlainString()));
        }
        if (values.volume24hMin().compareTo(VOLUME_24H_MIN) < 0) {
            violations.add(below(Field.VOLUME_24H, VOLUME_24H_MIN.toPlainString()));
        }
        if (values.holdersMin() < HOLDERS_MIN) {
            violations.add(below(Field.HOLDERS, Integer.toString(HOLDERS_MIN)));
        }
        if (values.ageMinutesMin() < AGE_MINUTES_MIN) {
            violations.add(below(Field.AGE_MINUTES, Integer.toString(AGE_MINUTES_MIN)));
        }
        if (values.riskScoreMax() > mediumMax) {
            violations.add(below(Field.RISK_SCORE, Integer.toString(mediumMax)));
        }
        return violations;
    }

    private static Violation invalid(String field) {
        return new Violation(field, Problem.INVALID, Optional.empty());
    }

    private static Violation below(Field field, String minimum) {
        return new Violation(field.name(), Problem.BELOW_MINIMUM, Optional.of(minimum));
    }
}
