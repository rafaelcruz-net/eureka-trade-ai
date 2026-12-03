package com.memetrade.bots.worker;

import com.memetrade.bots.infra.DiscoveryMetrics;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.infra.JdbcBotRepository.DiscoveryBot;
import com.memetrade.decision.api.CycleSelectionHistory;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.web.CorrelationId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The gauge {@code discovery_bots_without_selection_24h} (261201-bot-delete-discovery U1, observability-design.md OD-2,
 * NFR5.3; security-design.md SD-2): every {@code memetrade.discovery.starvation-interval} (5 min) in the worker, two
 * reads, each in the module that owns its table, in one read-only transaction with a {@code statement_timeout} of 5 s:
 *
 * <ol>
 *   <li>the {@code bots} module reads its ACTIVE bots in discovery active for 24 hours or more, with their mode;
 *   <li>{@link CycleSelectionHistory#botsWithSelectionSince} answers which of them had a cycle with a selected token in
 *       the same 24 hours.
 * </ol>
 *
 * Each mode receives the count of the difference; a mode absent from the result is written 0. A failure keeps the last
 * values and counts the failure. The ids never leave this class: only the counts by mode are published or logged.
 */
@Component
@ProcessRole(ProcessRole.Kind.WORKER)
public class DiscoveryStarvationJob {

    private static final Logger log = LoggerFactory.getLogger(DiscoveryStarvationJob.class);
    static final Duration WINDOW = Duration.ofHours(24);
    static final String STATEMENT_TIMEOUT = "5s";

    private final JdbcBotRepository bots;
    private final CycleSelectionHistory history;
    private final DiscoveryMetrics metrics;
    private final JdbcClient jdbc;
    private final TransactionTemplate readOnly;
    private final Clock clock;

    public DiscoveryStarvationJob(
            JdbcBotRepository bots,
            CycleSelectionHistory history,
            DiscoveryMetrics metrics,
            JdbcClient jdbc,
            PlatformTransactionManager transactions,
            Clock clock) {
        this.bots = bots;
        this.history = history;
        this.metrics = metrics;
        this.jdbc = jdbc;
        this.readOnly = new TransactionTemplate(transactions);
        this.readOnly.setReadOnly(true);
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${memetrade.discovery.starvation-interval:5m}", initialDelayString = "PT1M")
    public void scheduled() {
        CorrelationId.withNew(() -> {
            runOnce();
            return null;
        });
    }

    /** One run; returns the counts published, or empty when the reads failed. */
    public java.util.Optional<Map<DiscoveryMetrics.Mode, Long>> runOnce() {
        Instant now = clock.instant();
        try {
            Map<DiscoveryMetrics.Mode, Long> counts = readOnly.execute(status -> count(now.minus(WINDOW)));
            metrics.starving(counts, now);
            log.info(
                    "Discovery starvation: paper={}, real={}",
                    counts.getOrDefault(DiscoveryMetrics.Mode.PAPER, 0L),
                    counts.getOrDefault(DiscoveryMetrics.Mode.REAL, 0L));
            return java.util.Optional.of(counts);
        } catch (DataAccessException failure) {
            metrics.starvationFailed();
            log.warn(
                    "Discovery starvation query failed: exceptionClass={}",
                    failure.getClass().getSimpleName());
            return java.util.Optional.empty();
        }
    }

    private Map<DiscoveryMetrics.Mode, Long> count(Instant since) {
        jdbc.sql("set local statement_timeout = '" + STATEMENT_TIMEOUT + "'").update();
        List<DiscoveryBot> candidates = bots.activeDiscoveryBotsSince(since);
        Set<java.util.UUID> ids = new HashSet<>();
        candidates.forEach(bot -> ids.add(bot.botId()));
        Set<java.util.UUID> fed = history.botsWithSelectionSince(ids, since);
        Map<DiscoveryMetrics.Mode, Long> counts = new EnumMap<>(DiscoveryMetrics.Mode.class);
        for (DiscoveryMetrics.Mode mode : DiscoveryMetrics.Mode.values()) {
            counts.put(mode, 0L);
        }
        for (DiscoveryBot bot : candidates) {
            if (!fed.contains(bot.botId())) {
                counts.merge(DiscoveryMetrics.modeOf(bot.real()), 1L, Long::sum);
            }
        }
        return counts;
    }
}
