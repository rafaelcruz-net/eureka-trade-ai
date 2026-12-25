package com.memetrade.administration.application;

import com.memetrade.administration.domain.WaitlistSummaryCalculator;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.Interval;
import com.memetrade.administration.domain.WaitlistSummaryCalculator.Summary;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.sitevisits.api.SiteVisitDailyTotals;
import com.memetrade.waitlist.api.WaitlistDailyTotals;
import java.time.Clock;
import java.time.Instant;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The summary of the commercial site for the administrator (261221-site-comercial U6; F3; BR4.2, BR4.3; PD-2, RD-2):
 * one read only transaction with two reads, the visits and the new requests of the 28 days, whatever the volume. The
 * clock is read once. When one of the totals cannot be read, or the transaction cannot be opened, the whole read is
 * {@code 503}: a zero never takes the place of a number that is not known.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistSummaryQuery {

    private static final Logger log = LoggerFactory.getLogger(WaitlistSummaryQuery.class);

    private final SiteVisitDailyTotals visits;
    private final WaitlistDailyTotals requests;
    private final TransactionTemplate readOnly;
    private final Clock clock;

    public WaitlistSummaryQuery(
            SiteVisitDailyTotals visits,
            WaitlistDailyTotals requests,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.visits = visits;
        this.requests = requests;
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
        this.clock = clock;
    }

    public Summary summary() {
        Instant now = clock.instant();
        Interval days = WaitlistSummaryCalculator.interval(now);
        try {
            return readOnly.execute(status -> WaitlistSummaryCalculator.summary(
                    visits.visits(days.from(), days.to()).stream()
                            .collect(Collectors.toMap(day -> day.day(), day -> day.count())),
                    requests.newRequests(days.from(), days.to()).stream()
                            .collect(Collectors.toMap(day -> day.day(), day -> (long) day.count())),
                    now));
        } catch (DataAccessException | TransactionException failure) {
            // Type only: the message may have SQL.
            log.error("Waitlist summary unavailable: {}", failure.getClass().getSimpleName());
            throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "Service temporarily unavailable.");
        }
    }
}
