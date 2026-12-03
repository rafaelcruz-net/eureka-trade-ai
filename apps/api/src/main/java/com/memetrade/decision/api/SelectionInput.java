package com.memetrade.decision.api;

import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.TokenId;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Everything the selection of one cycle needs (261201-bot-delete-discovery U1, reliability-design.md NFR5.6, ADR-005):
 * the cycle reads it in the module that owns each piece and passes it to the decision.
 *
 * @param kind the kind of the selection of the bot
 * @param status whether the read before the cycle succeeded (NFR5.7)
 * @param filterVersion the version of the default filter used, only with {@link SelectionKind#DISCOVERY}
 * @param rules the rules applied: the default filter, the bot's own rules, or the complement of a TOKENS bot
 * @param explicitTokens the mints of a TOKENS bot, in its order
 * @param candidates the scanner tokens the database already filtered (at most 11, BR2.9) or, for TOKENS, the listing
 * @param openPositions the tokens with an open position of the bot
 * @param snapshotAt the instant of the read (injectable clock), the same for every candidate
 */
public record SelectionInput(
        SelectionKind kind,
        SelectionStatus status,
        Optional<Integer> filterVersion,
        List<SelectionRule> rules,
        List<TokenId> explicitTokens,
        List<ListedToken> candidates,
        List<TokenId> openPositions,
        Instant snapshotAt) {

    public SelectionInput {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(filterVersion, "filterVersion");
        Objects.requireNonNull(snapshotAt, "snapshotAt");
        rules = List.copyOf(rules);
        explicitTokens = List.copyOf(explicitTokens);
        candidates = List.copyOf(candidates);
        openPositions = List.copyOf(openPositions);
    }
}
