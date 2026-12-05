package com.memetrade.riskassessment.api;

/**
 * 261201-bot-delete-discovery U5 (BR1.3, BR1.4; reliability-design.md RD-2): the ACTIVE weight version of the risk
 * indicator and the upper bound of its MEDIUM band, read by the discovery when an administrator creates a version of
 * the default filter. It needs no HTTP request (unlike {@link RiskWeightAdministration}) and changes nothing.
 */
public interface RiskBandLimits {

    /**
     * The ACTIVE weight version and its {@code mediumMax}.
     *
     * @throws RiskWeightsUnavailable when there is no ACTIVE version or the database cannot be read; nothing is
     *     invented
     */
    RiskBandLimit active();

    /**
     * @param weightSetVersion the ACTIVE weight version
     * @param mediumMax the upper bound (inclusive) of its MEDIUM band, 0 to 100
     */
    record RiskBandLimit(int weightSetVersion, int mediumMax) {

        public RiskBandLimit {
            if (weightSetVersion < 1 || mediumMax < 0 || mediumMax > 100) {
                throw new IllegalArgumentException("A risk band limit has its values out of their domain");
            }
        }
    }
}
