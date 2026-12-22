package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.Concurrently;
import com.memetrade.waitlist.domain.EmailAddress;
import com.memetrade.waitlist.domain.WaitlistService;
import com.memetrade.waitlist.domain.WaitlistStorageException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261221-site-comercial U1, Step 4, written before the code (BR1.3 to BR1.6, BR1.8; NFR3.5, NFR3.6, NFR8.4; PD-1): the
 * request on PostgreSQL. One request per e-mail, one more in the total of the UTC day only for a new one, both or
 * nothing, and the e-mail in no other table.
 */
class WaitlistStoreIT extends AbstractPostgresIT {

    /** 23:30 in the UTC day, so a day of another zone would be the next one. */
    private static final Instant NOW = Instant.parse("2027-01-10T23:30:00Z");

    private static final LocalDate DAY = LocalDate.parse("2027-01-10");

    @Autowired
    private WaitlistService service;

    @BeforeEach
    void emptyListAtAKnownInstant() {
        WaitlistTables.clear();
        clock.set(NOW);
    }

    @AfterEach
    void leaveNothing() {
        WaitlistTables.clear();
    }

    @Test
    void aNewEmailCreatesOneRequestAndAddsOneToTheUtcDay() {
        request("new@example.com");

        assertThat(jdbc.sql("select email from waitlist_request")
                        .query(String.class)
                        .list())
                .containsExactly("new@example.com");
        assertThat(requestedAt("new@example.com")).isEqualTo(NOW);
        assertThat(WaitlistTables.total(jdbc, DAY)).isEqualTo(1);
    }

    @Test
    void aRepeatedEmailChangesNothingAndAddsNothing() {
        request("again@example.com");
        UUID first = requestId("again@example.com");
        clock.advance(Duration.ofDays(1));

        request("again@example.com");

        assertThat(requestId("again@example.com")).isEqualTo(first);
        assertThat(requestedAt("again@example.com")).isEqualTo(NOW);
        assertThat(WaitlistTables.total(jdbc, DAY)).isEqualTo(1);
        assertThat(WaitlistTables.total(jdbc, DAY.plusDays(1))).isZero();
    }

    @Test
    @SuppressWarnings("unchecked")
    void simultaneousSendsOfOneEmailCreateOneRequestAndAddOne() {
        Callable<Void> send = () -> {
            request("race@example.com");
            return null;
        };

        List<Concurrently.Outcome<Void>> outcomes = Concurrently.run(send, send, send, send, send, send, send, send);

        assertThat(outcomes).noneMatch(Concurrently.Outcome::failed);
        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(1);
        assertThat(WaitlistTables.total(jdbc, DAY)).isEqualTo(1);
    }

    @Test
    void aRequestOfExactlyNinetyDaysIsReplacedAndCountsAsNew() {
        UUID old = WaitlistTables.insert(jdbc, "back@example.com", NOW.minus(Duration.ofDays(90)));

        request("back@example.com");

        assertThat(WaitlistTables.requests(jdbc)).isEqualTo(1);
        assertThat(requestId("back@example.com")).isNotEqualTo(old);
        assertThat(requestedAt("back@example.com")).isEqualTo(NOW);
        assertThat(WaitlistTables.total(jdbc, DAY)).isEqualTo(1);
    }

    @Test
    void aRequestOneMinuteBelowNinetyDaysIsStillTheSame() {
        Instant almost = NOW.minus(Duration.ofDays(90)).plus(Duration.ofMinutes(1));
        UUID old = WaitlistTables.insert(jdbc, "almost@example.com", almost);

        request("almost@example.com");

        assertThat(requestId("almost@example.com")).isEqualTo(old);
        assertThat(requestedAt("almost@example.com")).isEqualTo(almost);
        assertThat(WaitlistTables.total(jdbc, DAY)).isZero();
    }

    /** The total of the day is at the largest integer, so adding one fails in the database (22003). */
    @Test
    void aFailureOfTheTotalUndoesTheRequestAndTellsNothingOfThePerson() {
        jdbc.sql("insert into waitlist_daily_total (day, new_requests) values (:day, 2147483647)")
                .param("day", DAY)
                .update();

        Throwable failure = catchThrowable(() -> request("lost@example.com"));

        assertThat(failure).isInstanceOf(WaitlistStorageException.class).hasNoCause();
        assertThat(failure.getMessage()).doesNotContain("lost").doesNotContain("waitlist_");
        assertThat(((WaitlistStorageException) failure).sqlState()).isEqualTo("22003");
        assertThat(WaitlistTables.requests(jdbc)).isZero();
    }

    @Test
    void theEmailIsInNoOtherTable() {
        request("only.here@example.com");

        List<String> tables = jdbc.sql("""
                        select quote_ident(schemaname) || '.' || quote_ident(tablename) from pg_tables
                        where schemaname not in ('pg_catalog', 'information_schema') order by 1
                        """).query(String.class).list();
        List<String> holding = tables.stream()
                .filter(table -> connect(SUPERUSER)
                                .sql("select count(*) from " + table + " t where t::text ilike '%only.here@%'")
                                .query(Long.class)
                                .single()
                        > 0)
                .toList();

        assertThat(tables).hasSizeGreaterThan(50);
        assertThat(holding).containsExactly("public.waitlist_request");
    }

    @Test
    void whoAlreadyLeftTheListMayAskAgain() {
        request("returns@example.com");
        UUID first = requestId("returns@example.com");
        jdbc.sql("delete from waitlist_request where request_id = :id")
                .param("id", first)
                .update();

        request("returns@example.com");

        assertThat(requestId("returns@example.com")).isNotEqualTo(first);
        assertThat(WaitlistTables.total(jdbc, DAY)).isEqualTo(2);
    }

    private void request(String email) {
        service.request(EmailAddress.parse(email).orElseThrow());
    }

    private UUID requestId(String email) {
        return jdbc.sql("select request_id from waitlist_request where email = :email")
                .param("email", email)
                .query(UUID.class)
                .single();
    }

    private Instant requestedAt(String email) {
        return jdbc.sql("select requested_at from waitlist_request where email = :email")
                .param("email", email)
                .query((rs, row) -> rs.getTimestamp(1).toInstant())
                .single();
    }
}
