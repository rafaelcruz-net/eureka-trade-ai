package com.memetrade.waitlist.infra;

import com.memetrade.shared.error.ApiException;
import com.memetrade.waitlist.api.DailyCount;
import com.memetrade.waitlist.api.WaitlistDailyTotals;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@link WaitlistDailyTotals} on {@code waitlist_daily_total}. */
@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class JdbcWaitlistDailyTotals implements WaitlistDailyTotals {

    private final JdbcClient jdbc;

    public JdbcWaitlistDailyTotals(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<DailyCount> newRequests(LocalDate fromUtc, LocalDate toUtcInclusive) {
        if (fromUtc.isAfter(toUtcInclusive)) {
            throw ApiException.validation("from", "Must not be after the last day.");
        }
        return jdbc.sql("""
                        select day, new_requests from waitlist_daily_total
                        where day between :from and :to and new_requests > 0
                        order by day
                        """)
                .param("from", fromUtc)
                .param("to", toUtcInclusive)
                .query((row, number) ->
                        new DailyCount(row.getObject("day", LocalDate.class), row.getInt("new_requests")))
                .list();
    }
}
