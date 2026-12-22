package com.memetrade.waitlist.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.waitlist.WaitlistTables;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 261221-site-comercial U1 (CD-1, PD-2; NFR1): with 10,000 requests over 100 days, the write, the list and the purge
 * use the indexes of the migration 0038 and never read the whole table.
 */
class WaitlistPlanIT extends AbstractPostgresIT {

    private static final Instant NOW = Instant.parse("2027-04-01T12:00:00Z");
    private static final String BY_INSTANT = "waitlist_request_requested_idx";

    @BeforeEach
    void tenThousandRequests() {
        WaitlistTables.clear();
        for (int day = 0; day < 100; day++) {
            WaitlistTables.insertMany(jdbc, "plan" + day, 100, NOW.minus(Duration.ofDays(day)));
        }
        connect(OWNER).sql("analyze waitlist_request").update();
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void theWriteTheListAndThePurgeUseTheirIndexes() {
        Timestamp expiredAt = Timestamp.from(NOW.minus(Duration.ofDays(90)));
        Map<String, Object> page =
                Map.of("expiredAt", expiredAt, "rows", 101, "at", Timestamp.from(NOW), "id", UUID.randomUUID());

        assertThat(plan(JdbcWaitlistRequests.FIRST_PAGE, page))
                .contains(BY_INSTANT)
                .doesNotContain("Seq Scan");
        assertThat(plan(JdbcWaitlistRequests.NEXT_PAGE, page))
                .contains(BY_INSTANT)
                .doesNotContain("Seq Scan");
        assertThat(plan(JdbcWaitlistStore.EXPIRED_BATCH, Map.of("expiredAt", expiredAt, "limit", 500)))
                .contains(BY_INSTANT)
                .doesNotContain("Seq Scan");
        assertThat(plan(
                        JdbcWaitlistStore.INSERT_OR_REPLACE_EXPIRED,
                        Map.of(
                                "id",
                                UUID.randomUUID(),
                                "email",
                                "plan@example.com",
                                "requestedAt",
                                Timestamp.from(NOW),
                                "expiredAt",
                                expiredAt)))
                .contains("Conflict Arbiter Indexes: waitlist_request_email_uq");
    }

    private String plan(String sql, Map<String, Object> parameters) {
        return String.join(
                "\n",
                jdbc.sql("explain " + sql)
                        .params(parameters)
                        .query(String.class)
                        .list());
    }
}
