package com.memetrade.bots.worker;

import com.memetrade.bots.domain.TokenSelection;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.decision.domain.SelectionRule;
import com.memetrade.marketdata.api.MarketListingQuery.ListedToken;
import com.memetrade.marketdata.api.TokenId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * What the read before the cycle transaction found about the selection of a bot (261201-bot-delete-discovery U1;
 * performance-design.md PD-2, reliability-design.md RD-1, NFR5.7), passed to the transaction like the
 * {@link HoldingsSnapshot}: the candidates, or the reason they could not be read. Never cached between cycles.
 */
public sealed interface SelectionSnapshot permits SelectionSnapshot.Read, SelectionSnapshot.Unavailable {

    /**
     * The print of a selection (Q2): its kind, rules and mints. The cycle computes it again from the bot locked in its
     * transaction; a different print means the selection changed between the read and the lock.
     */
    record Fingerprint(SelectionKind kind, List<SelectionRule> rules, List<TokenId> mints) {
        public static Fingerprint of(TokenSelection selection) {
            return new Fingerprint(selection.kind(), selection.rules(), selection.tokens());
        }
    }

    Fingerprint fingerprint();

    /**
     * @param filterVersion the version of the default filter used, only for DISCOVERY
     * @param riskScoreMax the risk bound of that version
     * @param rules the rules applied (the default filter, the bot's own, or the complement of a TOKENS bot)
     */
    record Read(
            Fingerprint fingerprint,
            Optional<Integer> filterVersion,
            Optional<Integer> riskScoreMax,
            List<SelectionRule> rules,
            List<ListedToken> candidates,
            Instant snapshotAt)
            implements SelectionSnapshot {
        public Read {
            rules = List.copyOf(rules);
            candidates = List.copyOf(candidates);
        }
    }

    /** The read failed or passed its deadline: {@code FILTER_UNAVAILABLE} or {@code LISTING_UNAVAILABLE}. */
    record Unavailable(Fingerprint fingerprint, SelectionStatus reason) implements SelectionSnapshot {}
}
