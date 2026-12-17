package com.memetrade.pnl.infra;

import com.memetrade.pnl.domain.PaperEquityMarks;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * {@code equity_peak}, owned by the {@code pnl} module (logical-components.md). The peak rises only by a conditional
 * update (BR7.3) and the database refuses a lower one; the row is the LAST lock of BR2.8.
 */
@Repository
public class JdbcEquityPeakStore {

    private final JdbcClient jdbc;

    public JdbcEquityPeakStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Peak(BigDecimal peakEquity, Instant peakAt, Optional<BigDecimal> lastEquity, Instant lastEquityAt) {}

    /** F1: the initial peak equals the FUNDING amount. */
    public void start(UUID tenantId, UUID ownerUserId, UUID botId, BigDecimal amount, Instant at) {
        jdbc.sql("""
                        insert into equity_peak (bot_id, tenant_id, owner_user_id, mode, peak_equity, peak_at,
                          last_equity, last_equity_at)
                        values (:bot, :tenant, :user, 'PAPER', :amount, :at, :amount, :at)
                        """)
                .param("bot", botId)
                .param("tenant", tenantId)
                .param("user", ownerUserId)
                .param("amount", amount)
                .param("at", Timestamp.from(at))
                .update();
    }

    /**
     * Records the equity of the moment: {@code lastEquity} (empty when unknown) and the peak raised only when the new
     * equity is greater than the recorded one, in the same statement.
     */
    public void record(UUID botId, Optional<BigDecimal> equity, Instant at) {
        if (equity.isEmpty()) {
            jdbc.sql("update equity_peak set last_equity = null, last_equity_at = :at where bot_id = :bot")
                    .param("at", Timestamp.from(at))
                    .param("bot", botId)
                    .update();
            return;
        }
        jdbc.sql("""
                        update equity_peak
                        set last_equity = :equity, last_equity_at = :at,
                            peak_at = case when :equity > peak_equity then :at else peak_at end,
                            peak_equity = greatest(peak_equity, :equity)
                        where bot_id = :bot
                        """)
                .param("equity", equity.get())
                .param("at", Timestamp.from(at))
                .param("bot", botId)
                .update();
    }

    /**
     * 261216-web-canvas-fidelity U2 (BR2.5; NFR8.5; performance-design.md "Patrimônio PAPER"): the markings of the
     * accounts {@code botIds} of the person in ONE statement by the primary key, filtered by tenant and person: how many
     * of them are marked, how many with a price, the exact sum of the priced ones and the oldest marking.
     */
    public PaperEquityMarks marks(UUID tenantId, UUID ownerUserId, Set<UUID> botIds) {
        if (botIds.isEmpty()) {
            return new PaperEquityMarks(0, 0, 0, BigDecimal.ZERO, Optional.empty());
        }
        return jdbc.sql("""
                        select count(*) as marked, count(last_equity) as priced,
                          coalesce(sum(last_equity), 0) as total, min(last_equity_at) as oldest
                        from equity_peak
                        where bot_id = any(cast(:ids as uuid[])) and tenant_id = :tenant and owner_user_id = :user
                          and mode = 'PAPER'""")
                .param("ids", botIds.toArray(UUID[]::new))
                .param("tenant", tenantId)
                .param("user", ownerUserId)
                .query((rs, row) -> new PaperEquityMarks(
                        botIds.size(),
                        rs.getInt("marked"),
                        rs.getInt("priced"),
                        rs.getBigDecimal("total"),
                        Optional.ofNullable(rs.getTimestamp("oldest")).map(Timestamp::toInstant)))
                .single();
    }

    public Optional<Peak> find(UUID botId) {
        return jdbc.sql("select peak_equity, peak_at, last_equity, last_equity_at from equity_peak where bot_id = :bot")
                .param("bot", botId)
                .query((rs, row) -> new Peak(
                        rs.getBigDecimal("peak_equity"),
                        rs.getTimestamp("peak_at").toInstant(),
                        Optional.ofNullable(rs.getBigDecimal("last_equity")),
                        rs.getTimestamp("last_equity_at").toInstant()))
                .optional();
    }
}
