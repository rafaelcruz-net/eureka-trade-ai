package com.memetrade.shared.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.actuate.health.Status;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 261211-canvas-charts U1, Step 12 (C5; BR3.4, BR3.5; NFR7.1, NFR7.6, NFR8.1 to NFR8.5, NFR8.7, NFR8.8, NFR13.4): the
 * single scheduler of the chart series, with doubles of the passes: the order, the isolated failure, the metrics from
 * the {@link PassOutcome}, a correlation id per pass, a log without any account and the cron aligned to UTC in the
 * worker only.
 */
@Tag("u1-pnl-chart")
class ChartSeriesSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-11-30T10:05:00Z");

    private final MutableClock clock = new MutableClock(NOW);
    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    private final List<String> calls = new ArrayList<>();
    private final List<String> correlationIds = new ArrayList<>();
    private ListAppender<ILoggingEvent> logs;

    @BeforeEach
    void captureTheLogs() {
        logs = new ListAppender<>();
        logs.start();
        ((Logger) LoggerFactory.getLogger(ChartSeriesScheduler.class)).addAppender(logs);
    }

    @AfterEach
    void releaseTheLogs() {
        ((Logger) LoggerFactory.getLogger(ChartSeriesScheduler.class)).detachAppender(logs);
    }

    @Test
    void thePassesRunInTheirOrderAtTheInstantOfTheClock() {
        ChartSeriesScheduler scheduler =
                scheduler(pass("pnl", now -> ok("pnl", now, 3, 1, 0)), pass("price", now -> ok("price", now, 0, 0, 0)));

        List<PassOutcome> outcomes = scheduler.runOnce();

        assertThat(calls).containsExactly("pnl@" + NOW, "price@" + NOW);
        assertThat(outcomes).extracting(PassOutcome::passName).containsExactly("pnl", "price");
        assertThat(scheduler.passNames()).containsExactly("pnl", "price");
    }

    @Test
    void aPassThatThrowsIsAFailedPassAndTheNextOneRunsAnyway() {
        ChartSeriesScheduler scheduler = scheduler(
                pass("pnl", now -> {
                    throw new IllegalStateException("test: the pass broke");
                }),
                pass("price", now -> ok("price", now, 0, 0, 0)));

        List<PassOutcome> outcomes = scheduler.runOnce();

        assertThat(outcomes.get(0).failed()).isTrue();
        assertThat(outcomes.get(1).failed()).isFalse();
        assertThat(meters.counter(ChartSeriesScheduler.RUNS, "pass", "pnl", "result", "failed")
                        .count())
                .isEqualTo(1);
        assertThat(meters.counter(ChartSeriesScheduler.RUNS, "pass", "price", "result", "ok")
                        .count())
                .isEqualTo(1);
        assertThat(messages()).anyMatch(line -> line.contains("event=charts_pass_failed") && line.contains("pass=pnl"));
    }

    @Test
    void theMetricsComeFromTheOutcomeOfEachPass() {
        ChartSeriesScheduler scheduler =
                scheduler(pass("pnl", now -> new PassOutcome("pnl", now, 1_500, 7, 2, 40, 1, false, false)));

        scheduler.runOnce();
        scheduler.runOnce();

        assertThat(meters.counter(ChartSeriesScheduler.RUNS, "pass", "pnl", "result", "ok")
                        .count())
                .isEqualTo(2);
        assertThat(meters.counter(ChartSeriesScheduler.POINTS, "pass", "pnl", "status", "KNOWN")
                        .count())
                .isEqualTo(14);
        assertThat(meters.counter(ChartSeriesScheduler.POINTS, "pass", "pnl", "status", "UNKNOWN")
                        .count())
                .isEqualTo(4);
        assertThat(meters.counter(ChartSeriesScheduler.PURGED, "pass", "pnl").count())
                .isEqualTo(80);
        assertThat(meters.counter(ChartSeriesScheduler.ACCOUNT_FAILURES, "pass", "pnl")
                        .count())
                .isEqualTo(2);
        assertThat(meters.timer(ChartSeriesScheduler.DURATION, "pass", "pnl").count())
                .isEqualTo(2);
        assertThat(meters.timer(ChartSeriesScheduler.DURATION, "pass", "pnl")
                        .max(java.util.concurrent.TimeUnit.MILLISECONDS))
                .isEqualTo(1_500);
        assertThat(meters.getMeters())
                .allSatisfy(meter -> assertThat(meter.getId().getTags())
                        .extracting(io.micrometer.core.instrument.Tag::getKey)
                        .isSubsetOf("pass", "result", "status"));
    }

    @Test
    void aSkippedPassCountsOnlyItsRunAndIsNotACompletedPass() {
        ChartSeriesScheduler scheduler = scheduler(pass("pnl", now -> PassOutcome.skipped("pnl", now)));

        scheduler.runOnce();

        assertThat(meters.counter(ChartSeriesScheduler.RUNS, "pass", "pnl", "result", "skipped_locked")
                        .count())
                .isEqualTo(1);
        assertThat(meters.find(ChartSeriesScheduler.POINTS).counters()).isEmpty();
        assertThat(scheduler.lastCompletedAt("pnl")).isEmpty();
    }

    @Test
    void eachPassHasItsOwnCorrelationIdAndTheLogCarriesCountsOnly() {
        ChartSeriesScheduler scheduler =
                scheduler(pass("pnl", now -> ok("pnl", now, 1, 0, 0)), pass("price", now -> ok("price", now, 0, 0, 0)));

        scheduler.runOnce();

        assertThat(correlationIds).hasSize(2).doesNotContainNull();
        assertThat(correlationIds.get(0)).isNotEqualTo(correlationIds.get(1));
        assertThat(MDC.get(CorrelationId.MDC_KEY))
                .as("restored after the round")
                .isNull();
        List<String> lines = messages();
        assertThat(lines)
                .anyMatch(line -> line.contains("event=charts_pass_completed")
                        && line.contains("knownWritten=1")
                        && line.contains("correlationId="));
        assertThat(lines).allSatisfy(line -> assertThat(line)
                .doesNotContain("userId")
                .doesNotContain("tenantId")
                .doesNotContain("wallet")
                .doesNotMatch(".*[1-9A-HJ-NP-Za-km-z]{32,44}.*"));
    }

    @Test
    void theCronIsEveryFiveMinutesInUtcOnlyInTheWorkerAndTheHealthWatchesTheLastCompletedPass() throws Exception {
        Scheduled scheduled = ChartSeriesScheduler.class.getMethod("tick").getAnnotation(Scheduled.class);
        assertThat(scheduled.cron()).isEqualTo("0 */5 * * * *");
        assertThat(scheduled.zone()).isEqualTo("UTC");
        assertThat(ChartSeriesScheduler.class.getAnnotation(ProcessRole.class).value())
                .isEqualTo(ProcessRole.Kind.WORKER);

        ChartSeriesScheduler scheduler = scheduler(pass("pnl", now -> ok("pnl", now, 0, 0, 0)));
        ChartSeriesHealthIndicator health = new ChartSeriesHealthIndicator(scheduler, clock);
        assertThat(health.health().getStatus()).isEqualTo(Status.UP);
        clock.advance(Duration.ofMinutes(16));
        assertThat(health.health().getStatus()).as("no pass for 16 minutes").isEqualTo(Status.DOWN);
        scheduler.runOnce();
        assertThat(health.health().getStatus()).isEqualTo(Status.UP);
        assertThat(health.health().getDetails()).containsKey("pnlLastCompletedAt");
    }

    /**
     * 261211-canvas-charts U3 (NFR7.9): with the two passes, the health watches each one by its name; the price pass
     * failing for more than 15 minutes is DOWN with NO_PASS_COMPLETED even while the P&L pass completes.
     */
    @Test
    void theHealthWatchesThePricePassBesideThePnlPass() {
        boolean[] priceFails = {true};
        ChartSeriesScheduler scheduler = scheduler(
                pass("pnl", now -> ok("pnl", now, 0, 0, 0)),
                pass("price", now -> priceFails[0] ? PassOutcome.failure("price", now, 5) : ok("price", now, 0, 0, 0)));
        ChartSeriesHealthIndicator health = new ChartSeriesHealthIndicator(scheduler, clock);

        clock.advance(Duration.ofMinutes(16));
        scheduler.runOnce();

        assertThat(health.health().getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.health().getDetails())
                .containsEntry("reason", "NO_PASS_COMPLETED")
                .containsKey("pnlLastCompletedAt")
                .doesNotContainKey("priceLastCompletedAt");

        priceFails[0] = false;
        scheduler.runOnce();
        assertThat(health.health().getStatus()).isEqualTo(Status.UP);
        assertThat(health.health().getDetails()).containsKey("priceLastCompletedAt");
    }

    // ----- helpers

    private ChartSeriesScheduler scheduler(SeriesPass... passes) {
        return new ChartSeriesScheduler(List.of(passes), meters, clock);
    }

    private SeriesPass pass(String name, Function<Instant, PassOutcome> body) {
        return new SeriesPass() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public PassOutcome run(Instant now) {
                calls.add(name + "@" + now);
                correlationIds.add(MDC.get(CorrelationId.MDC_KEY));
                return body.apply(now);
            }
        };
    }

    private static PassOutcome ok(String name, Instant now, int known, int unknown, int purged) {
        return new PassOutcome(name, now, 10, known, unknown, purged, 0, false, false);
    }

    private List<String> messages() {
        return logs.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }
}
