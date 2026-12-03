package com.memetrade.decision.api;

import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.TokenId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The tokens one cycle evaluates (261201-bot-delete-discovery U1, BR2.2, BR2.7): at most 10 SELECTED tokens, then each
 * open position outside them marked EXIT_ONLY (the engine may only sell or hold those).
 *
 * @param mismatches candidates of the database the domain refused again (NFR5.6)
 */
public record SelectionResult(
        SelectionStatus status, List<SelectedToken> selected, List<TokenId> exitOnly, int mismatches) {

    public enum Mark {
        SELECTED,
        EXIT_ONLY
    }

    /** A chosen token with the five fields observed at the read (never UNKNOWN in a discovery selection). */
    public record SelectedToken(
            TokenId token, String symbol, Map<MarketField, ResolvedField> fields, Optional<Integer> riskScore) {
        public SelectedToken {
            Objects.requireNonNull(token, "token");
            fields = Map.copyOf(fields);
            Objects.requireNonNull(riskScore, "riskScore");
        }
    }

    public SelectionResult {
        Objects.requireNonNull(status, "status");
        selected = List.copyOf(selected);
        exitOnly = List.copyOf(exitOnly);
    }

    /** Every token in the order of the request: the selected ones, then the exit-only ones. */
    public List<TokenId> tokens() {
        List<TokenId> tokens = new ArrayList<>();
        selected.forEach(token -> tokens.add(token.token()));
        tokens.addAll(exitOnly);
        return List.copyOf(tokens);
    }

    /** The mark of each token, in the order of {@link #tokens()}. */
    public Map<TokenId, Mark> marks() {
        Map<TokenId, Mark> marks = new LinkedHashMap<>();
        selected.forEach(token -> marks.put(token.token(), Mark.SELECTED));
        exitOnly.forEach(token -> marks.put(token, Mark.EXIT_ONLY));
        return marks;
    }
}
