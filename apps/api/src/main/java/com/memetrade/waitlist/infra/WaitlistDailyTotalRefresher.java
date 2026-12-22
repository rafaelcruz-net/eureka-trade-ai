package com.memetrade.waitlist.infra;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.waitlist.api.DailyCount;
import com.memetrade.waitlist.api.WaitlistDailyTotals;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * {@code waitlist_new_requests_today} (OD-2): the new requests of the current UTC day, read every 5 minutes, only in the
 * API process. Reading the metric never touches the database. A day without a row is zero; when the read fails the
 * metric has no value (NaN) instead of repeating an old number.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistDailyTotalRefresher {

    private static final Logger log = LoggerFactory.getLogger(WaitlistDailyTotalRefresher.class);

    private final WaitlistDailyTotals totals;
    private final TransactionTemplate transactions;
    private final Clock clock;
    private volatile double today = Double.NaN;

    public WaitlistDailyTotalRefresher(
            WaitlistDailyTotals totals,
            PlatformTransactionManager transactionManager,
            MeterRegistry registry,
            Clock clock) {
        this.totals = totals;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setReadOnly(true);
        this.transactions.setTimeout(JdbcWaitlistStore.TIMEOUT_SECONDS);
        this.clock = clock;
        Gauge.builder("waitlist_new_requests_today", this, refresher -> refresher.today)
                .description("New requests for an invite of the current UTC day")
                .register(registry);
    }

    @Scheduled(initialDelayString = "PT10S", fixedDelayString = "PT5M")
    public void refresh() {
        LocalDate day = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        try {
            Integer count = transactions.execute(status -> totals.newRequests(day, day).stream()
                    .mapToInt(DailyCount::count)
                    .sum());
            today = count == null ? 0 : count;
        } catch (RuntimeException failure) {
            today = Double.NaN;
            log.warn(
                    "The total of the day of the waitlist could not be read: {}",
                    failure.getClass().getSimpleName());
        }
    }
}
