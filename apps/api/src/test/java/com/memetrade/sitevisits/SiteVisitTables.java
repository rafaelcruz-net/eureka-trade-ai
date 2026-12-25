package com.memetrade.sitevisits;

import com.memetrade.testsupport.AbstractPostgresIT;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The rows of the count of visits, for the integration tests. */
public final class SiteVisitTables {

    private SiteVisitTables() {}

    /** Empties the table with the owner login: the application login can never delete a day. */
    public static void clear() {
        AbstractPostgresIT.connect(AbstractPostgresIT.OWNER)
                .sql("truncate site_visit_day")
                .update();
    }

    public static void insert(JdbcClient jdbc, LocalDate day, long visits) {
        jdbc.sql("insert into site_visit_day (day, visits) values (:day, :visits)")
                .param("day", day)
                .param("visits", visits)
                .update();
    }

    /** The total of a UTC day; 0 when the day has no row. */
    public static long total(JdbcClient jdbc, LocalDate day) {
        return jdbc.sql("select visits from site_visit_day where day = :day")
                .param("day", day)
                .query(Long.class)
                .optional()
                .orElse(0L);
    }
}
