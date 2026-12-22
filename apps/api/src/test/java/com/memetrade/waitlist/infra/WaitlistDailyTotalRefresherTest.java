package com.memetrade.waitlist.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.waitlist.api.DailyCount;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

/** 261221-site-comercial U1, Step 15 (OD-2): the new requests of the UTC day as a metric. */
class WaitlistDailyTotalRefresherTest {

    private static final LocalDate DAY = LocalDate.parse("2027-01-10");

    private final MutableClock clock = new MutableClock();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final List<LocalDate> asked = new ArrayList<>();
    private List<DailyCount> rows = List.of();
    private boolean broken;
    private final WaitlistDailyTotalRefresher refresher = new WaitlistDailyTotalRefresher(
            (from, to) -> {
                asked.add(from);
                asked.add(to);
                if (broken) {
                    throw new IllegalStateException("the database is away");
                }
                return rows;
            },
            new NoTransactions(),
            registry,
            clock);

    @Test
    void itHasNoValueBeforeTheFirstRead() {
        assertThat(gauge()).isNaN();
    }

    @Test
    void itReadsOnlyTheCurrentUtcDay() {
        clock.set(Instant.parse("2027-01-10T23:59:59Z"));
        rows = List.of(new DailyCount(DAY, 7));

        refresher.refresh();

        assertThat(asked).containsExactly(DAY, DAY);
        assertThat(gauge()).isEqualTo(7);
    }

    @Test
    void aDayWithoutARowIsZeroAndAFailedReadHasNoValue() {
        refresher.refresh();
        assertThat(gauge()).isZero();

        broken = true;
        refresher.refresh();
        assertThat(gauge()).isNaN();

        broken = false;
        refresher.refresh();
        assertThat(gauge()).isZero();
    }

    @Test
    void itRunsEveryFiveMinutesOnlyInTheApi() throws Exception {
        Scheduled schedule =
                WaitlistDailyTotalRefresher.class.getMethod("refresh").getAnnotation(Scheduled.class);

        assertThat(schedule.fixedDelayString()).isEqualTo("PT5M");
        assertThat(WaitlistDailyTotalRefresher.class
                        .getAnnotation(ProcessRole.class)
                        .value())
                .isEqualTo(ProcessRole.Kind.API);
    }

    private double gauge() {
        return registry.get("waitlist_new_requests_today").gauge().value();
    }

    private static final class NoTransactions implements PlatformTransactionManager {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // Nothing to commit: the totals of this test are in memory.
        }

        @Override
        public void rollback(TransactionStatus status) {
            // Nothing to undo: the totals of this test are in memory.
        }
    }
}
