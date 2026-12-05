package com.memetrade.realexecution.infra;

import com.memetrade.realexecution.api.CloseRequestStatus;
import com.memetrade.realexecution.api.RealFailureCode;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 261201-bot-delete-discovery U4 (observability-design.md OD-1; NFR5.1 to NFR5.3): the metrics of the close requests,
 * every series registered at zero at start-up, with labels from closed lists only (never a bot, a person, a mint nor a
 * quantity):
 *
 * <ul>
 *   <li>{@code real_close_requests{result}}: COMPLETED or PARTIALLY_FAILED, only when the receipt of the end is
 *       inserted (once per request, RD-2);
 *   <li>{@code real_close_positions{status, reason}}: CLOSED, NO_ROUTE or FAILED with the code of the sale, the reason
 *       of the item or NONE, counted with the end of the request;
 *   <li>{@code real_close_waits_expired{reason}}: a wait that reached 10 minutes;
 *   <li>{@code real_close_holdings_unavailable{route}}: the read of the positions failed on the request, the deletion
 *       or the job (the bots module counts its two routes on the same series).
 * </ul>
 */
@Component
public class CloseRequestMetrics {

    public static final String REQUESTS = "real_close_requests";
    public static final String POSITIONS = "real_close_positions";
    public static final String WAITS_EXPIRED = "real_close_waits_expired";
    public static final String HOLDINGS_UNAVAILABLE = "real_close_holdings_unavailable";

    public static final List<String> RESULTS = List.of("COMPLETED", "PARTIALLY_FAILED");
    public static final List<String> STATUSES = List.of("CLOSED", "NO_ROUTE", "FAILED");
    public static final List<String> WAIT_REASONS = List.of(
            "OTHER_SALE_IN_PROGRESS",
            "BOT_ORDER_IN_PROGRESS",
            "REAL_DISABLED",
            "EXIT_GUARD_WAIT",
            "POSITIONS_UNAVAILABLE");
    public static final List<String> ROUTES = List.of("CLOSE_REQUEST", "DELETE", "JOB");

    /** RD-3: the label {@code reason}: every RealFailureCode, every reason of an item, and NONE. */
    public static final List<String> REASONS = reasons();

    private final Map<String, Counter> requests = new HashMap<>();
    private final Map<String, Counter> positions = new HashMap<>();
    private final Map<String, Counter> waits = new HashMap<>();
    private final Map<String, Counter> unavailable = new HashMap<>();

    public CloseRequestMetrics(MeterRegistry meters) {
        for (String result : RESULTS) {
            requests.put(
                    result,
                    Counter.builder(REQUESTS)
                            .description("Close requests of a REAL bot that ended (U4)")
                            .tag("result", result)
                            .register(meters));
        }
        for (String status : STATUSES) {
            for (String reason : REASONS) {
                positions.put(
                        status + "|" + reason,
                        Counter.builder(POSITIONS)
                                .description("Positions of a close request that ended, by situation (U4)")
                                .tag("status", status)
                                .tag("reason", reason)
                                .register(meters));
            }
        }
        for (String reason : WAIT_REASONS) {
            waits.put(
                    reason,
                    Counter.builder(WAITS_EXPIRED)
                            .description("Waits of an item of a close request that reached 10 minutes (U4)")
                            .tag("reason", reason)
                            .register(meters));
        }
        for (String route : ROUTES) {
            unavailable.put(route, holdingsUnavailableCounter(meters, route));
        }
    }

    /** The series of {@code real_close_holdings_unavailable} of {@code route}; the bots module counts on the same. */
    public static Counter holdingsUnavailableCounter(MeterRegistry meters, String route) {
        return Counter.builder(HOLDINGS_UNAVAILABLE)
                .description("Reads of the positions of a REAL bot that failed for a close request or a deletion (U4)")
                .tag("route", route)
                .register(meters);
    }

    /** NFR5.1, NFR5.2: the end of a request, counted once (the caller inserted the receipt). */
    public void finished(CloseRequestStatus status) {
        require(requests, status.status().name()).increment();
        for (CloseRequestStatus.Position position : status.positions()) {
            if (position.status() == CloseRequestStatus.PositionStatus.CLOSING) {
                continue;
            }
            String reason = position.failureReason().filter(REASONS::contains).orElse("NONE");
            require(positions, position.status().name() + "|" + reason).increment();
        }
    }

    /** NFR5.3: a wait of {@code reason} that reached 10 minutes. */
    public void waitExpired(String reason) {
        require(waits, reason).increment();
    }

    /** NFR5.3: the read of the positions failed for the job. */
    public void holdingsUnavailable(String route) {
        require(unavailable, route).increment();
    }

    private static Counter require(Map<String, Counter> counters, String key) {
        Counter counter = counters.get(key);
        if (counter == null) {
            throw new IllegalArgumentException("Not a pre-registered series of the close requests: " + key);
        }
        return counter;
    }

    private static List<String> reasons() {
        List<String> reasons = new ArrayList<>();
        for (RealFailureCode code : RealFailureCode.values()) {
            reasons.add(code.name());
        }
        for (String reason : WAIT_REASONS) {
            if (!reasons.contains(reason)) {
                reasons.add(reason);
            }
        }
        reasons.add(CloseRequestStatus.NOTHING_TO_SELL);
        reasons.add("NONE");
        return List.copyOf(reasons);
    }
}
