package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.waitlist.api.DailyCount;
import com.memetrade.waitlist.api.WaitlistDailyTotals;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 261221-site-comercial U1, Step 8, written before the code (BR3.7; C5): the totals of new requests per UTC day. */
class WaitlistDailyTotalsIT extends AbstractPostgresIT {

    private static final LocalDate FIRST = LocalDate.parse("2027-03-01");

    @Autowired
    private WaitlistDailyTotals totals;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void threeDaysWithRequests() {
        WaitlistTables.clear();
        add(FIRST.plusDays(3), 9);
        add(FIRST, 4);
        add(FIRST.plusDays(1), 2);
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void theIntervalIncludesBothDaysInOrderAndSkipsADayWithoutRequests() {
        assertThat(read(FIRST, FIRST.plusDays(3)))
                .containsExactly(
                        new DailyCount(FIRST, 4),
                        new DailyCount(FIRST.plusDays(1), 2),
                        new DailyCount(FIRST.plusDays(3), 9));
        assertThat(read(FIRST.plusDays(1), FIRST.plusDays(1))).containsExactly(new DailyCount(FIRST.plusDays(1), 2));
        assertThat(read(FIRST.plusDays(2), FIRST.plusDays(2))).isEmpty();
    }

    @Test
    void aFirstDayAfterTheLastIsRefused() {
        assertThatThrownBy(() -> read(FIRST.plusDays(1), FIRST))
                .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(refused.code())
                        .isEqualTo(ErrorCode.VALIDATION_FAILED));
    }

    @Test
    void itIsRefusedWithoutATransactionOfTheCaller() {
        assertThatThrownBy(() -> totals.newRequests(FIRST, FIRST)).isInstanceOf(IllegalTransactionStateException.class);
    }

    private List<DailyCount> read(LocalDate from, LocalDate to) {
        return new TransactionTemplate(transactionManager).execute(status -> totals.newRequests(from, to));
    }

    private void add(LocalDate day, int count) {
        jdbc.sql("insert into waitlist_daily_total (day, new_requests) values (:day, :count)")
                .param("day", day)
                .param("count", count)
                .update();
    }
}
