package com.memetrade.marketdata.infra;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.TokenId;
import com.memetrade.marketdata.domain.FieldResolver;
import com.memetrade.marketdata.domain.FieldResolver.SourcedObservation;
import com.memetrade.marketdata.domain.Freshness;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockingTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The single writer of the read model {@code market_token_resolved} (261201-bot-delete-discovery U1, performance-design
 * PD-1, NFR4.3, NFR4.7): every 60 s in the worker, under the ShedLock lock {@value #LOCK}, it resolves again with the
 * {@link FieldResolver} (the same rule as the screen and the decision, injectable clock) the tokens that may have
 * changed, in batches of {@value #BATCH} by {@code (chain, mint)}:
 *
 * <ol>
 *   <li>without a state row: every token observed in the last 24 h (the first fill);
 *   <li>the tokens with an observation recorded after the watermark minus {@link #LATE_COMMIT_MARGIN} (the database
 *       clock {@code recorded_at}, never the {@code observed_at} of the source);
 *   <li>the tokens of every source that entered or left the active set (enabled and not FAILED);
 *   <li>the rows whose resolved value is stale now (they go to NULL);
 *   <li>every {@code sweep-interval} (15 min), every token observed in the last 24 h (the safety sweep).
 * </ol>
 *
 * The state ({@code market_resolved_refresh_state}, one row) is written in the transaction of the last batch, so a
 * restart continues from it. A value UNKNOWN or divergent is stored NULL; resolving a token again only rewrites it.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class MarketTokenResolvedRefresher {

    private static final Logger log = LoggerFactory.getLogger(MarketTokenResolvedRefresher.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    static final String LOCK = "market-token-resolved-refresh";
    static final int BATCH = 500;
    static final Duration LATE_COMMIT_MARGIN = Duration.ofMinutes(5);
    static final Duration OBSERVED_WINDOW = Duration.ofHours(24);
    private static final Duration LOCK_AT_MOST_FOR = Duration.ofMinutes(5);
    private static final List<MarketField> FIELDS =
            List.of(MarketField.LIQUIDITY, MarketField.VOLUME_24H, MarketField.HOLDERS, MarketField.CREATED_AT);

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final LockingTaskExecutor locks;
    private final FieldResolver resolver;
    private final Clock clock;
    private final Duration sweepInterval;

    public MarketTokenResolvedRefresher(
            JdbcClient jdbc,
            TransactionTemplate transactions,
            LockingTaskExecutor locks,
            FieldResolver resolver,
            Clock clock,
            @org.springframework.beans.factory.annotation.Value("${memetrade.discovery.sweep-interval:15m}")
                    Duration sweepInterval) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.locks = locks;
        this.resolver = resolver;
        this.clock = clock;
        this.sweepInterval = sweepInterval;
    }

    /** The outcome of one run, for the tests and the log line. */
    public record Outcome(int resolved, boolean fullFill, boolean sweep) {}

    @Scheduled(fixedDelayString = "${memetrade.discovery.refresh-interval:60s}", initialDelayString = "PT15S")
    public void scheduled() {
        try {
            runLocked();
        } catch (DataAccessException unavailable) {
            log.error(
                    "Market resolved refresh failed: exceptionClass={}",
                    unavailable.getClass().getSimpleName());
        }
    }

    /** @return the outcome, or empty when another instance holds the lock */
    public Optional<Outcome> runLocked() {
        LockConfiguration lock = new LockConfiguration(clock.instant(), LOCK, LOCK_AT_MOST_FOR, Duration.ZERO);
        try {
            LockingTaskExecutor.TaskResult<Outcome> result =
                    locks.executeWithLock(() -> CorrelationId.withNew(this::run), lock);
            return result.wasExecuted() ? Optional.of(result.getResult()) : Optional.empty();
        } catch (RuntimeException | Error unexpected) {
            throw unexpected;
        } catch (Throwable checked) {
            throw new IllegalStateException("Market resolved refresh failed with a checked exception", checked);
        }
    }

    public Outcome run() {
        Instant now = clock.instant();
        Optional<State> state = state();
        Instant watermark = jdbc.sql("select max(recorded_at) from market_observation")
                .query((rs, n) -> Optional.ofNullable(rs.getTimestamp(1)).map(Timestamp::toInstant))
                .single()
                .orElse(state.map(State::watermark).orElse(Instant.EPOCH));
        List<String> live = jdbc.sql(
                        "select source_id from data_source where enabled and status <> 'FAILED' order by source_id")
                .query(String.class)
                .list();
        boolean fullFill = state.isEmpty();
        boolean sweep = fullFill || !now.isBefore(state.get().lastSweepAt().plus(sweepInterval));
        Set<TokenId> tokens =
                new TreeSet<>(java.util.Comparator.comparing(TokenId::chain).thenComparing(TokenId::mint));
        if (sweep) {
            tokens.addAll(observedSince(now.minus(OBSERVED_WINDOW), Optional.empty()));
        } else {
            tokens.addAll(recordedAfter(state.get().watermark().minus(LATE_COMMIT_MARGIN)));
            Set<String> changed = new HashSet<>(live);
            changed.addAll(state.get().liveSources());
            Set<String> both = new HashSet<>(live);
            both.retainAll(state.get().liveSources());
            changed.removeAll(both);
            for (String source : changed) {
                tokens.addAll(observedSince(now.minus(OBSERVED_WINDOW), Optional.of(source)));
            }
            tokens.addAll(staleNow(now));
        }
        List<TokenId> ordered = new ArrayList<>(tokens);
        Instant sweepAt = sweep ? now : state.get().lastSweepAt();
        if (ordered.isEmpty()) {
            transactions.executeWithoutResult(status -> saveState(watermark, live, sweepAt));
        }
        for (int from = 0; from < ordered.size(); from += BATCH) {
            List<TokenId> batch = ordered.subList(from, Math.min(from + BATCH, ordered.size()));
            boolean last = from + BATCH >= ordered.size();
            transactions.executeWithoutResult(status -> {
                resolve(batch, now);
                if (last) {
                    saveState(watermark, live, sweepAt);
                }
            });
        }
        log.info("Market resolved refresh finished: tokens={}, fullFill={}, sweep={}", ordered.size(), fullFill, sweep);
        return new Outcome(ordered.size(), fullFill, sweep);
    }

    private void resolve(List<TokenId> batch, Instant now) {
        List<String> chains = batch.stream().map(TokenId::chain).distinct().toList();
        List<String> mints = batch.stream().map(TokenId::mint).toList();
        Map<TokenId, Map<MarketField, List<SourcedObservation>>> observations = StoredObservations.read(
                jdbc.sql(StoredObservations.COLUMNS + " where o.chain in (:chains) and o.mint in (:mints)")
                        .param("chains", chains)
                        .param("mints", mints));
        for (TokenId token : batch) {
            Map<MarketField, List<SourcedObservation>> fields = observations.getOrDefault(token, Map.of());
            Value liquidity = value(MarketField.LIQUIDITY, fields, now);
            Value volume = value(MarketField.VOLUME_24H, fields, now);
            Value holders = value(MarketField.HOLDERS, fields, now);
            Value created = value(MarketField.CREATED_AT, fields, now);
            jdbc.sql("""
                            insert into market_token_resolved (chain, mint, liquidity, liquidity_at, volume_24h,
                                volume_24h_at, holders, holders_at, token_created_at, token_created_at_at, resolved_at)
                            select :chain, :mint, :liq, :liqAt, :vol, :volAt, :hold, :holdAt,
                                   case when cast(:created as numeric) is null then null
                                        else to_timestamp(cast(:created as numeric)) end, :createdAt, :now
                            where exists (select 1 from token where chain = :chain and mint = :mint)
                            on conflict (chain, mint) do update set
                                liquidity = excluded.liquidity, liquidity_at = excluded.liquidity_at,
                                volume_24h = excluded.volume_24h, volume_24h_at = excluded.volume_24h_at,
                                holders = excluded.holders, holders_at = excluded.holders_at,
                                token_created_at = excluded.token_created_at,
                                token_created_at_at = excluded.token_created_at_at,
                                resolved_at = excluded.resolved_at""")
                    .param("chain", token.chain())
                    .param("mint", token.mint())
                    .param("liq", liquidity.value())
                    .param("liqAt", liquidity.at())
                    .param("vol", volume.value())
                    .param("volAt", volume.at())
                    .param("hold", holders.value())
                    .param("holdAt", holders.at())
                    .param("created", created.value())
                    .param("createdAt", created.at())
                    .param("now", Timestamp.from(now))
                    .update();
        }
    }

    /** A KNOWN value without divergence and its observation time; NULL for UNKNOWN or divergent (BR2.3). */
    private Value value(MarketField field, Map<MarketField, List<SourcedObservation>> fields, Instant now) {
        ResolvedField resolved = resolver.resolve(field, fields.getOrDefault(field, List.of()), now);
        if (!resolved.divergent() && resolved.value() instanceof MarketValue.Known known) {
            return new Value(known.value(), Timestamp.from(known.observedAt()));
        }
        return new Value(null, null);
    }

    private record Value(java.math.BigDecimal value, Timestamp at) {}

    private List<TokenId> observedSince(Instant since, Optional<String> source) {
        String sql = "select distinct chain, mint from market_observation where observed_at >= :since"
                + (source.isPresent() ? " and source_id = :source" : "");
        JdbcClient.StatementSpec statement = jdbc.sql(sql).param("since", Timestamp.from(since));
        if (source.isPresent()) {
            statement = statement.param("source", source.get());
        }
        return statement
                .query((rs, n) -> new TokenId(rs.getString(1), rs.getString(2)))
                .list();
    }

    private List<TokenId> recordedAfter(Instant after) {
        return jdbc.sql("select distinct chain, mint from market_observation where recorded_at > :after")
                .param("after", Timestamp.from(after))
                .query((rs, n) -> new TokenId(rs.getString(1), rs.getString(2)))
                .list();
    }

    /** The rows with a value that is stale at {@code now}: resolving them again takes them to NULL (BR2.3). */
    private List<TokenId> staleNow(Instant now) {
        return jdbc.sql("""
                        select chain, mint from market_token_resolved
                        where liquidity_at < :market or volume_24h_at < :market
                           or holders_at < :detail or token_created_at_at < :detail""")
                .param("market", Timestamp.from(now.minus(Freshness.staleAfter(MarketField.LIQUIDITY))))
                .param("detail", Timestamp.from(now.minus(Freshness.staleAfter(MarketField.HOLDERS))))
                .query((rs, n) -> new TokenId(rs.getString(1), rs.getString(2)))
                .list();
    }

    private record State(Instant watermark, List<String> liveSources, Instant lastSweepAt) {}

    private Optional<State> state() {
        return jdbc.sql(
                        "select watermark, live_sources::text, last_sweep_at from market_resolved_refresh_state where id = 1")
                .query((rs, n) -> new State(
                        rs.getTimestamp(1).toInstant(),
                        sources(rs.getString(2)),
                        rs.getTimestamp(3).toInstant()))
                .optional();
    }

    private void saveState(Instant watermark, List<String> live, Instant sweepAt) {
        jdbc.sql("""
                        insert into market_resolved_refresh_state (id, watermark, live_sources, last_sweep_at)
                        values (1, :watermark, cast(:live as jsonb), :sweep)
                        on conflict (id) do update set watermark = excluded.watermark,
                            live_sources = excluded.live_sources, last_sweep_at = excluded.last_sweep_at""")
                .param("watermark", Timestamp.from(watermark))
                .param("live", write(live))
                .param("sweep", Timestamp.from(sweepAt))
                .update();
    }

    private static List<String> sources(String json) {
        try {
            return List.of(JSON.readValue(json, String[].class));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("The refresh state could not be read", failure);
        }
    }

    private static String write(List<String> live) {
        try {
            return JSON.writeValueAsString(live);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("The refresh state could not be written", failure);
        }
    }

    /** The fields this model keeps, in the order of the five filter fields without the risk. */
    static List<MarketField> fields() {
        return FIELDS;
    }
}
