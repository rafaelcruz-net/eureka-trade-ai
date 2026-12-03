package com.memetrade.decision.domain;

import com.memetrade.decision.api.SelectionInput;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionResult;
import com.memetrade.decision.api.SelectionResult.SelectedToken;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.TokenId;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The selection of the tokens of one cycle (261201-bot-delete-discovery U1; BR2.1 to BR2.3, BR2.7, BR2.8; NFR5.6 to
 * NFR5.8). A PURE function of the {@link SelectionInput}: the database already filtered the candidates (BR2.9), and the
 * decision, the authority (D-02), applies every rule again with inclusive bounds and leaves out any token with one of
 * the five fields UNKNOWN, stale or divergent, or without an AVAILABLE assessment. At most {@value #MAX_SELECTED}, by
 * liquidity descending and the mint as tie-breaker. Every open position outside them is EXIT_ONLY.
 *
 * <p>A TOKENS bot keeps the behaviour of before the U1 ({@link TokenSelectionResolver}), all its tokens SELECTED.
 */
public final class DiscoverySelection {

    public static final int MAX_SELECTED = TokenSelectionResolver.MAX_SELECTED;

    private static final List<MarketField> FIELDS =
            List.of(MarketField.LIQUIDITY, MarketField.VOLUME_24H, MarketField.HOLDERS, MarketField.CREATED_AT);

    private DiscoverySelection() {}

    /** A guarded decision: {@code buyDiscarded} when a BUY for an EXIT_ONLY mint was replaced (NFR5.8). */
    public record Guarded(DecisionOutcome outcome, boolean buyDiscarded) {}

    public static SelectionResult select(SelectionInput input) {
        if (input.status() != SelectionStatus.READ) {
            return new SelectionResult(input.status(), List.of(), distinct(input.openPositions()), 0);
        }
        if (input.kind() == SelectionKind.TOKENS) {
            return tokens(input);
        }
        List<ListedToken> passed = new ArrayList<>();
        for (ListedToken candidate : input.candidates()) {
            if (eligible(candidate)
                    && input.rules().stream().allMatch(rule -> accepts(rule, candidate, input.snapshotAt()))) {
                passed.add(candidate);
            }
        }
        passed.sort(Comparator.comparing((ListedToken token) ->
                        known(token, MarketField.LIQUIDITY).orElseThrow())
                .reversed()
                .thenComparing(token -> token.token().mint()));
        List<SelectedToken> selected = passed.stream()
                .limit(MAX_SELECTED)
                .map(DiscoverySelection::selected)
                .toList();
        int mismatches = input.candidates().size() - passed.size();
        return new SelectionResult(
                SelectionStatus.READ, selected, exitOnly(selected, input.openPositions()), mismatches);
    }

    /**
     * NFR5.8: the engine never buys a mint with a position, so a BUY for an EXIT_ONLY mint is a defect; it is replaced
     * by NO_TRADE before the barrier and reported to the caller, which logs it at ERROR and counts it.
     */
    public static Guarded guard(DecisionOutcome outcome, SelectionResult result) {
        if (outcome.action() != DecisionAction.BUY || outcome.token().isEmpty()) {
            return new Guarded(outcome, false);
        }
        if (result.marks().get(outcome.token().get()) != SelectionResult.Mark.EXIT_ONLY) {
            return new Guarded(outcome, false);
        }
        TokenId token = outcome.token().get();
        DecisionOutcome discarded = new DecisionOutcome(
                DecisionAction.NO_TRADE,
                Optional.of(token),
                Optional.of(NoTradeReason.NO_SIGNAL),
                Optional.empty(),
                Optional.empty(),
                outcome.factors(),
                DecisionText.noTrade(NoTradeReason.NO_SIGNAL, Optional.of(token)),
                outcome.validUntil());
        return new Guarded(discarded, true);
    }

    private static SelectionResult tokens(SelectionInput input) {
        List<TokenId> resolved = TokenSelectionResolver.resolve(
                input.explicitTokens(), input.rules(), input.candidates(), List.of(), input.snapshotAt());
        List<SelectedToken> selected = new ArrayList<>();
        for (TokenId token : resolved) {
            Optional<ListedToken> listed = input.candidates().stream()
                    .filter(candidate -> candidate.token().equals(token))
                    .findFirst();
            selected.add(listed.map(DiscoverySelection::selected)
                    .orElseGet(() -> new SelectedToken(token, null, Map.of(), Optional.empty())));
        }
        return new SelectionResult(SelectionStatus.READ, selected, exitOnly(selected, input.openPositions()), 0);
    }

    /** BR2.3: the five fields KNOWN, fresh and without divergence, and an AVAILABLE assessment with a score. */
    private static boolean eligible(ListedToken token) {
        for (MarketField field : FIELDS) {
            ResolvedField resolved = token.fields().get(field);
            if (resolved == null
                    || resolved.divergent()
                    || !(resolved.value() instanceof MarketValue.Known known)
                    || known.stale()) {
                return false;
            }
        }
        return token.risk().status().filter("AVAILABLE"::equals).isPresent()
                && token.risk().score().isPresent();
    }

    private static boolean accepts(SelectionRule rule, ListedToken token, Instant now) {
        BigDecimal observed =
                switch (rule.field()) {
                    case LIQUIDITY -> known(token, MarketField.LIQUIDITY).orElseThrow();
                    case VOLUME_24H -> known(token, MarketField.VOLUME_24H).orElseThrow();
                    case HOLDERS -> known(token, MarketField.HOLDERS).orElseThrow();
                    case AGE_MINUTES ->
                        ageMinutes(known(token, MarketField.CREATED_AT).orElseThrow(), now);
                    case RISK_SCORE -> BigDecimal.valueOf(token.risk().score().orElseThrow());
                };
        return rule.accepts(observed);
    }

    /** Whole minutes since the creation (epoch seconds), truncated: 59 min 59 s is 59. */
    private static BigDecimal ageMinutes(BigDecimal createdEpochSeconds, Instant now) {
        return BigDecimal.valueOf((now.getEpochSecond() - createdEpochSeconds.longValue()) / 60);
    }

    private static Optional<BigDecimal> known(ListedToken token, MarketField field) {
        ResolvedField resolved = token.fields().get(field);
        if (resolved != null && resolved.value() instanceof MarketValue.Known known) {
            return Optional.of(known.value());
        }
        return Optional.empty();
    }

    private static SelectedToken selected(ListedToken token) {
        Map<MarketField, ResolvedField> fields = new EnumMap<>(MarketField.class);
        FIELDS.forEach(field -> {
            ResolvedField value = token.fields().get(field);
            if (value != null) {
                fields.put(field, value);
            }
        });
        return new SelectedToken(
                token.token(), token.symbol(), fields, token.risk().score());
    }

    private static List<TokenId> exitOnly(List<SelectedToken> selected, List<TokenId> positions) {
        Set<TokenId> chosen = new LinkedHashSet<>();
        selected.forEach(token -> chosen.add(token.token()));
        return distinct(positions).stream()
                .filter(token -> !chosen.contains(token))
                .toList();
    }

    private static List<TokenId> distinct(List<TokenId> tokens) {
        return List.copyOf(new LinkedHashSet<>(tokens));
    }
}
