package com.memetrade.pnl.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.testsupport.AbstractPaperRealIT;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261216-web-canvas-fidelity U3, Step 3 (test BEFORE the code: P&L of the financial core; C2; BR3.1, BR3.2, BR3.5;
 * NFR8.21, NFR8.25): the comparison with the previous period through {@code GET /api/v1/pnl} with {@code previousFrom}
 * and {@code previousTo}, on the real PostgreSQL with seeded hourly snapshots and the fixed clock
 * ({@code 2026-10-28T12:00Z}). Known results in exact decimal, the unknown with its reason and never a zero, the other
 * account never enters, and the window at the limit of the 31 days whose snapshot was purged is
 * {@code MISSING_SNAPSHOT}. Every test creates its own people and snapshots.
 */
class PaperPeriodComparisonIT extends AbstractPaperRealIT {

    @Test
    void bothWindowsOnWholeHoursAreKnownInExactDecimalAndTheNegativeKeepsItsSign() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        snapshot(person, now.minus(Duration.ofHours(30)), "1.000000");
        snapshot(person, now.minus(Duration.ofHours(26)), "100.000000");
        snapshot(person, now.minus(Duration.ofHours(24)), "130.250001");
        snapshot(person, now.minus(Duration.ofHours(2)), "150.000000");
        snapshot(person, now, "140.000000");

        JsonNode comparison = comparison(
                person,
                now.minus(Duration.ofHours(2)),
                now,
                now.minus(Duration.ofHours(26)),
                now.minus(Duration.ofHours(24)));

