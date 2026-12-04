package com.memetrade.testsupport;

import com.memetrade.marketdata.api.MarketListingQuery;
import com.memetrade.marketdata.api.SourceStatus;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/** Scanner double of the U5 tests (filters of BR4.9): a scripted listing on command, else the real U4 listing. */
public final class U5Listing implements MarketListingQuery {

    private final MarketListingQuery real;
    private final AtomicReference<List<ListedToken>> scripted = new AtomicReference<>();

    public U5Listing(MarketListingQuery real) {
        this.real = real;
    }

    public void tokens(List<ListedToken> tokens) {
        scripted.set(List.copyOf(tokens));
    }

    public void clear() {
        scripted.set(null);
        selects.set(0);
        beforeSelect.set(null);
    }

    @Override
    public ListingResult list(ListingRequest request) {
        List<ListedToken> tokens = scripted.get();
        if (tokens == null) {
            return real.list(request);
        }
        return new ListingResult(tokens, false, tokens.size(), 0, 0);
    }

    /**
     * 261201-bot-delete-discovery U1: the candidates of the selection; the scripted listing when one is set (filtered by
     * nothing: the decision applies the rules again), else the real resolved model.
     */
    @Override
    public List<ListedToken> select(SelectionRequest request) {
        selects.incrementAndGet();
        Runnable hook = beforeSelect.get();
        if (hook != null) {
            hook.run();
        }
        List<ListedToken> tokens = scripted.get();
        if (tokens == null) {
            return real.select(request);
        }
        return tokens.stream().limit(request.limit()).toList();
    }

    /**
     * 261201-bot-delete-discovery U3 (PD-1): the candidates without the excluded mints and the count of the excluded;
     * the scripted listing filtered here like the database would, else the real resolved model.
     */
    @Override
    public CandidateSelection selectCounted(SelectionRequest request) {
        selects.incrementAndGet();
        Runnable hook = beforeSelect.get();
        if (hook != null) {
            hook.run();
        }
        List<ListedToken> all = scripted.get();
        if (all == null) {
            return real.selectCounted(request);
        }
        List<ListedToken> kept = all.stream()
                .filter(token -> !request.excludedMints().contains(token.token().mint()))
                .limit(request.limit())
                .toList();
        int excluded = (int) all.stream()
                .filter(token -> request.excludedMints().contains(token.token().mint()))
                .count();
        return new CandidateSelection(kept, excluded);
    }

    /** How many times {@link #select} was called since the last {@link #clear}. */
    public int selects() {
        return selects.get();
    }

    private final java.util.concurrent.atomic.AtomicInteger selects = new java.util.concurrent.atomic.AtomicInteger();
    private final AtomicReference<Runnable> beforeSelect = new AtomicReference<>();

    /** Runs {@code hook} inside the read of the selection, before the candidates (a slow query, a concurrent edit). */
    public void beforeSelect(Runnable hook) {
        beforeSelect.set(hook);
    }

    @Override
    public List<SourceStatus> sources() {
        return real.sources();
    }
}
