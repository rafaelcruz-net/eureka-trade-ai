package com.memetrade.discovery.api;

import java.math.BigDecimal;
import java.util.List;

/**
 * The default filter in force (261201-bot-delete-discovery U1, BR3.1, BR3.2, NFR4.5): one read by primary key of the
 * highest version. Read by the worker at the start of the cycle of a DISCOVERY bot and by the api for the screens.
 * A failure propagates; the cycle turns it into {@code FILTER_UNAVAILABLE} and the screen into an error with retry.
 */
public interface DefaultFilterQuery {

    /**
     * The version in force: the highest one, immutable, with its five rules in the order of {@link Field}.
     *
     * @throws org.springframework.dao.DataAccessException when the database cannot be read (no default is invented)
     */
    DefaultFilter current();

    /** The field of a rule, in the fixed order of the screens (BR5.1). */
    enum Field {
        LIQUIDITY,
        VOLUME_24H,
        HOLDERS,
        AGE_MINUTES,
        RISK_SCORE
    }

    enum Operator {
        GTE,
        LTE
    }

    record Rule(Field field, Operator operator, BigDecimal value) {}

    /**
     * @param version the version of the filter
     * @param riskWeightSetVersion the version of the risk weights its risk bound was copied from
     * @param rules the five rules in the order of {@link Field}
     */
    record DefaultFilter(int version, int riskWeightSetVersion, List<Rule> rules) {
        public DefaultFilter {
            rules = List.copyOf(rules);
        }
    }
}
