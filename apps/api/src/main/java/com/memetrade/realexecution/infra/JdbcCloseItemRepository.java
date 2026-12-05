package com.memetrade.realexecution.infra;

import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.PositionClose;
import com.memetrade.realexecution.api.RealOrderState;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 261201-bot-delete-discovery U4 (entities.md PositionCloseItem; reliability-design.md RD-1 to RD-3; security-design.md
 * SD-1, NFR3.3): the items of the close requests and the receipts of their end, tables of the REAL execution only. Every
 * public method but the scan of the job takes the tenant, and every statement but that scan filters by it; the scan
 * reads no tenant input and hands the job the tenant, the person and the bot recorded in each item (SD-1). The sale of
 * an item is found by its key ({@code requestId:mint}, the unique index of {@code real_order}); the bots module never
 * reads these tables (ArchUnit).
 */
@Repository
public class JdbcCloseItemRepository {

    /** The facts of the items of a request with the state and the code of the sale of each one. */
    static final String ITEMS_SQL = """
            select i.mint, i.planned_base_units, i.wait_started_at, i.last_wait_reason, i.ended_at, i.end_reason,
                   o.state as order_state, o.failure_code as order_failure_code
              from real_close_item i
              left join real_order o
                on o.idempotency_key = i.request_id::text || ':' || i.mint and o.tenant_id = i.tenant_id
             where i.tenant_id = :tenant and i.request_id = :request""";

    private final JdbcClient jdbc;

    public JdbcCloseItemRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** A request the job still has to handle, with what its items recorded (never an input of the job). */
    public record OpenRequest(UUID requestId, UUID tenantId, UUID userId, UUID botId) {}

    /** One item with the state of its sale, if it has one. */
    public record ItemRow(
            String mint,
            long plannedBaseUnits,
            Optional<Instant> waitStartedAt,
            Optional<String> lastWaitReason,
            Optional<Instant> endedAt,
            Optional<String> endReason,
            Optional<RealOrderState> orderState,
            Optional<String> orderFailureCode) {

        CloseRequestStatus.ItemFacts facts() {
            return new CloseRequestStatus.ItemFacts(
                    mint, endReason, lastWaitReason, orderState, orderFailureCode, plannedBaseUnits);
        }

        boolean ended() {
            return endedAt.isPresent();
        }

        boolean hasOrder() {
            return orderState.isPresent();
        }

        boolean orderInProgress() {
            return orderState.filter(state -> !state.isFinal()).isPresent();
        }
    }

    /** BR1.5, BR1.6: the items of a new request, in the transaction of the request. */
    public void insertItems(
            UUID tenantId, UUID userId, UUID botId, UUID requestId, List<PositionClose.Item> items, Instant now) {
        for (PositionClose.Item item : items) {
            jdbc.sql("""
                            insert into real_close_item (request_id, mint, tenant_id, user_id, bot_id,
                              planned_base_units, created_at)
                            values (:request, :mint, :tenant, :user, :bot, :planned, :now)""")
                    .param("request", requestId)
                    .param("mint", item.mint())
                    .param("tenant", tenantId)
                    .param("user", userId)
                    .param("bot", botId)
                    .param("planned", item.plannedBaseUnits())
                    .param("now", Timestamp.from(now))
                    .update();
        }
    }

    /** The items of the request of this tenant, in the order of the mint; empty for anyone else's request. */
    public List<ItemRow> items(UUID tenantId, UUID requestId) {
        return jdbc.sql(ITEMS_SQL + " order by i.mint")
                .param("tenant", tenantId)
                .param("request", requestId)
                .query(JdbcCloseItemRepository::item)
                .list();
    }

    /** NFR3.2: the items of the request of this tenant AND this bot; empty when any of the three does not match. */
    public List<ItemRow> items(UUID tenantId, UUID botId, UUID requestId) {
        return jdbc.sql(ITEMS_SQL + " and i.bot_id = :bot order by i.mint")
                .param("tenant", tenantId)
                .param("request", requestId)
                .param("bot", botId)
                .query(JdbcCloseItemRepository::item)
                .list();
    }

    /**
     * BR1.3, BR4.1, BR4.4: an item of the bot without end whose sale is missing or not final (by the partial index of
     * the open items and the unique index of the key).
     */
    public boolean hasOpen(UUID tenantId, UUID botId) {
        return openRequest(tenantId, botId).isPresent();
    }

    /**
     * Review iteration 1, finding 3: the request of the bot that still has such an item (the newest one; BR1.3 allows
     * one at a time), so the screen follows it after a reload; empty when there is none. Same statement as
     * {@link #hasOpen}, by the partial index of the open items.
     */
    public Optional<UUID> openRequest(UUID tenantId, UUID botId) {
        return jdbc.sql("""
                        select i.request_id from real_close_item i
                          where i.tenant_id = :tenant and i.bot_id = :bot and i.ended_at is null
                            and not exists (select 1 from real_order o
                              where o.idempotency_key = i.request_id::text || ':' || i.mint
                                and o.state in ('CONFIRMED', 'FAILED', 'CANCELLED'))
                          order by i.created_at desc limit 1""")
                .param("tenant", tenantId)
                .param("bot", botId)
                .query(UUID.class)
                .optional();
    }

