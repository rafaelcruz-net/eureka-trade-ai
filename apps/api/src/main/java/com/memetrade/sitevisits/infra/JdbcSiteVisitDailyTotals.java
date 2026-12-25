package com.memetrade.sitevisits.infra;

import com.memetrade.shared.error.ApiException;
import com.memetrade.sitevisits.api.DailyCount;
import com.memetrade.sitevisits.api.SiteVisitDailyTotals;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** {@link SiteVisitDailyTotals} on {@code site_visit_day}. */
@Repository
@Transactional(propagation = Propagation.MANDATORY)
public class JdbcSiteVisitDailyTotals implements SiteVisitDailyTotals {

    private final JdbcClient jdbc;

    public JdbcSiteVisitDailyTotals(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<DailyCount> visits(LocalDate fromUtc, LocalDate toUtcInclusive) {
        if (fromUtc.isAfter(toUtcInclusive)) {
            throw ApiException.validation("from", "Must not be after the last day.");
        }
        return jdbc.sql("""
                        select day, visits from site_visit_day
                        where day between :from and :to and visits > 0
                        order by day
                        """)
                .param("from", fromUtc)
                .param("to", toUtcInclusive)
                .query((row, number) -> new DailyCount(row.getObject("day", LocalDate.class), row.getLong("visits")))
                .list();
    }
}
