package com.memetrade.bots.infra;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 261216-web-canvas-fidelity U2 (BR2.2; NFR8.12; performance-design.md "Quem conta"): a batch read of the last order of
 * one mode that failed on the list of bots. Logged at WARN with the mode and the code only (the correlationId rides in
 * the MDC of the request; never SQL, a token nor an address) and counted in {@code bots_last_order_unknown{mode}}.
 */
@Component
public class LastOrderMetrics {

    private static final Logger log = LoggerFactory.getLogger(LastOrderMetrics.class);

    /** The counter of the pages whose last order of a mode came back unknown. */
    public static final String UNKNOWN_COUNTER = "bots_last_order_unknown";

    private final MeterRegistry meters;

    public LastOrderMetrics(MeterRegistry meters) {
        this.meters = meters;
    }

    public void unknown(String mode, String code) {
        log.warn("event=bots_last_order_unknown mode={} code={}", mode, code);
        meters.counter(UNKNOWN_COUNTER, "mode", mode).increment();
    }
}
