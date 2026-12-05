package com.memetrade.riskassessment.api;

/**
 * 261201-bot-delete-discovery U5 (BR1.4, NFR10.2): the ACTIVE weight version could not be read (none is ACTIVE, or the
 * database failed). The administrative route answers {@code 503 RISK_WEIGHTS_UNAVAILABLE} and nothing is written.
 */
public class RiskWeightsUnavailable extends RuntimeException {

    public RiskWeightsUnavailable(String message, Throwable cause) {
        super(message, cause);
    }
}
