package com.memetrade.bots.domain;

import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.marketdata.api.TokenId;
import java.util.List;
import java.util.Objects;

/**
 * The token selection embedded in a bot (entities.md, Q10; 261201-bot-delete-discovery U1 BotSelection): its
 * {@link SelectionKind}, an explicit list of up to 10 tokens and up to 5 scanner filters.
 *
 * <ul>
 *   <li>{@code DISCOVERY}: the default filter in force, no tokens nor rules (BR1.2);
 *   <li>{@code CUSTOM_RULES}: the bot's own rules, no tokens (BR4.1);
 *   <li>{@code TOKENS}: at least one mint, with rules as the complement of before the U1 (BR4.4).
 * </ul>
 *
 * A selection read without a kind (bots of before the U1) has it derived by {@link #derive}: mints give TOKENS, only
 * rules CUSTOM_RULES, nothing DISCOVERY; no rule is dropped, even a repeated field (BR4.4).
 */
public record TokenSelection(SelectionKind kind, List<TokenId> tokens, List<SelectionRule> rules) {

    public static final int MAX_TOKENS = 10;
    public static final int MAX_RULES = 5;

    public TokenSelection {
        tokens = tokens == null ? List.of() : List.copyOf(tokens);
        rules = rules == null ? List.of() : List.copyOf(rules);
        kind = kind == null ? derive(tokens, rules) : kind;
        Objects.requireNonNull(kind, "kind");
    }

    /** A selection without a stated kind: the kind is derived (BR4.4). */
    public TokenSelection(List<TokenId> tokens, List<SelectionRule> rules) {
        this(null, tokens, rules);
    }

    /** A new bot starts in discovery (BR1.1). */
    public static TokenSelection empty() {
        return new TokenSelection(SelectionKind.DISCOVERY, List.of(), List.of());
    }

    public static SelectionKind derive(List<TokenId> tokens, List<SelectionRule> rules) {
        if (tokens != null && !tokens.isEmpty()) {
            return SelectionKind.TOKENS;
        }
        if (rules != null && !rules.isEmpty()) {
            return SelectionKind.CUSTOM_RULES;
        }
        return SelectionKind.DISCOVERY;
    }

    public boolean isEmpty() {
        return tokens.isEmpty() && rules.isEmpty();
    }

    public boolean isDiscovery() {
        return kind == SelectionKind.DISCOVERY;
    }
}
