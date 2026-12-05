package com.memetrade.discovery.api;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 261201-bot-delete-discovery U5 (BR1.2, BR1.3, BR1.5, BR1.6): the policy refused the new version of the default
 * filter; nothing was written (the transaction rolls back, the idempotency key included). The route answers it as a
 * 4xx domain error and the Administration audits it after the rollback (BR3.2).
 */
public class DefaultFilterRefused extends RuntimeException {

    /** The machine code of the refusal, equal to the code of the problem. */
    public enum Code {
        FILTER_INVALID,
        FILTER_BELOW_MINIMUM,
        FILTER_VERSION_CONFLICT,
        FILTER_UNCHANGED
    }

    /** What is wrong with one field. */
    public enum Problem {
        /** Missing, repeated, of another operator, not an exact decimal or with decimals where none is allowed. */
        INVALID,
        /** Below the fixed minimum, or a risk above the MEDIUM bound of the ACTIVE weights. */
        BELOW_MINIMUM
    }

    /**
     * @param field {@code baseVersion}, {@code rules} or the name of a field ({@code LIQUIDITY} ...); an unknown field
     *     is named by its position, {@code rules[2].field}
     * @param minimum the minimum (the maximum for the risk), only with {@link Problem#BELOW_MINIMUM}
     */
    public record Violation(String field, Problem problem, Optional<String> minimum) {

        public Violation {
            Objects.requireNonNull(field, "field");
            Objects.requireNonNull(problem, "problem");
            Objects.requireNonNull(minimum, "minimum");
        }
    }

    private final Code code;
    private final transient List<Violation> violations;
    private final Integer baseVersion;
    private final int currentVersion;

    public DefaultFilterRefused(Code code, List<Violation> violations, Integer baseVersion, int currentVersion) {
        super("The new version of the default filter was refused: " + code, null, false, false);
        this.code = Objects.requireNonNull(code, "code");
        this.violations = List.copyOf(violations);
        this.baseVersion = baseVersion;
        this.currentVersion = currentVersion;
    }

    public Code code() {
        return code;
    }

    public List<Violation> violations() {
        return violations;
    }

    /** The base version sent; empty when the body had none. */
    public Optional<Integer> baseVersion() {
        return Optional.ofNullable(baseVersion);
    }

    public int currentVersion() {
        return currentVersion;
    }
}
