package com.memetrade.discovery.infra;

import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventCommand;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.discovery.api.DefaultFilterAuditUnavailable;
import com.memetrade.discovery.api.DefaultFilterCommands;
import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.discovery.api.DefaultFilterRefused;
import com.memetrade.discovery.domain.DefaultFilterPolicy;
import com.memetrade.discovery.domain.DefaultFilterPolicy.Accepted;
import com.memetrade.discovery.domain.DefaultFilterPolicy.FilterValues;
import com.memetrade.discovery.domain.DefaultFilterPolicy.Outcome;
import com.memetrade.discovery.domain.DefaultFilterPolicy.Violations;
import com.memetrade.discovery.domain.DefaultFilterVersion;
import com.memetrade.riskassessment.api.RiskBandLimits;
import com.memetrade.riskassessment.api.RiskBandLimits.RiskBandLimit;
import com.memetrade.shared.web.CorrelationId;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The table {@code default_filter_version} (261201-bot-delete-discovery U1, BR3.1, NFR4.5; U5, BR1.2 to BR1.7, BR3.1):
 * the version in force is the highest one, read by the primary key index. Since the U5 an administrator adds versions
 * through {@link DefaultFilterCommands}: only INSERT and SELECT here, never an UPDATE nor a DELETE (ArchUnit,
 * security-design.md SD-2). The INSERT and its event {@code DEFAULT_FILTER_VERSION_CREATED} share the transaction of
 * the caller (SD-4); the primary key stops two versions with the same number (scalability-design.md SC-3).
 */
@Repository
public class JdbcDefaultFilterRepository implements DefaultFilterQuery, DefaultFilterCommands {

    private static final Logger log = LoggerFactory.getLogger(JdbcDefaultFilterRepository.class);

    private static final String COLUMNS = """
            select version, liquidity_min, volume_24h_min, holders_min, age_minutes_min, risk_score_max,
                   risk_weight_set_version, created_by, created_at
            from default_filter_version""";

    private final JdbcClient jdbc;
    private final RiskBandLimits limits;
    private final AuditEventPublisher audit;
    private final Clock clock;

