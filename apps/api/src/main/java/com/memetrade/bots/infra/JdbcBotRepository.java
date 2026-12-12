package com.memetrade.bots.infra;

import com.memetrade.bots.api.BotState;
import com.memetrade.bots.api.PauseReason;
import com.memetrade.bots.domain.Bot;
import com.memetrade.bots.domain.BotLimits;
import com.memetrade.bots.domain.BotRef;
import com.memetrade.bots.domain.BotStatus;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.decision.domain.StrategyId;
import com.memetrade.marketdata.api.TokenId;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Persistence of the bots module (logical-components.md): {@code bot}, {@code bot_owner}, {@code bot_limits_version},
 * {@code bot_holding} and {@code system_pause_state}. Every read of customer data carries the {@link TenantScope}
 * (NFR5.1); the worker lists read the scope FROM EACH ROW ({@link BotRef}) and the jobs pass it on. The only query
 * without a scope is {@link #marksFor}, the registered exception of the live channel (performance-design.md): it
 * receives the explicit pairs of the open channels and returns only (tenant, person, mark). Row locks live in
 * {@link LockOrder} only.
 */
@Repository
public class JdbcBotRepository {

    static final String SELECT_BOT = """
            select b.bot_id, b.tenant_id, b.owner_user_id, b.name, b.template_id, b.template_version,
                   b.parameters::text as parameters, b.token_selection::text as token_selection, b.virtual_balance,
                   b.state, b.pause_reasons, b.change_seq, b.draft_step, b.current_limits_version,
                   b.draft_limits::text as draft_limits, b.funded_at, b.activated_at, b.paused_at, b.stopped_at,
                   b.created_at, b.updated_at, b.version, b.market
            from bot b""";

    /**
     * 261201-bot-delete-discovery U2 (BR4.1, BR4.4; PD-1, NFR4.5): the anti-join of the product reads with the mark, by
     * the primary key of {@code bot_deletion}. The reads of the privacy flow never use it (BR2.8).
     */
    static final String NOT_DELETED = " and not exists (select 1 from bot_deletion d where d.bot_id = b.bot_id)";

    /** PostgreSQL orders uuid by unsigned bytes: the all-zero id is below every other one (keyset start). */
    private static final UUID LOWEST_ID = new UUID(0L, 0L);

    private final JdbcClient jdbc;

    public JdbcBotRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 261121-paper-real-unico U1 (C8, BR4.1): the bots of one person that are not drafts (never DRAFT nor VALIDATED),
     * in order of creation ({@code created_at}, then {@code bot_id}); optionally of one market or one bot. Filtered by
     * tenant and person (index {@code bot_owner_state_idx}); no lock.
     */
    public List<DirectoryRow> directory(TenantScope scope, Optional<String> market, Optional<UUID> botId) {
        // 261201-bot-delete-discovery U2 (PD-1; BR6.1): the deletion mark by the primary key of bot_deletion.
        return jdbc.sql("""
                        select b.bot_id, b.name, b.market, b.template_id, b.state, b.created_at, d.deleted_at
                        from bot b left join bot_deletion d on d.bot_id = b.bot_id
                        where b.tenant_id = :tenant and b.owner_user_id = :owner
                          and b.state in ('ACTIVE', 'CLOSING_PENDING', 'PAUSED', 'STOPPED')
                          and (cast(:market as varchar) is null or b.market = cast(:market as varchar))
                          and (cast(:bot as uuid) is null or b.bot_id = cast(:bot as uuid))
                        order by b.created_at, b.bot_id""")
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .param("market", market.orElse(null))
                .param("bot", botId.orElse(null))
                .query((rs, row) -> new DirectoryRow(
                        rs.getObject("bot_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("market"),
                        rs.getString("template_id"),
                        BotState.valueOf(rs.getString("state")),
                        rs.getTimestamp("created_at").toInstant(),
                        rs.getTimestamp("deleted_at") == null
                                ? null
                                : rs.getTimestamp("deleted_at").toInstant()))
                .list();
    }

    /**
     * 261121-paper-real-unico U3 (C8, decision F-2 of the NFR Design; NFR3.13, NFR3.17): whether the bot exists in
     * ANOTHER tenant. The only read of the module outside the tenant of the caller: by the primary key, only a boolean,
     * never a field of the bot; only the path of the 404 of the P&L asks it (ArchUnit
     * {@code ONLY_THE_404_PATH_ASKS_OTHER_TENANTS}).
     */
    public boolean ownedByAnotherTenant(UUID tenantId, UUID botId) {
        return Boolean.TRUE.equals(
                jdbc.sql("select exists (select 1 from bot where bot_id = :bot and tenant_id <> :tenant)")
                        .param("bot", botId)
                        .param("tenant", tenantId)
                        .query(Boolean.class)
                        .single());
    }

    /**
     * 261121-paper-real-unico U3 (BR1.3, BR1.5): how many bots of the person pass the filters of the page (state and
     * market); with both empty, every bot of the person. Counts of bots, never of money.
     */
    public long count(TenantScope scope, Optional<BotState> state, Optional<String> market) {
        return jdbc.sql("""
                        select count(*) from bot b
                        where b.tenant_id = :tenant and b.owner_user_id = :owner
                          and (cast(:state as varchar) is null or b.state = cast(:state as varchar))
                          and (cast(:market as varchar) is null or b.market = cast(:market as varchar))
                          and not exists (select 1 from bot_deletion d where d.bot_id = b.bot_id)""")
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .param("state", state.map(BotState::name).orElse(null))
                .param("market", market.orElse(null))
                .query(Long.class)
                .single();
    }

    /**
     * 261211-canvas-charts U1, C8 (BR1.5, BR4.4; NFR4.3, NFR5.4): the second read of the module outside the tenant of
     * a caller, authorized by the founder (2026-12-12), only for the hourly pass of the P&L PAPER history: the distinct
     * accounts with a PAPER bot that entered the P&L (ACTIVE, CLOSING_PENDING, PAUSED or STOPPED, deleted included;
     * drafts never), ordered by tenant and person, the page after {@code after}. Only the two identifiers.
     */
    public List<com.memetrade.pnl.api.AccountRef> accountsWithPaperBots(
            int limit, Optional<com.memetrade.pnl.api.AccountRef> after) {
        return jdbc.sql("""
                        select distinct b.tenant_id, b.owner_user_id from bot b
                        where b.market = 'PAPER'
                          and b.state in ('ACTIVE', 'CLOSING_PENDING', 'PAUSED', 'STOPPED')
                          and (cast(:afterTenant as uuid) is null
                               or (b.tenant_id, b.owner_user_id) > (cast(:afterTenant as uuid), cast(:afterUser as uuid)))
                        order by b.tenant_id, b.owner_user_id
                        limit :limit""")
                .param(
                        "afterTenant",
                        after.map(com.memetrade.pnl.api.AccountRef::tenantId).orElse(null))
                .param(
                        "afterUser",
                        after.map(com.memetrade.pnl.api.AccountRef::userId).orElse(null))
                .param("limit", limit)
                .query((rs, row) -> new com.memetrade.pnl.api.AccountRef(
                        rs.getObject("tenant_id", UUID.class), rs.getObject("owner_user_id", UUID.class)))
                .list();
    }

    /** One row of {@link #directory}: the minimal projection of a bot for the P&L (ADR-007). */
    public record DirectoryRow(
            UUID botId,
            String name,
            String market,
            String templateId,
            BotState state,
            Instant createdAt,
            Instant deletedAt) {}

    /** A page of bots of one person, by last update descending (BR6.1). */
    public record BotPage(List<Bot> items, Optional<String> next) {}

    // ----- bots -----

    /** BR2.11: the control row of the person, created by the first bot (insert that never aborts on conflict). */
    public void ensureOwner(TenantScope scope, Instant now) {
        jdbc.sql("""
                        insert into bot_owner (tenant_id, owner_user_id, created_at) values (:tenant, :owner, :now)
                        on conflict (tenant_id, owner_user_id) do nothing
                        """)
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .param("now", Timestamp.from(now))
                .update();
    }

    public void insert(Bot bot) {
        jdbc.sql("""
                        insert into bot (bot_id, tenant_id, owner_user_id, mode, name, template_id, template_version,
                                         parameters, token_selection, state, pause_reasons, draft_step, created_at,
                                         updated_at, market)
                        values (:bot, :tenant, :owner, 'PAPER', :name, :template, :version,
                                cast(:parameters as jsonb), cast(:selection as jsonb), :state, '', :step, :now, :now,
                                :market)
                        """)
                .param("market", bot.market().name())
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("owner", bot.scope().ownerUserId())
                .param("name", bot.name())
                .param("template", bot.templateId().name())
                .param("version", bot.templateVersion())
                .param("parameters", BotJson.parameters(bot.parameters()))
                .param("selection", BotJson.selection(bot.selection()))
                .param("state", bot.status().state().name())
                .param("step", bot.draftStep())
                .param("now", Timestamp.from(bot.createdAt()))
                .update();
    }

    public Optional<Bot> find(UUID botId, TenantScope scope) {
        return jdbc.sql(SELECT_BOT + " where b.bot_id = :bot and b.tenant_id = :tenant and b.owner_user_id = :owner")
                .param("bot", botId)
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .query(JdbcBotRepository::mapBot)
                .optional();
    }

    /**
     * 261201-bot-delete-discovery U2 (BR4.2, SD-1): the bot of the person by its id, absent when it is marked as
     * deleted; the reads by id of the screens use it, so a deleted bot is the 404 of any unknown bot, without audit.
     */
    public Optional<Bot> findNotDeleted(UUID botId, TenantScope scope) {
        return jdbc.sql(SELECT_BOT + " where b.bot_id = :bot and b.tenant_id = :tenant and b.owner_user_id = :owner"
                        + NOT_DELETED)
                .param("bot", botId)
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .query(JdbcBotRepository::mapBot)
                .optional();
    }

    /**
     * Writes every mutable column of the bot and renews its change mark from the global sequence in the same write
     * (BR8.1), so the mark of the person grows with every change of state, reason, draft or limits.
     */
    public void save(Bot bot) {
        jdbc.sql("""
                        update bot set parameters = cast(:parameters as jsonb),
                                       token_selection = cast(:selection as jsonb),
                                       virtual_balance = :balance, state = :state, pause_reasons = :reasons,
                                       draft_step = :step, current_limits_version = :limits,
                                       draft_limits = cast(:draftLimits as jsonb), funded_at = :funded,
                                       activated_at = :activated, paused_at = :paused, stopped_at = :stopped,
                                       active_since = case when :state = 'ACTIVE' and state <> 'ACTIVE'
                                                           then :updated else active_since end,
                                       updated_at = :updated, change_seq = nextval('bot_change_seq'),
                                       version = version + 1
                        where bot_id = :bot and tenant_id = :tenant and owner_user_id = :owner
                        """)
                .param("parameters", BotJson.parameters(bot.parameters()))
                .param("selection", BotJson.selection(bot.selection()))
                .param("balance", bot.virtualBalance().orElse(null), java.sql.Types.NUMERIC)
                .param("state", bot.status().state().name())
                .param("reasons", reasons(bot.status()))
                .param("step", bot.draftStep())
                .param("limits", bot.currentLimitsVersion().orElse(null), java.sql.Types.INTEGER)
                .param("draftLimits", bot.draftLimits().map(BotJson::limits).orElse(null), java.sql.Types.VARCHAR)
                .param("funded", timestamp(bot.fundedAt()), java.sql.Types.TIMESTAMP)
                .param("activated", timestamp(bot.activatedAt()), java.sql.Types.TIMESTAMP)
                .param("paused", timestamp(bot.pausedAt()), java.sql.Types.TIMESTAMP)
                .param("stopped", timestamp(bot.stoppedAt()), java.sql.Types.TIMESTAMP)
                .param("updated", Timestamp.from(bot.updatedAt()))
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("owner", bot.scope().ownerUserId())
                .update();
    }

    /**
     * 261201-bot-delete-discovery U1 (BR4.3, NFR5.10): writes only the selection of the bot of the tenant when its
     * version is still {@code expectedVersion}; returns the rows written (0 is {@code 409 BOT_CONFLICT}). The state
     * and the limits never change here.
     */
    public int saveSelection(Bot bot, long expectedVersion, Instant now) {
        return jdbc.sql("""
                        update bot set token_selection = cast(:selection as jsonb), updated_at = :updated,
                                       change_seq = nextval('bot_change_seq'), version = version + 1
                        where bot_id = :bot and tenant_id = :tenant and owner_user_id = :owner
                          and version = :expected
                        """)
                .param("selection", BotJson.selection(bot.selection()))
                .param("updated", Timestamp.from(now))
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("owner", bot.scope().ownerUserId())
                .param("expected", expectedVersion)
                .update();
    }

    /** Writes the new status (and its instants) of a bot: {@link #save} with the status timestamps of BR2. */
    public void updateStatus(Bot bot) {
        save(bot);
    }

    /** BR8.1: renews the mark of the bot without any other change (a completed cycle, F3). */
    public void renewMark(UUID botId) {
        jdbc.sql("update bot set change_seq = nextval('bot_change_seq') where bot_id = :bot")
                .param("bot", botId)
                .update();
    }

    /** BR6.1: the bots of a person, optionally of one state, by cursor (last update descending, then id). */
    public BotPage list(TenantScope scope, Optional<BotState> state, Optional<String> cursor, int limit) {
        return list(scope, state, Optional.empty(), cursor, limit);
    }

    /**
     * 261121-paper-real-unico U3 (BR1.2, BR6.3, NFR1.2): the same page with the market as one more filter; the order of
     * the page (and its cursor) does not change with the filter, so it never mixes the modes by value.
     *
     * @param market {@code PAPER} or {@code REAL}; empty for both
     */
    public BotPage list(
            TenantScope scope, Optional<BotState> state, Optional<String> market, Optional<String> cursor, int limit) {
        Optional<Cursor> after = cursor.map(Cursor::decode);
        // 261201-bot-delete-discovery U2 (BR4.1, PD-1): a bot marked as deleted never appears in the list.
        StringBuilder sql = new StringBuilder(SELECT_BOT)
                .append(" where b.tenant_id = :tenant and b.owner_user_id = :owner")
                .append(NOT_DELETED);
        state.ifPresent(s -> sql.append(" and b.state = :state"));
        market.ifPresent(m -> sql.append(" and b.market = :market"));
        after.ifPresent(c -> sql.append(" and (b.updated_at, b.bot_id) < (:afterUpdated, :afterBot)"));
        sql.append(" order by b.updated_at desc, b.bot_id desc limit :limit");
        var statement = jdbc.sql(sql.toString())
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .param("limit", limit + 1);
        if (state.isPresent()) {
            statement = statement.param("state", state.get().name());
        }
        if (market.isPresent()) {
            statement = statement.param("market", market.get());
        }
        if (after.isPresent()) {
            statement = statement
                    .param("afterUpdated", Timestamp.from(after.get().updatedAt()))
                    .param("afterBot", after.get().botId());
        }
        List<Bot> rows = statement.query(JdbcBotRepository::mapBot).list();
        if (rows.size() <= limit) {
            return new BotPage(rows, Optional.empty());
        }
        List<Bot> page = rows.subList(0, limit);
        Bot last = page.getLast();
        return new BotPage(List.copyOf(page), Optional.of(new Cursor(last.updatedAt(), last.botId()).encode()));
    }

    /** BR2.2: the ACTIVE bots of the person, counted by the caller UNDER the owner lock. */
    public long countActive(TenantScope scope) {
        return jdbc.sql("select count(*) from bot b where b.tenant_id = :tenant and b.owner_user_id = :owner"
                        + " and b.state = 'ACTIVE'" + NOT_DELETED)
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .query(Long.class)
                .single();
    }

    /** 261201-bot-delete-discovery U1 (OD-2): an ACTIVE bot in discovery for 24 hours or more, and its mode. */
    public record DiscoveryBot(UUID botId, boolean real) {}

    /**
     * 261201-bot-delete-discovery U1 (observability-design.md OD-2, SD-2): task of the system without tenant, called only
     * by {@code DiscoveryStarvationJob} of the worker: the ACTIVE bots in DISCOVERY whose {@code active_since} is at or
     * before {@code cutoff}. A selection stored without a kind (before the U1) is DISCOVERY when it has neither tokens
     * nor rules (BR4.4). Only bot ids and modes leave this method; nothing goes to a log, a metric or a web answer.
     */
    public List<DiscoveryBot> activeDiscoveryBotsSince(Instant cutoff) {
        return jdbc.sql("""
                        select bot_id, market from bot
                        where state = 'ACTIVE' and active_since <= :cutoff
                          and coalesce(token_selection->>'kind',
                                case when jsonb_array_length(coalesce(token_selection->'tokens', '[]'::jsonb)) > 0
                                       then 'TOKENS'
                                     when jsonb_array_length(coalesce(token_selection->'rules', '[]'::jsonb)) > 0
                                       then 'CUSTOM_RULES'
                                     else 'DISCOVERY' end) = 'DISCOVERY'""")
                .param("cutoff", Timestamp.from(cutoff))
                .query((rs, row) ->
                        new DiscoveryBot(rs.getObject("bot_id", UUID.class), "REAL".equals(rs.getString("market"))))
                .list();
    }

    /** BR7.3: bots per state of every tenant (every state present, zero included), without any identifier. */
    public Map<BotState, Long> countByState() {
        Map<BotState, Long> counts = zeroes();
        jdbc.sql("select state, count(*) as n from bot group by state").query(rs -> {
            counts.put(BotState.valueOf(rs.getString("state")), rs.getLong("n"));
        });
        return counts;
    }

    /** BR7.3: bots per state of ONE person. */
    public Map<BotState, Long> countByState(TenantScope scope) {
        Map<BotState, Long> counts = zeroes();
        jdbc.sql("select state, count(*) as n from bot b where b.tenant_id = :tenant and b.owner_user_id = :owner"
                        + NOT_DELETED + " group by state")
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .query(rs -> {
                    counts.put(BotState.valueOf(rs.getString("state")), rs.getLong("n"));
                });
        return counts;
    }

    // ----- worker lists: the scope comes from each row (BR2.10) -----

    /** BR3.1: the ACTIVE bots of the slot, by the partial index of the dispatch. */
    public List<BotRef> activeBots() {
        return jdbc.sql("select bot_id, tenant_id, owner_user_id from bot b where b.state = 'ACTIVE'" + NOT_DELETED
                        + " order by bot_id")
                .query(JdbcBotRepository::mapRef)
                .list();
    }

    // ----- 261121-paper-real-unico U4: the dispatch with the market and the checks before the read (BR2.5) -----

    /** {@link #activeBots} with the market of each bot; the scope still comes from each row (BR2.10). */
    static final String ACTIVE_DISPATCH_SQL = "select bot_id, tenant_id, owner_user_id, market from bot b"
            + " where b.state = 'ACTIVE' and not exists (select 1 from bot_deletion d where d.bot_id = b.bot_id)"
            + " order by bot_id";

    /** P1: the state, the pause reasons and the market of the bot, and its mark M0 (BR3.1); by the primary key. */
    static final String PRECHECK_SQL = "select state, pause_reasons, market, change_seq from bot"
            + " where bot_id = :bot and tenant_id = :tenant and owner_user_id = :owner";

    /** P2: the slot of the bot is already claimed ({@code bot_cycle_slot_uq}). */
    static final String SLOT_CLAIMED_SQL =
            "select exists (select 1 from bot_cycle where bot_id = :bot and slot_start = :slot)";

    /** One ACTIVE bot of the dispatch and its market. */
    public record ActiveBot(BotRef ref, com.memetrade.bots.domain.BotMarket market) {}

    /** The row of P1: what decides whether the cycle of a REAL bot will run, and the mark M0 of the bot. */
    public record PrecheckRow(
            BotState state,
            java.util.Set<PauseReason> reasons,
            com.memetrade.bots.domain.BotMarket market,
            long changeSeq) {

        public PrecheckRow {
            reasons = java.util.Set.copyOf(reasons);
        }
    }

    /** U4 (BR2.5, alignment A15): the ACTIVE bots of the slot with their market, read without a lock. */
    public List<ActiveBot> activeDispatch() {
        return jdbc.sql(ACTIVE_DISPATCH_SQL)
                .query((rs, row) -> new ActiveBot(
                        mapRef(rs, row), com.memetrade.bots.domain.BotMarket.valueOf(rs.getString("market"))))
                .list();
    }

    /** U4 P1 (F1 steps 0 and 1, alignment A9): autocommit, no lock; empty for a bot of anybody else. */
    public Optional<PrecheckRow> precheckRow(BotRef bot) {
        return jdbc.sql(PRECHECK_SQL)
                .param("bot", bot.botId())
                .param("tenant", bot.scope().tenantId())
                .param("owner", bot.scope().ownerUserId())
                .query((rs, row) -> new PrecheckRow(
                        BotState.valueOf(rs.getString("state")),
                        pauseReasons(rs.getString("pause_reasons")),
                        com.memetrade.bots.domain.BotMarket.valueOf(rs.getString("market")),
                        rs.getLong("change_seq")))
                .optional();
    }

    /** U4 P2: whether the slot of the bot was already claimed by a cycle. */
    public boolean slotClaimed(UUID botId, Instant slotStart) {
        return jdbc.sql(SLOT_CLAIMED_SQL)
                .param("bot", botId)
                .param("slot", Timestamp.from(slotStart))
                .query(Boolean.class)
                .single();
    }

    private static EnumSet<PauseReason> pauseReasons(String reasons) {
        EnumSet<PauseReason> parsed = EnumSet.noneOf(PauseReason.class);
        if (reasons != null && !reasons.isBlank()) {
            Arrays.stream(reasons.split(","))
                    .map(String::trim)
                    .map(PauseReason::valueOf)
                    .forEach(parsed::add);
        }
        return parsed;
    }

    /** BR2.6: the bots paused with {@code reason} (midnight: DAILY_LOSS). */
    public List<BotRef> botsWith(PauseReason reason) {
        return jdbc.sql("select bot_id, tenant_id, owner_user_id from bot where state = 'PAUSED'"
                        + " and (',' || pause_reasons || ',') like :pattern order by bot_id")
                .param("pattern", "%," + reason.name() + ",%")
                .query(JdbcBotRepository::mapRef)
                .list();
    }

    /** BR2.8: the bots in {@code state} (closing check: CLOSING_PENDING). */
    public List<BotRef> botsIn(BotState state) {
        return jdbc.sql("select bot_id, tenant_id, owner_user_id from bot where state = :state order by bot_id")
                .param("state", state.name())
                .query(JdbcBotRepository::mapRef)
                .list();
    }

    /** BR7.1: one batch of ACTIVE and PAUSED bots after {@code after} (keyset by id), as already committed. */
    public List<BotRef> activeOrPaused(Optional<UUID> after, int limit) {
        return jdbc.sql("select bot_id, tenant_id, owner_user_id from bot where state in ('ACTIVE', 'PAUSED')"
                        + " and bot_id > :after order by bot_id limit :limit")
                .param("after", after.orElse(LOWEST_ID))
                .param("limit", limit)
                .query(JdbcBotRepository::mapRef)
                .list();
    }

    /** BR7.2: one batch of bots that still carry SYSTEM after {@code after}. */
    public List<BotRef> withSystemReason(Optional<UUID> after, int limit) {
        return jdbc.sql("select bot_id, tenant_id, owner_user_id from bot where state = 'PAUSED'"
                        + " and (',' || pause_reasons || ',') like '%,SYSTEM,%' and bot_id > :after"
                        + " order by bot_id limit :limit")
                .param("after", after.orElse(LOWEST_ID))
                .param("limit", limit)
                .query(JdbcBotRepository::mapRef)
                .list();
    }

    // ----- marks (C18) -----

    /** BR8.1: the highest change mark of the person's bots; zero without bots. */
    public long markFor(TenantScope scope) {
        return jdbc.sql("select coalesce(max(change_seq), 0) from bot where tenant_id = :tenant"
                        + " and owner_user_id = :owner")
                .param("tenant", scope.tenantId())
                .param("owner", scope.ownerUserId())
                .query(Long.class)
                .single();
    }

    /**
     * The registered exception without TenantScope (performance-design.md): ONE query for the explicit pairs of the
     * open live channels, returning only (tenant, person, mark); a pair without bots maps to zero.
     */
    public Map<TenantScope, Long> marksFor(Collection<TenantScope> scopes) {
        Map<TenantScope, Long> marks = new HashMap<>();
        if (scopes.isEmpty()) {
            return marks;
        }
        List<TenantScope> pairs = List.copyOf(new java.util.LinkedHashSet<>(scopes));
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < pairs.size(); i++) {
            in.append(i == 0 ? "" : ", ")
                    .append("(:t")
                    .append(i)
                    .append(", :o")
                    .append(i)
                    .append(")");
            marks.put(pairs.get(i), 0L);
        }
        var statement = jdbc.sql("select tenant_id, owner_user_id, max(change_seq) as mark from bot"
                + " where (tenant_id, owner_user_id) in (" + in + ") group by tenant_id, owner_user_id");
        for (int i = 0; i < pairs.size(); i++) {
            statement = statement
                    .param("t" + i, pairs.get(i).tenantId())
                    .param("o" + i, pairs.get(i).ownerUserId());
        }
        statement.query(rs -> {
            marks.put(
                    new TenantScope(rs.getObject("tenant_id", UUID.class), rs.getObject("owner_user_id", UUID.class)),
                    rs.getLong("mark"));
        });
        return marks;
    }

    // ----- limits versions -----

    public void insertLimits(UUID botId, int version, BotLimits limits, UUID createdBy, Instant now) {
        jdbc.sql("""
                        insert into bot_limits_version (bot_id, version, max_order_size, max_token_exposure,
                            max_total_exposure, max_daily_loss, max_drawdown_pct, max_slippage_pct, min_liquidity,
                            min_interval_seconds, created_at, created_by)
                        values (:bot, :version, :order, :token, :total, :daily, :drawdown, :slippage, :liquidity,
                                :interval, :now, :by)
                        """)
                .param("bot", botId)
                .param("version", version)
                .param("order", limits.maxOrderSize())
                .param("token", limits.maxTokenExposure())
                .param("total", limits.maxTotalExposure())
                .param("daily", limits.maxDailyLoss())
                .param("drawdown", limits.maxDrawdownPct())
                .param("slippage", limits.maxSlippagePct())
                .param("liquidity", limits.minLiquidity())
                .param("interval", limits.minIntervalSeconds())
                .param("now", Timestamp.from(now))
                .param("by", createdBy)
                .update();
    }

    public Optional<BotLimits> limits(UUID botId, int version) {
        return jdbc.sql("""
                        select max_order_size, max_token_exposure, max_total_exposure, max_daily_loss,
                               max_drawdown_pct, max_slippage_pct, min_liquidity, min_interval_seconds
                        from bot_limits_version where bot_id = :bot and version = :version
                        """)
                .param("bot", botId)
                .param("version", version)
                .query((rs, row) -> new BotLimits(
                        rs.getBigDecimal("max_order_size"),
                        rs.getBigDecimal("max_token_exposure"),
                        rs.getBigDecimal("max_total_exposure"),
                        rs.getBigDecimal("max_daily_loss"),
                        rs.getBigDecimal("max_drawdown_pct"),
                        rs.getBigDecimal("max_slippage_pct"),
                        rs.getBigDecimal("min_liquidity"),
                        rs.getLong("min_interval_seconds")))
                .optional();
    }

    // ----- holdings (BR3.7) -----

    public Map<TokenId, Instant> holdings(UUID botId) {
        Map<TokenId, Instant> holdings = new LinkedHashMap<>();
        jdbc.sql("select chain, token_mint, opened_at from bot_holding where bot_id = :bot order by opened_at")
                .param("bot", botId)
                .query(rs -> {
                    holdings.put(
                            new TokenId(rs.getString("chain"), rs.getString("token_mint")),
                            rs.getTimestamp("opened_at").toInstant());
                });
        return holdings;
    }

    /** The first BUY fill with the position at zero opens the holding; a later one keeps the first opening. */
    public void openHolding(UUID botId, TokenId token, Instant openedAt) {
        jdbc.sql("""
                        insert into bot_holding (bot_id, chain, token_mint, opened_at) values (:bot, :chain, :mint, :at)
                        on conflict (bot_id, chain, token_mint) do nothing
                        """)
                .param("bot", botId)
                .param("chain", token.chain())
                .param("mint", token.mint())
                .param("at", Timestamp.from(openedAt))
                .update();
    }

    public void closeHolding(UUID botId, TokenId token) {
        jdbc.sql("delete from bot_holding where bot_id = :bot and chain = :chain and token_mint = :mint")
                .param("bot", botId)
                .param("chain", token.chain())
                .param("mint", token.mint())
                .update();
    }

    // ----- system pause state (C16) -----

    /** Read WITHOUT a lock (the cycle's extra defence, BR3.3). */
    public boolean systemPaused() {
        return jdbc.sql("select active from system_pause_state where id = 1")
                .query(Boolean.class)
                .single();
    }

    /** Written by the system pause and its lifting with the row locked (BR7.1, BR7.2). */
    public void setSystemPaused(boolean active, String correlationId, Instant now) {
        jdbc.sql("update system_pause_state set active = :active, changed_at = :now, correlation_id = :correlation"
                        + " where id = 1")
                .param("active", active)
                .param("now", Timestamp.from(now))
                .param("correlation", correlationId.length() > 100 ? correlationId.substring(0, 100) : correlationId)
                .update();
    }

    // ----- mapping -----

    static Bot mapBot(ResultSet rs, int row) throws SQLException {
        BotState state = BotState.valueOf(rs.getString("state"));
        String reasons = rs.getString("pause_reasons");
        EnumSet<PauseReason> parsed = EnumSet.noneOf(PauseReason.class);
        if (reasons != null && !reasons.isBlank()) {
            Arrays.stream(reasons.split(","))
                    .map(String::trim)
                    .map(PauseReason::valueOf)
                    .forEach(parsed::add);
        }
        int limitsVersion = rs.getInt("current_limits_version");
        boolean noLimits = rs.wasNull();
        String draftLimits = rs.getString("draft_limits");
        return new Bot(
                rs.getObject("bot_id", UUID.class),
                new TenantScope(rs.getObject("tenant_id", UUID.class), rs.getObject("owner_user_id", UUID.class)),
                rs.getString("name"),
                StrategyId.valueOf(rs.getString("template_id")),
                rs.getString("template_version"),
                BotJson.parameters(rs.getString("parameters")),
                BotJson.selection(rs.getString("token_selection")),
                Optional.ofNullable(rs.getBigDecimal("virtual_balance")),
                new BotStatus(state, parsed),
                rs.getLong("change_seq"),
                rs.getInt("draft_step"),
                noLimits ? Optional.empty() : Optional.of(limitsVersion),
                draftLimits == null ? Optional.empty() : Optional.of(BotJson.limits(draftLimits)),
                instant(rs, "funded_at"),
                instant(rs, "activated_at"),
                instant(rs, "paused_at"),
                instant(rs, "stopped_at"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant(),
                rs.getLong("version"),
                com.memetrade.bots.domain.BotMarket.valueOf(rs.getString("market")));
    }

    private static BotRef mapRef(ResultSet rs, int row) throws SQLException {
        return new BotRef(
                rs.getObject("bot_id", UUID.class),
                new TenantScope(rs.getObject("tenant_id", UUID.class), rs.getObject("owner_user_id", UUID.class)));
    }

    private static Optional<Instant> instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? Optional.empty() : Optional.of(value.toInstant());
    }

    private static Timestamp timestamp(Optional<Instant> instant) {
        return instant.map(Timestamp::from).orElse(null);
    }

    private static String reasons(BotStatus status) {
        List<String> names = new ArrayList<>();
        status.orderedReasons().forEach(reason -> names.add(reason.name()));
        return String.join(",", names);
    }

    private static Map<BotState, Long> zeroes() {
        Map<BotState, Long> counts = new EnumMap<>(BotState.class);
        for (BotState state : BotState.values()) {
            counts.put(state, 0L);
        }
        return counts;
    }

    /** The opaque keyset cursor of the list: last update (microseconds) and bot id, base64url. */
    record Cursor(Instant updatedAt, UUID botId) {
        String encode() {
            String raw = updatedAt.getEpochSecond() + "." + updatedAt.getNano() + ":" + botId;
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        }

        static Cursor decode(String cursor) {
            try {
                String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
                String[] parts = raw.split(":", 2);
                String[] seconds = parts[0].split("\\.", 2);
                return new Cursor(
                        Instant.ofEpochSecond(Long.parseLong(seconds[0]), Long.parseLong(seconds[1])),
                        UUID.fromString(parts[1]));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException invalid) {
                throw new InvalidCursorException();
            }
        }
    }

    /** A cursor that this repository did not issue; the route answers 400 VALIDATION_FAILED on {@code cursor}. */
    public static final class InvalidCursorException extends RuntimeException {
        InvalidCursorException() {
            super("Invalid cursor");
        }
    }
}
