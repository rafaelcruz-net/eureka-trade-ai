package com.memetrade.testsupport;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Rows of the tests of 261201-bot-delete-discovery U5 (unit-test-instructions.md "Dublês e dados de teste"), written
 * straight into the migrated tables: guest accounts with their first login, bots with their selection, creation facts,
 * deletion marks and PAPER orders. Each call creates its own tenant or bot, so no test depends on another; every
 * wallet and mint is synthetic ({@link SyntheticIds}), never a real one nor personal data.
 */
public final class U5AdminRows {

    private final JdbcClient jdbc;

    public U5AdminRows(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** A guest account: its tenant, its BETA_USER created at {@code firstLoginAt} and a synthetic wallet. */
    public record Guest(UUID tenantId, UUID userId, String wallet) {}

    public Guest guest(Instant firstLoginAt) {
        return account("BETA_USER", "ACTIVE", firstLoginAt);
    }

    /** An account with another role or status (an ADMIN or an ANONYMIZED guest). */
    public Guest account(String role, String status, Instant createdAt) {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String wallet = SyntheticIds.mint();
        Timestamp at = Timestamp.from(createdAt);
        jdbc.sql("insert into tenant (tenant_id, name, status, created_at) values (:id, 'U5 admin', 'ACTIVE', :at)")
                .param("id", tenantId)
                .param("at", at)
                .update();
        jdbc.sql("""
                        insert into app_user (user_id, tenant_id, role, status, created_at)
                        values (:id, :tenant, :role, :status, :at)""")
                .param("id", userId)
                .param("tenant", tenantId)
                .param("role", role)
                .param("status", status)
                .param("at", at)
                .update();
        if ("BETA_USER".equals(role) && "ACTIVE".equals(status)) {
            TestRegistrations.insert(jdbc, tenantId, userId);
        }
        if ("ANONYMIZED".equals(status)) {
            jdbc.sql("""
                            insert into wallet (wallet_id, user_id, address, provider, verified_at, anonymized_at)
                            values (:id, :user, null, null, :at, :at)""")
                    .param("id", UUID.randomUUID())
                    .param("user", userId)
                    .param("at", at)
                    .update();
            return new Guest(tenantId, userId, null);
        }
        jdbc.sql("""
                        insert into wallet (wallet_id, user_id, address, provider, verified_at)
                        values (:id, :user, :address, 'PHANTOM', :at)""")
                .param("id", UUID.randomUUID())
                .param("user", userId)
                .param("address", wallet)
                .param("at", at)
                .update();
        return new Guest(tenantId, userId, wallet);
    }

    /**
     * A bot of {@code guest} in {@code market} ({@code PAPER} or {@code REAL}) and {@code state}, whose selection is
     * {@code kind} ({@code DISCOVERY}, {@code CUSTOM_RULES} or {@code TOKENS}).
     */
    public UUID bot(Guest guest, String market, String kind, String state, Instant createdAt) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("insert into bot_owner (tenant_id, owner_user_id, created_at) values (:t, :u, :at)"
                        + " on conflict do nothing")
                .param("t", guest.tenantId())
                .param("u", guest.userId())
                .param("at", Timestamp.from(createdAt))
                .update();
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, name, template_id, template_version, state,
                          created_at, updated_at, market, token_selection, pause_reasons)
                        values (:b, :t, :u, 'Robo U5', 'MOMENTUM_VOLUME', 'v1', :state, :at, :at, :market,
                          cast(:selection as jsonb), :reasons)""")
                .param("b", botId)
                .param("t", guest.tenantId())
                .param("u", guest.userId())
                .param("state", state)
                .param("reasons", "PAUSED".equals(state) ? "PERSON" : "")
                .param("at", Timestamp.from(createdAt))
                .param("market", market)
                .param("selection", selection(kind))
                .update();
        return botId;
    }

    private static String selection(String kind) {
        return switch (kind) {
            case "DISCOVERY" -> "{\"kind\": \"DISCOVERY\", \"tokens\": [], \"rules\": []}";
            case "CUSTOM_RULES" ->
                "{\"kind\": \"CUSTOM_RULES\", \"tokens\": [], \"rules\": [{\"field\": \"LIQUIDITY\","
                        + " \"operator\": \"GTE\", \"value\": \"50000\"}]}";
            case "TOKENS" ->
                "{\"kind\": \"TOKENS\", \"tokens\": [{\"chain\": \"solana\", \"mint\": \"" + SyntheticIds.mint()
                        + "\"}], \"rules\": []}";
            default -> throw new IllegalArgumentException("Unknown selection kind " + kind);
        };
    }

    /** The creation fact of a bot, as the bot module writes it when the bot leaves the draft. */
    public void creationFact(Guest guest, UUID botId, String kind, Instant createdAt) {
        jdbc.sql("""
                        insert into bot_creation_fact (bot_id, tenant_id, selection_kind_at_creation, created_at)
                        values (:b, :t, :k, :at)""")
                .param("b", botId)
                .param("t", guest.tenantId())
                .param("k", kind)
                .param("at", Timestamp.from(createdAt))
                .update();
    }

    /** A bot with its creation fact, both at {@code createdAt}. */
    public UUID createdBot(Guest guest, String market, String kind, Instant createdAt) {
        UUID botId = bot(guest, market, kind, "STOPPED", createdAt);
        creationFact(guest, botId, kind, createdAt);
        return botId;
    }

    /** The deletion mark of a bot (the bot stays; ADR-002 of the U2). */
    public void markDeleted(Guest guest, UUID botId, String market, Instant at) {
        jdbc.sql("""
                        insert into bot_deletion (bot_id, tenant_id, deleted_at, undo_deadline, state_before_deletion,
                          market, actor_user_id)
                        values (:b, :t, :at, :deadline, 'STOPPED', :market, :u)""")
                .param("b", botId)
                .param("t", guest.tenantId())
                .param("at", Timestamp.from(at))
                .param("deadline", Timestamp.from(at.plusSeconds(600)))
                .param("market", market)
                .param("u", guest.userId())
                .update();
    }

    /** One PAPER order of a PAPER bot with {@code status}; the PAPER account is opened on the first order. */
    public UUID paperOrder(Guest guest, UUID botId, String status, Instant createdAt) {
        jdbc.sql("""
                        insert into paper_account (bot_id, tenant_id, owner_user_id, status, created_at)
                        values (:b, :t, :u, 'OPEN', :at) on conflict (bot_id) do nothing""")
                .param("b", botId)
                .param("t", guest.tenantId())
                .param("u", guest.userId())
                .param("at", Timestamp.from(createdAt))
                .update();
        UUID orderId = UUID.randomUUID();
        boolean notFilled = "NOT_FILLED".equals(status);
        boolean close = "CLOSE_PENDING".equals(status);
        jdbc.sql("""
                        insert into paper_order (order_id, tenant_id, owner_user_id, bot_id, decision_id, idempotency_key,
                          content_digest, kind, side, chain, token_mint, requested_quantity, limits_version, status,
                          not_filled_reason, created_at)
                        values (:o, :t, :u, :b, :decision, :key, :digest, :kind, :side, 'solana', :mint, 10, 1, :status,
                          :reason, :at)""")
                .param("o", orderId)
                .param("t", guest.tenantId())
                .param("u", guest.userId())
                .param("b", botId)
                .param("decision", close ? null : UUID.randomUUID())
                .param("key", "u5-" + orderId)
                .param("digest", "0".repeat(64))
                .param("kind", close ? "CLOSE" : "TRADE")
                .param("side", close ? "SELL" : "BUY")
                .param("mint", SyntheticIds.mint())
                .param("status", status)
                .param("reason", notFilled ? "NO_LIQUIDITY" : null)
                .param("at", Timestamp.from(createdAt))
                .update();
        return orderId;
    }
}
