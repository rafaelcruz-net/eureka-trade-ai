package com.memetrade.sitevisits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.sitevisits.api.DailyCount;
import com.memetrade.sitevisits.api.SiteVisitDailyTotals;
import com.memetrade.sitevisits.domain.SiteVisitService;
import com.memetrade.sitevisits.domain.SiteVisitStorageException;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.Concurrently;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 261221-site-comercial U6, Step 4 (BR1.1, BR1.6; SD-5, PD-1, RD-2; C10): the visits on PostgreSQL. */
class SiteVisitsStoreIT extends AbstractPostgresIT {

    private static final LocalDate DAY = LocalDate.parse("2027-01-10");

    @Autowired
    private SiteVisitService service;

    @Autowired
    private SiteVisitDailyTotals totals;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void emptyTableAtAKnownInstant() {
        SiteVisitTables.clear();
        clock.set(Instant.parse("2027-01-10T23:59:59Z"));
    }

    @AfterEach
    void leaveNothing() {
        SiteVisitTables.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void fiftySimultaneousVisitsOfANewDayAllCount() {
        Callable<Void> visit = () -> {
            service.count();
            return null;
        };

        List<Concurrently.Outcome<Void>> outcomes =
                Concurrently.run(IntStream.range(0, 50).mapToObj(n -> visit).toArray(Callable[]::new));

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(SiteVisitTables.total(jdbc, DAY)).isEqualTo(50);
    }

    @Test
    void theVisitAfterMidnightInUtcOpensTheNextDay() {
        service.count();
        clock.set(Instant.parse("2027-01-11T00:00:00Z"));
        service.count();
        service.count();

        assertThat(SiteVisitTables.total(jdbc, DAY)).isEqualTo(1);
        assertThat(SiteVisitTables.total(jdbc, DAY.plusDays(1))).isEqualTo(2);
    }

    /** RD-2: another transaction holds the row of the day; the visit is lost in about 2 s and the next one counts. */
    @Test
    void aRowHeldByAnotherTransactionFailsTheVisitInTime() throws Exception {
        service.count();
        try (Connection holder = DriverManager.getConnection(POSTGRES.getJdbcUrl(), OWNER.user(), OWNER.password());
                Statement command = holder.createStatement()) {
            holder.setAutoCommit(false);
            command.executeUpdate("update site_visit_day set visits = visits where day = date '2027-01-10'");
            long started = System.nanoTime();

            assertThatThrownBy(service::count)
                    .isInstanceOf(SiteVisitStorageException.class)
                    .hasNoCause();

            assertThat((System.nanoTime() - started) / 1_000_000).isLessThan(6_000);
            holder.rollback();
        }
        service.count();
        assertThat(SiteVisitTables.total(jdbc, DAY)).isEqualTo(2);
    }

    @Test
    void theTotalsAreReadByIntervalInOrderInsideTheTransactionOfTheCaller() {
        SiteVisitTables.insert(jdbc, DAY.plusDays(3), 5_000_000_000L);
        SiteVisitTables.insert(jdbc, DAY, 4);
        SiteVisitTables.insert(jdbc, DAY.plusDays(1), 2);

        assertThat(read(DAY, DAY.plusDays(3)))
                .containsExactly(
                        new DailyCount(DAY, 4),
                        new DailyCount(DAY.plusDays(1), 2),
                        new DailyCount(DAY.plusDays(3), 5_000_000_000L));
        assertThat(read(DAY.plusDays(1), DAY.plusDays(2))).containsExactly(new DailyCount(DAY.plusDays(1), 2));
        assertThatThrownBy(() -> read(DAY.plusDays(1), DAY))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.VALIDATION_FAILED));
        assertThatThrownBy(() -> totals.visits(DAY, DAY)).isInstanceOf(IllegalTransactionStateException.class);
    }

    private List<DailyCount> read(LocalDate from, LocalDate to) {
        return new TransactionTemplate(transactionManager).execute(status -> totals.visits(from, to));
    }
}
