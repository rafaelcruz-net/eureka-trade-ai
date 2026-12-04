package com.memetrade.decision.infra;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.decision.api.SelectionKind;
import com.memetrade.decision.api.SelectionRecordErasure;
import com.memetrade.decision.api.SelectionResult.SelectedToken;
import com.memetrade.decision.api.SelectionStatus;
import com.memetrade.marketdata.api.MarketField;
import com.memetrade.marketdata.api.MarketValue;
import com.memetrade.marketdata.api.ResolvedField;
import com.memetrade.marketdata.api.TokenId;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The table {@code cycle_selection_record} of the decision module (261201-bot-delete-discovery U1; BR2.5, BR2.8;
 * security-design.md SD-1, SD-2, SD-6). Every read on the path of a request filters by the tenant; only the two tasks
 * of the system ({@link #purgeOlderThan} and {@link #botsWithSelectionSince}) do not, and ArchUnit restricts their
 * callers ({@code SYSTEM_TASKS_ONLY_IN_WORKER}). The selected tokens are stored as JSON with every decimal as TEXT.
 */
@Repository
public class CycleSelectionRecordRepository implements CycleSelectionHistory, SelectionRecordErasure {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final List<MarketField> FIELDS =
            List.of(MarketField.LIQUIDITY, MarketField.VOLUME_24H, MarketField.HOLDERS, MarketField.CREATED_AT);

    private final JdbcClient jdbc;

    public CycleSelectionRecordRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(NewRecord record) {
        jdbc.sql("""
                        insert into cycle_selection_record (record_id, bot_id, tenant_id, mode, cycle_at, filter_kind,
                            filter_version, risk_score_max, outcome, selected_count, selected, open_position_mints,
                            blocked_removed, unavailable_detail)
                        values (:id, :bot, :tenant, :mode, :at, :kind, :version, :risk, :outcome, :count,
                            cast(:selected as jsonb), cast(:positions as jsonb), :blocked, :detail)""")
                .param("id", UUID.randomUUID())
                .param("bot", record.botId())
                .param("tenant", record.tenantId())
                .param("mode", record.mode())
                .param("at", Timestamp.from(record.cycleAt()))
                .param("kind", filterKind(record.kind()).name())
                .param("version", record.filterVersion().orElse(null))
                .param("risk", record.riskScoreMax().orElse(null))
                .param("outcome", outcome(record.result().status()))
                .param("count", record.result().selected().size())
                .param("selected", write(selected(record.result().selected())))
                .param("positions", write(mints(record.result().exitOnly())))
                .param("blocked", record.blockedRemoved())
                .param("detail", detail(record.result().status()), java.sql.Types.VARCHAR)
                .update();
    }

    @Override
    public Optional<LastCycle> lastCycle(UUID botId, UUID tenantId) {
        return jdbc.sql("""
                        select cycle_at, filter_kind, filter_version, risk_score_max, outcome, unavailable_detail,
                               selected::text as selected, open_position_mints::text as positions
                        from cycle_selection_record
                        where bot_id = :bot and tenant_id = :tenant
                        order by cycle_at desc
                        limit 1""")
                .param("bot", botId)
                .param("tenant", tenantId)
                .query(CycleSelectionRecordRepository::lastCycle)
                .optional();
    }

    @Override
    public Set<UUID> botsWithSelectionSince(Set<UUID> botIds, Instant since) {
        if (botIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(jdbc.sql("""
                        select distinct bot_id from cycle_selection_record
                        where bot_id = any(:ids) and selected_count > 0 and cycle_at >= :since""")
                .param("ids", botIds.toArray(UUID[]::new))
                .param("since", Timestamp.from(since))
                .query(UUID.class)
                .list());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int eraseTenant(UUID tenantId) {
        return jdbc.sql("delete from cycle_selection_record where tenant_id = :tenant")
                .param("tenant", tenantId)
                .update();
    }

    /**
     * Task of the system without tenant (SD-2, BR2.5): deletes at most {@code batch} records with {@code cycle_at}
     * before {@code cutoff}; called only by the purge job of the decision module.
     */
    public int purgeOlderThan(Instant cutoff, int batch) {
        return jdbc.sql("""
                        delete from cycle_selection_record where record_id in (
                            select record_id from cycle_selection_record where cycle_at < :cutoff
                            order by cycle_at limit :batch)""")
                .param("cutoff", Timestamp.from(cutoff))
                .param("batch", batch)
                .update();
    }

    static FilterKind filterKind(SelectionKind kind) {
        return switch (kind) {
            case DISCOVERY -> FilterKind.DEFAULT;
            case CUSTOM_RULES -> FilterKind.CUSTOM_RULES;
            case TOKENS -> FilterKind.TOKENS;
        };
    }

    /**
     * 261201-bot-delete-discovery U3 (RD-4): the check of {@code outcome} does not change, so an image of before the U3
     * still reads every row; {@code BLOCKLIST_UNAVAILABLE} is stored as {@code LISTING_UNAVAILABLE} with its detail.
     */
    static String outcome(SelectionStatus status) {
        return switch (status) {
            case READ -> "SELECTED";
            case BLOCKLIST_UNAVAILABLE -> SelectionStatus.LISTING_UNAVAILABLE.name();
            default -> status.name();
        };
    }

    /** RD-4: {@code BLOCKLIST} for the block list not read, else nothing. */
    static String detail(SelectionStatus status) {
        return status == SelectionStatus.BLOCKLIST_UNAVAILABLE ? BLOCKLIST : null;
    }

    /** RD-4: the pair of the row read back as the status of the image of the U3. */
    static SelectionStatus status(String outcome, String detail) {
        if ("SELECTED".equals(outcome)) {
            return SelectionStatus.READ;
        }
        if (SelectionStatus.LISTING_UNAVAILABLE.name().equals(outcome) && BLOCKLIST.equals(detail)) {
            return SelectionStatus.BLOCKLIST_UNAVAILABLE;
        }
        return SelectionStatus.valueOf(outcome);
    }

    private static final String BLOCKLIST = "BLOCKLIST";

    private static ArrayNode selected(List<SelectedToken> tokens) {
        ArrayNode array = MAPPER.createArrayNode();
        for (SelectedToken token : tokens) {
            ObjectNode node = array.addObject()
                    .put("chain", token.token().chain())
                    .put("mint", token.token().mint());
            if (token.symbol() != null) {
                node.put("symbol", token.symbol());
            }
            token.riskScore().ifPresent(score -> node.put("riskScore", score));
            ObjectNode fields = node.putObject("fields");
            for (MarketField field : FIELDS) {
                ResolvedField resolved = token.fields().get(field);
                ObjectNode value = fields.putObject(field.name());
                if (resolved != null && resolved.value() instanceof MarketValue.Known known) {
                    value.put("value", known.value().toPlainString())
                            .put("observedAt", known.observedAt().toString())
                            .put("source", known.source().name());
                } else {
                    value.put("unknown", true);
                }
            }
        }
        return array;
    }

    private static ArrayNode mints(List<TokenId> tokens) {
        ArrayNode array = MAPPER.createArrayNode();
        tokens.forEach(token -> array.add(token.mint()));
        return array;
    }

    private static LastCycle lastCycle(ResultSet rs, int row) throws SQLException {
        String outcome = rs.getString("outcome");
        return new LastCycle(
                rs.getTimestamp("cycle_at").toInstant(),
                FilterKind.valueOf(rs.getString("filter_kind")),
                Optional.ofNullable((Integer) rs.getObject("filter_version")),
                Optional.ofNullable(rs.getObject("risk_score_max")).map(v -> ((Number) v).intValue()),
                status(outcome, rs.getString("unavailable_detail")),
                tokens(read(rs.getString("selected"))),
                positionMints(read(rs.getString("positions"))));
    }

    private static List<LastCycleToken> tokens(JsonNode array) {
        List<LastCycleToken> tokens = new ArrayList<>();
        for (JsonNode node : array) {
            Map<String, ObservedField> fields = new LinkedHashMap<>();
            node.path("fields")
                    .fields()
                    .forEachRemaining(entry -> fields.put(entry.getKey(), observed(entry.getValue())));
            tokens.add(new LastCycleToken(
                    node.get("chain").asText(),
                    node.get("mint").asText(),
                    node.hasNonNull("symbol") ? node.get("symbol").asText() : null,
                    fields,
                    node.hasNonNull("riskScore")
                            ? Optional.of(node.get("riskScore").asInt())
                            : Optional.empty()));
        }
        return tokens;
    }

    private static ObservedField observed(JsonNode node) {
        if (!node.hasNonNull("value")) {
            return new ObservedField(Optional.empty(), Optional.empty(), Optional.empty());
        }
        return new ObservedField(
                Optional.of(new BigDecimal(node.get("value").asText())),
                Optional.of(Instant.parse(node.get("observedAt").asText())),
                Optional.ofNullable(node.path("source").asText(null)));
    }

    private static List<String> positionMints(JsonNode array) {
        List<String> mints = new ArrayList<>();
        array.forEach(mint -> mints.add(mint.asText()));
        return mints;
    }

    private static JsonNode read(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A stored cycle selection record could not be read", failure);
        }
    }

    private static String write(JsonNode node) {
        try {
            return MAPPER.writeValueAsString(node);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("A cycle selection record could not be written", failure);
        }
    }
}