        assertThat(comparison.get("current").get("kind").asText()).isEqualTo("KNOWN");
        assertThat(comparison.get("current").get("amount").asText()).isEqualTo("-10.000000");
        assertThat(comparison.get("previous").get("kind").asText()).isEqualTo("KNOWN");
        assertThat(comparison.get("previous").get("amount").asText()).isEqualTo("30.250001");
    }

    @Test
    void endsOffTheWholeHourUseTheSnapshotOfTheHourBefore() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        snapshot(person, now.minus(Duration.ofHours(40)), "0.000000");
        snapshot(person, now.minus(Duration.ofHours(27)), "10.000000");
        snapshot(person, now.minus(Duration.ofHours(26)), "12.500000");
        snapshot(person, now.minus(Duration.ofHours(3)), "20.000000");
        snapshot(person, now.minus(Duration.ofHours(2)), "21.000000");

        JsonNode comparison = comparison(
                person,
                now.minus(Duration.ofMinutes(150)),
                now.minus(Duration.ofMinutes(75)),
                now.minus(Duration.ofMinutes(26 * 60 + 30)),
                now.minus(Duration.ofMinutes(25 * 60 + 15)));

        assertThat(comparison.get("current").get("amount").asText()).isEqualTo("1.000000");
        assertThat(comparison.get("previous").get("amount").asText()).isEqualTo("2.500000");
    }

    @Test
    void aMissingOrUnknownEndAndAStartBeforeHistoryAreUnknownWithTheReasonNeverZero() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        snapshot(person, now.minus(Duration.ofHours(24)), "5.000000");
        unknownSnapshot(person, now.minus(Duration.ofHours(2)));
        snapshot(person, now, "7.000000");

        JsonNode unknownEnd = comparison(
                person,
                now.minus(Duration.ofHours(2)),
                now,
                now.minus(Duration.ofHours(24)),
                now.minus(Duration.ofHours(23)));
        JsonNode beforeHistory = comparison(
                person,
                now.minus(Duration.ofHours(2)),
                now,
                now.minus(Duration.ofHours(48)),
                now.minus(Duration.ofHours(24)));

        assertThat(unknownEnd.get("current").get("kind").asText()).isEqualTo("UNKNOWN");
        assertThat(unknownEnd.get("current").get("reason").asText()).isEqualTo("UNKNOWN_SNAPSHOT");
        assertThat(unknownEnd.get("current").has("amount")).isFalse();
        assertThat(unknownEnd.get("previous").get("reason").asText()).isEqualTo("MISSING_SNAPSHOT");
        assertThat(beforeHistory.get("previous").get("reason").asText()).isEqualTo("BEFORE_HISTORY");
    }

    @Test
    void theSnapshotsOfAnotherAccountNeverEnterAndAUserIdInTheQueryIsRefused() throws Exception {
        Person person = signIn(false, false);
        Person other = signIn(false, false);
        Instant now = clock.instant();
        snapshot(other, now.minus(Duration.ofHours(26)), "777.000000");
        snapshot(other, now.minus(Duration.ofHours(24)), "888.000000");
        snapshot(other, now.minus(Duration.ofHours(2)), "999.000000");
        snapshot(other, now, "111.000000");

        MockHttpServletResponse response = read(
                person,
                get(route(
                        now.minus(Duration.ofHours(2)),
                        now,
                        now.minus(Duration.ofHours(26)),
                        now.minus(Duration.ofHours(24)))));
        MockHttpServletResponse withUser = read(
                person,
                get(route(
                                now.minus(Duration.ofHours(2)),
                                now,
                                now.minus(Duration.ofHours(26)),
                                now.minus(Duration.ofHours(24)))
                        + "&userId=" + other.userId()));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString())
                .doesNotContain("777")
                .doesNotContain("888")
                .doesNotContain("999");
        JsonNode comparison = body(response).get("comparison");
        assertThat(comparison.get("current").get("reason").asText()).isEqualTo("BEFORE_HISTORY");
        assertThat(comparison.get("previous").get("reason").asText()).isEqualTo("BEFORE_HISTORY");
        assertThat(withUser.getStatus()).isEqualTo(400);
        assertThat(body(withUser).get("code").asText()).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void theWindowAtTheLimitOfThe31DaysWithItsSnapshotPurgedIsMissingSnapshot() throws Exception {
        clock.set(Instant.parse("2026-10-28T12:30:00Z"));
        Person person = signIn(false, false);
        Instant now = clock.instant();
        Instant limit = now.minus(Duration.ofDays(31));
        // The snapshot of the hour of the limit (12:00, 31 days ago) was purged; the next ones remain.
        snapshot(person, Instant.parse("2026-09-27T13:00:00Z"), "3.000000");
        snapshot(person, Instant.parse("2026-09-27T14:00:00Z"), "4.000000");
        snapshot(person, Instant.parse("2026-10-28T10:00:00Z"), "8.000000");
        snapshot(person, Instant.parse("2026-10-28T12:00:00Z"), "9.000000");

        JsonNode comparison =
                comparison(person, Instant.parse("2026-10-28T10:00:00Z"), now, limit, limit.plus(Duration.ofHours(2)));

        assertThat(comparison.get("current").get("amount").asText()).isEqualTo("1.000000");
        assertThat(comparison.get("previous").get("kind").asText()).isEqualTo("UNKNOWN");
        assertThat(comparison.get("previous").get("reason").asText()).isEqualTo("MISSING_SNAPSHOT");
    }

    @Test
    void withoutThePreviousWindowTheAnswerHasNoComparison() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();

        MockHttpServletResponse response =
                read(person, get("/api/v1/pnl?from=" + now.minus(Duration.ofHours(2)) + "&to=" + now));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).has("comparison")).isFalse();
    }

    private JsonNode comparison(Person person, Instant from, Instant to, Instant previousFrom, Instant previousTo)
            throws Exception {
        MockHttpServletResponse response = read(person, get(route(from, to, previousFrom, previousTo)));
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        JsonNode body = body(response);
        assertThat(body.has("comparison")).as("comparison with both parameters").isTrue();
        return body.get("comparison");
    }

    private static String route(Instant from, Instant to, Instant previousFrom, Instant previousTo) {
        return "/api/v1/pnl?from=" + from + "&to=" + to + "&previousFrom=" + previousFrom + "&previousTo=" + previousTo;
    }

    private void snapshot(Person person, Instant hour, String amount) {
        jdbc.sql("""
                        insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason,
                          recorded_at)
                        values (:tenant, :user, :hour, 'PAPER', 'KNOWN', :amount, null, :hour)""")
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("hour", Timestamp.from(hour))
                .param("amount", new BigDecimal(amount))
                .update();
    }

    private void unknownSnapshot(Person person, Instant hour) {
        jdbc.sql("""
                        insert into pnl_snapshot (tenant_id, user_id, hour_start, mode, status, amount, unknown_reason,
                          recorded_at)
                        values (:tenant, :user, :hour, 'PAPER', 'UNKNOWN', null, 'PRICE_UNKNOWN', :hour)""")
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("hour", Timestamp.from(hour))
                .update();
    }
}
