package com.memetrade.discovery.infra;

import com.memetrade.discovery.api.DefaultFilterQuery;
import com.memetrade.discovery.domain.DefaultFilterVersion;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The table {@code default_filter_version} (261201-bot-delete-discovery U1, BR3.1, NFR4.5): the version in force is the
 * highest one, read by the primary key index. A version is never changed nor deleted here.
 */
@Repository
public class JdbcDefaultFilterRepository implements DefaultFilterQuery {

    private final JdbcClient jdbc;

    public JdbcDefaultFilterRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public DefaultFilter current() {
        return toFilter(currentVersion());
    }

    public DefaultFilterVersion currentVersion() {
        return jdbc.sql("""
                        select version, liquidity_min, volume_24h_min, holders_min, age_minutes_min, risk_score_max,
                               risk_weight_set_version, created_by, created_at
                        from default_filter_version order by version desc limit 1""")
                .query((rs, n) -> new DefaultFilterVersion(
                        rs.getInt("version"),
                        rs.getBigDecimal("liquidity_min"),
                        rs.getBigDecimal("volume_24h_min"),
                        rs.getInt("holders_min"),
                        rs.getInt("age_minutes_min"),
                        rs.getInt("risk_score_max"),
                        rs.getInt("risk_weight_set_version"),
                        rs.getString("created_by"),
                        rs.getTimestamp("created_at").toInstant()))
                .optional()
                .orElseThrow(() -> new IllegalStateException("The default filter has no version"));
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
