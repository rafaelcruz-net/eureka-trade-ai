package com.memetrade.shared.scheduling;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 261211-canvas-charts U1, C5 (ADR-003; BR3.4, BR3.5; NFR7.1, NFR7.6, NFR8.1 to NFR8.5, NFR8.7, NFR8.8): the ONE
 * scheduled method of the chart series, only in the worker. Every 5 minutes, aligned to the UTC clock (cron
 * {@code 0 *}{@code /5 * * * *}, never an interval since the start), it calls the registered {@link SeriesPass} in
 * their fixed order (the P&L PAPER history first; U3 adds the hourly price), each in its own {@code try} with its own
 * correlation id in the MDC: a pass that throws is a failed pass, and the next one runs anyway. It knows only the
 * interface, never a class of a module (ArchUnit).
 *
 * <p>From each {@link PassOutcome} it publishes {@code charts_pass_runs_total{pass,result}},
 * {@code charts_pass_duration{pass}}, {@code charts_pass_points_written_total{pass,status}},
 * {@code charts_pass_purged_rows_total{pass}} and {@code charts_pass_account_failures_total{pass}}, and logs
 * {@code charts_pass_completed} or {@code charts_pass_failed}. No label nor log line carries an account.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class ChartSeriesScheduler {

    private static final Logger log = LoggerFactory.getLogger(ChartSeriesScheduler.class);

    /** NFR7.1: every 5 minutes, at the minutes multiple of 5 of the UTC clock. */
    public static final String CRON = "0 */5 * * * *";

    static final String RUNS = "charts.pass.runs";
    static final String DURATION = "charts.pass.duration";
    static final String POINTS = "charts.pass.points.written";
    static final String PURGED = "charts.pass.purged.rows";
    static final String ACCOUNT_FAILURES = "charts.pass.account.failures";

    private final List<SeriesPass> passes;
    private final MeterRegistry meters;
    private final Clock clock;
    private final Map<String, Instant> lastCompleted = new ConcurrentHashMap<>();
    private final Instant startedAt;

    public ChartSeriesScheduler(List<SeriesPass> passes, MeterRegistry meters, Clock clock) {
        this.passes = List.copyOf(passes);
        this.meters = meters;
        this.clock = clock;
        this.startedAt = clock.instant();
    }

    @Scheduled(cron = CRON, zone = "UTC")
    public void tick() {
        runOnce();
    }

    /** One round: every pass in order, each isolated; returns what each did. */
    public List<PassOutcome> runOnce() {
        return passes.stream().map(this::runIsolated).toList();
    }

    /** The names of the passes, in the order they run. */
    public List<String> passNames() {
        return passes.stream().map(SeriesPass::name).toList();
    }

    /** The last instant a pass completed without failing (lock skips do not count); empty before the first. */
    public Optional<Instant> lastCompletedAt(String passName) {
        return Optional.ofNullable(lastCompleted.get(passName));
    }

    /** The instant this scheduler was created, the reference before the first completed pass. */
    public Instant startedAt() {
        return startedAt;
    }

    private PassOutcome runIsolated(SeriesPass pass) {
        return CorrelationId.withNew(() -> {
            Instant now = clock.instant();
            PassOutcome outcome;
            try {
                outcome = pass.run(now);
            } catch (RuntimeException failure) {
                log.error(
                        "event=charts_pass_failed pass={} exceptionClass={} correlationId={}",
                        pass.name(),
                        failure.getClass().getSimpleName(),
                        CorrelationId.current());
                outcome = PassOutcome.failure(
                        pass.name(), now, Duration.between(now, clock.instant()).toMillis());
            }
            publish(outcome);
            return outcome;
        });
    }

    private void publish(PassOutcome outcome) {
        String pass = outcome.passName();
        meters.counter(RUNS, "pass", pass, "result", outcome.result()).increment();
        if (outcome.skippedLocked()) {
            return;
        }
        Timer.builder(DURATION).tag("pass", pass).register(meters).record(Duration.ofMillis(outcome.durationMillis()));
        meters.counter(POINTS, "pass", pass, "status", "KNOWN").increment(outcome.knownWritten());
        meters.counter(POINTS, "pass", pass, "status", "UNKNOWN").increment(outcome.unknownWritten());
        meters.counter(PURGED, "pass", pass).increment(outcome.purgedRows());
        meters.counter(ACCOUNT_FAILURES, "pass", pass).increment(outcome.accountFailures());
        if (outcome.failed()) {
            log.error(
                    "event=charts_pass_failed pass={} durationMillis={} correlationId={}",
                    pass,
                    outcome.durationMillis(),
                    CorrelationId.current());
            return;
        }
        lastCompleted.put(pass, outcome.startedAt());
        log.info(
                "event=charts_pass_completed pass={} durationMillis={} knownWritten={} unknownWritten={}"
                        + " purgedRows={} accountFailures={} correlationId={}",
                pass,
                outcome.durationMillis(),
                outcome.knownWritten(),
                outcome.unknownWritten(),
                outcome.purgedRows(),
                outcome.accountFailures(),
                CorrelationId.current());
    }
}
