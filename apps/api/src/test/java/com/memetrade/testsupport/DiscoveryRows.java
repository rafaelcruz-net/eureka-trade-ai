package com.memetrade.testsupport;

import com.memetrade.marketdata.api.TokenId;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Writes the market rows of the discovery tests (261201-bot-delete-discovery U1) directly: sources, tokens,
 * observations, the resolved model and the stored assessment. Every mint is synthetic ({@link SyntheticIds}); no real
 * mint, wallet nor personal data.
 */
public final class DiscoveryRows {

    private final JdbcClient jdbc;

    public DiscoveryRows(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** A new enabled source in {@code status} (OK, DEGRADED or FAILED). */
    public String source(String status) {
        String id = "disc-" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.sql("""
                        insert into data_source (source_id, name, simulated, status, enabled, last_updated_at)
                        values (:id, :name, true, :status, true, now())""")
                .param("id", id)
                .param("name", "Discovery " + id)
                .param("status", status)
                .update();
        return id;
    }

    public void sourceStatus(String sourceId, String status) {
        jdbc.sql("update data_source set status = :status where source_id = :id")
                .param("status", status)
                .param("id", sourceId)
                .update();
    }

    /** A new synthetic token first seen at {@code at}. */
    public TokenId token(Instant at) {
        TokenId token = new TokenId("solana", SyntheticIds.mint());
        jdbc.sql("""
                        insert into token (chain, mint, symbol, name, decimals, first_seen_at)
                        values (:chain, :mint, 'DSC', 'Discovery', 6, :at)""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("at", Timestamp.from(at))
                .update();
        return token;
    }

    /** One current KNOWN observation of {@code field} by {@code sourceId}. */
    public void observation(TokenId token, String sourceId, String field, String value, Instant observedAt) {
        jdbc.sql("""
                        insert into market_observation (observation_id, chain, mint, source_id, field, status, value,
                            observed_at, recorded_at)
                        values (:id, :chain, :mint, :source, :field, 'KNOWN', :value, :at, clock_timestamp())
                        on conflict (chain, mint, source_id, field) do update set value = excluded.value,
                            observed_at = excluded.observed_at, status = 'KNOWN', unknown_reason = null,
                            recorded_at = clock_timestamp()""")
                .param("id", UUID.randomUUID())
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("source", sourceId)
                .param("field", field)
                .param("value", new BigDecimal(value))
                .param("at", Timestamp.from(observedAt))
                .update();
    }

    /** The five fields of a token that passes the default filter v1, observed at {@code at}. */
    public void passingObservations(TokenId token, String sourceId, String liquidity, Instant at) {
        observation(token, sourceId, "LIQUIDITY", liquidity, at);
        observation(token, sourceId, "VOLUME_24H", "900000", at);
        observation(token, sourceId, "HOLDERS", "900", at);
        observation(
                token,
                sourceId,
                "CREATED_AT",
                String.valueOf(at.minusSeconds(86_400).getEpochSecond()),
                at);
        observation(token, sourceId, "PRICE", "0.01", at);
    }

    /** A row of the resolved model; a {@code null} value leaves the field (and its time) NULL. */
    public void resolved(
            TokenId token, String liquidity, String volume, String holders, Instant createdAt, Instant observedAt) {
        Timestamp at = Timestamp.from(observedAt);
        jdbc.sql("""
                        insert into market_token_resolved (chain, mint, liquidity, liquidity_at, volume_24h,
                            volume_24h_at, holders, holders_at, token_created_at, token_created_at_at, resolved_at)
                        values (:chain, :mint, :liq, :liqAt, :vol, :volAt, :hold, :holdAt, :created, :createdAt, :at)
                        on conflict (chain, mint) do update set liquidity = excluded.liquidity,
                            liquidity_at = excluded.liquidity_at, volume_24h = excluded.volume_24h,
                            volume_24h_at = excluded.volume_24h_at, holders = excluded.holders,
                            holders_at = excluded.holders_at, token_created_at = excluded.token_created_at,
                            token_created_at_at = excluded.token_created_at_at, resolved_at = excluded.resolved_at""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("liq", decimal(liquidity))
                .param("liqAt", liquidity == null ? null : at)
                .param("vol", decimal(volume))
                .param("volAt", volume == null ? null : at)
                .param("hold", decimal(holders))
                .param("holdAt", holders == null ? null : at)
                .param("created", createdAt == null ? null : Timestamp.from(createdAt))
                .param("createdAt", createdAt == null ? null : at)
                .param("at", at)
                .update();
    }

    /** The stored assessment: AVAILABLE with {@code score}, or UNAVAILABLE when {@code score} is null. */
    public void assessment(TokenId token, Integer score, Instant at) {
        boolean available = score != null;
        jdbc.sql("""
                        insert into risk_assessment (chain, mint, assessment_id, weight_set_version, status, score, band,
                            unavailable_reason, coverage, decision_hint, factors, inputs_fingerprint, computed_at)
                        values (:chain, :mint, :id, 1, :status, :score, :band, :reason, 100, :hint, '[]', 'test', :at)
                        on conflict (chain, mint) do update set status = excluded.status, score = excluded.score,
                            band = excluded.band, unavailable_reason = excluded.unavailable_reason,
                            decision_hint = excluded.decision_hint""")
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("id", UUID.randomUUID())
                .param("status", available ? "AVAILABLE" : "UNAVAILABLE")
                .param("score", score)
                .param("band", available ? (score <= 39 ? "LOW" : score <= 69 ? "MEDIUM" : "HIGH") : null)
                .param("reason", available ? null : "INSUFFICIENT_COVERAGE")
                .param("hint", available ? "ELIGIBLE" : "NO_TRADE")
                .param("at", Timestamp.from(at))
                .update();
    }

    /** Leaves the resolved model and its state empty, so a test starts from a known point. */
    public void clearResolved() {
        jdbc.sql("delete from market_resolved_refresh_state").update();
        jdbc.sql("delete from market_token_resolved").update();
    }

    public Object resolvedLiquidity(TokenId token) {
        return jdbc.sql("select liquidity from market_token_resolved where chain = :c and mint = :m")
                .param("c", token.chain())
                .param("m", token.mint())
                .query((rs, n) -> java.util.Optional.ofNullable(rs.getBigDecimal(1)))
                .optional()
                .flatMap(value -> value)
                .orElse(null);
    }

    private static BigDecimal decimal(String value) {
        return value == null ? null : new BigDecimal(value);
    }
}