    public JdbcDefaultFilterRepository(JdbcClient jdbc, RiskBandLimits limits, AuditEventPublisher audit, Clock clock) {
        this.jdbc = jdbc;
        this.limits = limits;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public DefaultFilter current() {
        return toFilter(currentVersion());
    }

    public DefaultFilterVersion currentVersion() {
        return jdbc.sql(COLUMNS + " order by version desc limit 1")
                .query((rs, n) -> version(rs))
                .optional()
                .orElseThrow(() -> new IllegalStateException("The default filter has no version"));
    }

    /** BR1.7, PD-2: every version, newest first, and the ACTIVE weights (a small table, no pagination: SC-1). */
    @Override
    public History history() {
        RiskBandLimit limit = limits.active();
        List<VersionView> versions = jdbc.sql(COLUMNS + " order by version desc")
                .query((rs, n) -> view(version(rs)))
                .list();
        if (versions.isEmpty()) {
            throw new IllegalStateException("The default filter has no version");
        }
        return new History(
                versions.getFirst().version(), new RiskLimit(limit.weightSetVersion(), limit.mediumMax()), versions);
    }

    @Override
    public VersionView createVersion(Draft draft, UUID actor, LooseningConfirmation confirmation) {
        RiskBandLimit limit = limits.active();
        DefaultFilterVersion current = currentVersion();
        Outcome outcome = DefaultFilterPolicy.check(draft, current, limit.mediumMax());
        if (outcome instanceof Violations refused) {
            throw new DefaultFilterRefused(
                    refused.code(),
                    refused.violations(),
                    draft == null ? null : draft.baseVersion(),
                    current.version());
        }
        Accepted accepted = (Accepted) outcome;
        Optional<ConfirmedCount> confirmed =
                accepted.loosened() ? Optional.of(confirmation.confirm(current.version())) : Optional.empty();
        DefaultFilterVersion created = new DefaultFilterVersion(
                accepted.version(),
                accepted.values().liquidityMin(),
                accepted.values().volume24hMin(),
                accepted.values().holdersMin(),
                accepted.values().ageMinutesMin(),
                accepted.values().riskScoreMax(),
                limit.weightSetVersion(),
                actor.toString(),
                clock.instant());
        insert(created, current, draft.baseVersion());
        publish(current, created, accepted.loosened(), confirmed, actor);
        log.info(
                "Default filter version created: version={}, baseVersion={}, loosened={}, actor={}",
                created.version(),
                draft.baseVersion(),
                accepted.loosened(),
                actor);
        return view(created);
    }

    /**
     * SC-3: the second of two creations from the same base meets the primary key. {@code on conflict do nothing} waits
     * for the first one and writes nothing, so the transaction stays usable (the idempotency key is released in it) and
     * the creation is refused as a version conflict.
     */
    private void insert(DefaultFilterVersion created, DefaultFilterVersion current, Integer baseVersion) {
        int inserted = jdbc.sql("""
                        insert into default_filter_version (version, liquidity_min, volume_24h_min, holders_min,
                            age_minutes_min, risk_score_max, risk_weight_set_version, created_by, created_at)
                        values (:version, :liquidity, :volume, :holders, :age, :risk, :weights, :by, :at)
                        on conflict (version) do nothing""")
                .param("version", created.version())
                .param("liquidity", created.liquidityMin())
                .param("volume", created.volume24hMin())
                .param("holders", created.holdersMin())
                .param("age", created.ageMinutesMin())
                .param("risk", created.riskScoreMax())
                .param("weights", created.riskWeightSetVersion())
                .param("by", created.createdBy())
                .param("at", Timestamp.from(created.createdAt()))
                .update();
        if (inserted != 1) {
            throw new DefaultFilterRefused(
                    DefaultFilterRefused.Code.FILTER_VERSION_CONFLICT, List.of(), baseVersion, current.version());
        }
    }

    /** BR3.1, OB-3: a failed event rolls the version back with it; the route answers 503. */
    private void publish(
            DefaultFilterVersion previous,
            DefaultFilterVersion created,
            boolean loosened,
            Optional<ConfirmedCount> confirmed,
            UUID actor) {
        Map<String, String> details = new LinkedHashMap<>();
        values("previous", previous, details);
        values("new", created, details);
        details.put("riskWeightSetVersion", Integer.toString(created.riskWeightSetVersion()));
        details.put("loosened", Boolean.toString(loosened));
        confirmed.ifPresent(count -> {
            details.put("confirmedPaper", Integer.toString(count.paper()));
            details.put("confirmedReal", Integer.toString(count.real()));
        });
        try {
            audit.publish(AuditEventCommand.admin(
                    actor,
                    AuditActions.DEFAULT_FILTER_VERSION_CREATED,
                    "default-filter-version:" + created.version(),
                    CorrelationId.current(),
                    created.createdAt(),
                    details));
        } catch (RuntimeException unwritten) {
            throw new DefaultFilterAuditUnavailable(unwritten);
        }
    }

    private static void values(String prefix, DefaultFilterVersion version, Map<String, String> details) {
        FilterValues values = FilterValues.of(version);
        details.put(prefix + "Version", Integer.toString(version.version()));
        details.put(prefix + "LiquidityMin", plain(values.liquidityMin()));
        details.put(prefix + "Volume24hMin", plain(values.volume24hMin()));
        details.put(prefix + "HoldersMin", Integer.toString(values.holdersMin()));
        details.put(prefix + "AgeMinutesMin", Integer.toString(values.ageMinutesMin()));
        details.put(prefix + "RiskScoreMax", Integer.toString(values.riskScoreMax()));
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static DefaultFilterVersion version(ResultSet rs) throws SQLException {
        return new DefaultFilterVersion(
                rs.getInt("version"),
                rs.getBigDecimal("liquidity_min"),
                rs.getBigDecimal("volume_24h_min"),
                rs.getInt("holders_min"),
                rs.getInt("age_minutes_min"),
                rs.getInt("risk_score_max"),
                rs.getInt("risk_weight_set_version"),
                rs.getString("created_by"),
                rs.getTimestamp("created_at").toInstant());
    }

    private static VersionView view(DefaultFilterVersion version) {
        DefaultFilter filter = toFilter(version);
        return new VersionView(
                version.version(),
                version.riskWeightSetVersion(),
                filter.rules(),
                version.createdBy(),
                version.createdAt());
    }

    static DefaultFilter toFilter(DefaultFilterVersion version) {
        return new DefaultFilter(
                version.version(),
                version.riskWeightSetVersion(),
                List.of(
                        new Rule(Field.LIQUIDITY, Operator.GTE, version.liquidityMin()),
                        new Rule(Field.VOLUME_24H, Operator.GTE, version.volume24hMin()),
                        new Rule(Field.HOLDERS, Operator.GTE, BigDecimal.valueOf(version.holdersMin())),
                        new Rule(Field.AGE_MINUTES, Operator.GTE, BigDecimal.valueOf(version.ageMinutesMin())),
                        new Rule(Field.RISK_SCORE, Operator.LTE, BigDecimal.valueOf(version.riskScoreMax()))));
    }
}