    /**
     * RD-2: the scan of the job (the only statement without a tenant): the requests without a receipt that still have
     * an item without end, or whose last item ended in the last hour (a pass that stopped before the receipt), the
     * oldest first, at most {@code limit}.
     */
    public List<OpenRequest> openRequests(int limit) {
        return jdbc.sql("""
                        select i.request_id, i.tenant_id, i.user_id, i.bot_id, min(i.created_at) as first_item
                          from real_close_item i
                         where (i.ended_at is null or i.ended_at > now() - interval '1 hour')
                           and not exists (select 1 from real_close_outcome o where o.request_id = i.request_id)
                         group by i.request_id, i.tenant_id, i.user_id, i.bot_id
                         order by first_item
                         limit :limit""")
                .param("limit", limit)
                .query((rs, row) -> new OpenRequest(
                        rs.getObject("request_id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getObject("bot_id", UUID.class)))
                .list();
    }

    /**
     * RD-2 step 1: the lease of 30 s of the item (the clock of the database), when nobody holds it or the lease of
     * another instance expired; false when another live instance holds it or the item ended.
     */
    public boolean claim(UUID tenantId, UUID requestId, String mint, String owner) {
        return jdbc.sql("""
                        update real_close_item set lease_owner = :owner, lease_until = now() + interval '30 seconds'
                         where tenant_id = :tenant and request_id = :request and mint = :mint and ended_at is null
                           and (lease_until is null or lease_until < now() or lease_owner = :owner)""")
                        .param("owner", owner)
                        .param("tenant", tenantId)
                        .param("request", requestId)
                        .param("mint", mint)
                        .update()
                == 1;
    }

    /** RD-2 step 3: the row of the item locked, still without end and still leased by {@code owner}. */
    public boolean lockLeased(UUID tenantId, UUID requestId, String mint, String owner) {
        return jdbc.sql("""
                        select 1 from real_close_item
                         where tenant_id = :tenant and request_id = :request and mint = :mint and ended_at is null
                           and lease_owner = :owner
                           for update""")
                .param("tenant", tenantId)
                .param("request", requestId)
                .param("mint", mint)
                .param("owner", owner)
                .query(Integer.class)
                .optional()
                .isPresent();
    }

    /**
     * BR1.7, RD-1: the item waits with {@code reason}; the first wait records its instant. When {@code now} is
     * {@code limit} or more after the first wait, the item ends with that reason. The lease is cleared.
     *
     * @return true when the wait ended the item
     */
    public boolean waitOrEnd(UUID tenantId, UUID requestId, String mint, String reason, Instant now, Instant deadline) {
        return Boolean.TRUE.equals(jdbc.sql("""
                        update real_close_item set
                               wait_started_at = coalesce(wait_started_at, cast(:now as timestamptz)),
                               last_wait_reason = cast(:reason as varchar),
                               ended_at = case when coalesce(wait_started_at, cast(:now as timestamptz))
                                 <= cast(:deadline as timestamptz) then cast(:now as timestamptz) end,
                               end_reason = case when coalesce(wait_started_at, cast(:now as timestamptz))
                                 <= cast(:deadline as timestamptz) then cast(:reason as varchar) end,
                               lease_owner = null, lease_until = null
                         where tenant_id = :tenant and request_id = :request and mint = :mint and ended_at is null
                         returning ended_at is not null""")
                .param("now", Timestamp.from(now))
                .param("deadline", Timestamp.from(deadline))
                .param("reason", reason)
                .param("tenant", tenantId)
                .param("request", requestId)
                .param("mint", mint)
                .query(Boolean.class)
                .optional()
                .orElse(false));
    }

    /** RD-1: the item ends now with {@code reason} (NOTHING_TO_SELL, or the owner check of SD-1); never gets a sale. */
    public boolean end(UUID tenantId, UUID requestId, String mint, String reason, Instant now) {
        return jdbc.sql("""
                        update real_close_item set ended_at = :now, end_reason = :reason, lease_owner = null,
                               lease_until = null
                         where tenant_id = :tenant and request_id = :request and mint = :mint and ended_at is null""")
                        .param("now", Timestamp.from(now))
                        .param("reason", reason)
                        .param("tenant", tenantId)
                        .param("request", requestId)
                        .param("mint", mint)
                        .update()
                == 1;
    }

    /** RD-2: the lease of {@code owner} is cleared after its step. */
    public void release(UUID tenantId, UUID requestId, String mint, String owner) {
        jdbc.sql("""
                        update real_close_item set lease_owner = null, lease_until = null
                         where tenant_id = :tenant and request_id = :request and mint = :mint
                           and lease_owner = :owner""")
                .param("tenant", tenantId)
                .param("request", requestId)
                .param("mint", mint)
                .param("owner", owner)
                .update();
    }

    /**
     * RD-2: the receipt of the end of the request ({@code ON CONFLICT DO NOTHING}); true only for the pass that
     * inserted it, so the event and the metric of the end go out once.
     */
    public boolean finish(UUID tenantId, UUID requestId, CloseRequestStatus.RequestStatus result, Instant now) {
        return jdbc.sql("""
                        insert into real_close_outcome (request_id, tenant_id, result, finished_at)
                        select :request, :tenant, :result, :now
                         where exists (select 1 from real_close_item where tenant_id = :tenant
                           and request_id = :request)
                        on conflict (request_id) do nothing""")
                        .param("request", requestId)
                        .param("tenant", tenantId)
                        .param("result", result.name())
                        .param("now", Timestamp.from(now))
                        .update()
                == 1;
    }

    private static ItemRow item(ResultSet rs, int row) throws SQLException {
        String state = rs.getString("order_state");
        return new ItemRow(
                rs.getString("mint"),
                rs.getLong("planned_base_units"),
                instant(rs, "wait_started_at"),
                Optional.ofNullable(rs.getString("last_wait_reason")),
                instant(rs, "ended_at"),
                Optional.ofNullable(rs.getString("end_reason")),
                Optional.ofNullable(state).map(RealOrderState::valueOf),
                Optional.ofNullable(rs.getString("order_failure_code")));
    }

    private static Optional<Instant> instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? Optional.empty() : Optional.of(value.toInstant());
    }
}
