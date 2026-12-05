package com.memetrade.riskassessment.infra;

import com.memetrade.riskassessment.api.RiskBandLimits;
import com.memetrade.riskassessment.api.RiskWeightsUnavailable;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * 261201-bot-delete-discovery U5 (BR1.3, BR1.4; reliability-design.md RD-2): the ACTIVE version of
 * {@code risk_weight_set} and its {@code medium_max}, one read by the status. Without an ACTIVE version, or with the
 * database unreadable, it fails with {@link RiskWeightsUnavailable}: the discovery then creates no version and the route
 * answers {@code 503 RISK_WEIGHTS_UNAVAILABLE}. Read only.
 */
@Repository
public class JdbcRiskBandLimits implements RiskBandLimits {

    private final JdbcClient jdbc;

    public JdbcRiskBandLimits(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public RiskBandLimit active() {
        try {
            return jdbc.sql("select version, medium_max from risk_weight_set where status = 'ACTIVE'")
                    .query((rs, row) -> new RiskBandLimit(rs.getInt("version"), rs.getInt("medium_max")))
                    .optional()
                    .orElseThrow(() -> new RiskWeightsUnavailable("No ACTIVE risk weight version", null));
        } catch (DataAccessException unreadable) {
            throw new RiskWeightsUnavailable("The ACTIVE risk weight version could not be read", unreadable);
        }
    }
}
