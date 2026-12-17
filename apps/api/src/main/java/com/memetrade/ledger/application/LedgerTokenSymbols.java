package com.memetrade.ledger.application;

import com.memetrade.ledger.api.LedgerReadModel.EntryToken;
import com.memetrade.ledger.api.LedgerReadModel.EntryView;
import com.memetrade.marketdata.api.MarketDataQuery;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.shared.jdbc.GuardedRead;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 261216-web-canvas-fidelity U3 (F4; BR3.8; NFR8.20, NFR8.25, NFR8.26; performance-design.md "Símbolo no ledger"): the
 * symbols of the tokens of one page of the ledger, read ONCE for the whole page through the public interface of the
 * market data ({@link MarketDataQuery#symbolsOfOrFail}), never one read per entry. The read runs under a statement
 * timeout of 300 ms in a savepoint of the caller's transaction; a failure or the timeout is the empty answer (every
 * symbol of the page unknown), logged at WARN with the correlationId of the MDC and counted in
 * {@code ledger_token_symbol_unknown{reason}}. A token without a known symbol is not a failure and is not counted.
 */
@Component
public class LedgerTokenSymbols {

    private static final Logger log = LoggerFactory.getLogger(LedgerTokenSymbols.class);

    /** The counter of the reads of symbols that failed, by reason ({@code TIMEOUT} or {@code READ_FAILED}). */
    public static final String UNKNOWN_COUNTER = "ledger_token_symbol_unknown";

    /** The statement timeout of the read (performance-design.md). */
    static final long TIMEOUT_MILLIS = 300;

    private final MarketDataQuery market;
    private final GuardedRead guarded;
    private final MeterRegistry meters;

    public LedgerTokenSymbols(
            MarketDataQuery market, JdbcClient jdbc, PlatformTransactionManager transactions, MeterRegistry meters) {
        this.market = market;
        this.guarded = new GuardedRead(jdbc, transactions, TIMEOUT_MILLIS);
        this.meters = meters;
    }

    /**
     * The symbol of each token of the entries; empty when the read failed (then every symbol is unknown). A page without
     * any entry of a token reads nothing.
     */
    public Optional<Map<TokenId, String>> of(List<EntryView> entries) {
        Set<TokenId> tokens = new LinkedHashSet<>();
        for (EntryView entry : entries) {
            entry.token().map(LedgerTokenSymbols::id).ifPresent(tokens::add);
        }
        if (tokens.isEmpty()) {
            return Optional.of(Map.of());
        }
        try {
            return Optional.of(guarded.run(() -> market.symbolsOfOrFail(tokens)));
        } catch (GuardedRead.Failed failure) {
            String reason = GuardedRead.TIMEOUT.equals(failure.code()) ? GuardedRead.TIMEOUT : "READ_FAILED";
            log.warn("event=ledger_token_symbol_read_failed code={}", failure.code());
            meters.counter(UNKNOWN_COUNTER, "reason", reason).increment();
            return Optional.empty();
        }
    }

    public static TokenId id(EntryToken token) {
        return new TokenId(token.chain(), token.mint());
    }
}
