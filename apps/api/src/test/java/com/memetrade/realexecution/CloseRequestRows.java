package com.memetrade.realexecution;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261201-bot-delete-discovery U4 (test support): REAL orders written straight into {@code real_order} in a chosen state,
 * so the paths that cancel or read them are tested without the job. Synthetic mints only.
 */
public final class CloseRequestRows {

    private CloseRequestRows() {}

    /**
     * A sale of 1,000 base units of {@code origin} (CLOSE_REQUEST with {@code closeRequestId}, or BOT) of the bot of the
     * person of {@code setup}, in {@code state}.
     */
    public static UUID order(
            JdbcClient jdbc,
            AbstractRealExecutionIT.Setup setup,
            UUID botId,
            String origin,
            UUID closeRequestId,
            String mint,
            String state) {
        UUID orderId = UUID.randomUUID();
        // A SELL for every origin: an unsent sale has no reservation to release when it is cancelled.
        boolean buy = false;
        String key = "CLOSE_REQUEST".equals(origin)
                ? closeRequestId + ":" + mint
                : UUID.randomUUID().toString();
        jdbc.sql("""
                        insert into real_order (real_order_id, tenant_id, user_id, bot_id, close_request_id, origin,
                          idempotency_key, side, mint, input_lamports, input_base_units, operation_mode, signing_mode,
                          max_slippage_bps, reason, state, created_at, updated_at, bot_wallet_id)
                        values (:id, :tenant, :user, :bot, :close, :origin, :key, :side, :mint, :lamports, :units,
                          'AUTO_FULL', 'AUTO_FULL', 100, 'teste', :state, now(), now(), :wallet)""")
                .param("id", orderId)
                .param("tenant", setup.tenantId())
                .param("user", setup.userId())
                .param("bot", botId)
                .param("close", closeRequestId, java.sql.Types.OTHER)
                .param("origin", origin)
                .param("key", key)
                .param("side", buy ? "BUY" : "SELL")
                .param("mint", mint)
                .param("lamports", buy ? 10_000_000L : null, java.sql.Types.BIGINT)
                .param("units", buy ? null : 1_000L, java.sql.Types.BIGINT)
                .param("state", state)
                .param("wallet", setup.botWalletId())
                .update();
        return orderId;
    }
}
