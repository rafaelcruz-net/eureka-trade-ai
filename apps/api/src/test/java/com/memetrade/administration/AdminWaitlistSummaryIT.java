package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockingDetails;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.sitevisits.SiteVisitTables;
import com.memetrade.testsupport.AbstractU8IT;
import com.memetrade.waitlist.WaitlistTables;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;

/**
 * 261221-site-comercial U6, Step 6 (C4; BR4.1 to BR4.3; SD-6, PD-2, RD-2): the summary of the site for the
 * administrator, over HTTP and the database.
 */
class AdminWaitlistSummaryIT extends AbstractU8IT {

    private static final String SUMMARY = "/api/v1/admin/waitlist/summary";
    private static final Instant NOW = Instant.parse("2027-02-28T23:30:00Z");
    private static final LocalDate TODAY = LocalDate.parse("2027-02-28");

    @MockitoSpyBean
    private JdbcClient statements;

    @MockitoSpyBean
    private PlatformTransactionManager transactions;

    private String administrator;

    @BeforeEach
    void emptyTotals() throws Exception {
        clearTotals();
        clock.set(NOW);
        administrator = sessionOf(newAdministrator()).bearer();
    }

    @AfterEach
    void clearTotals() {
        SiteVisitTables.clear();
        WaitlistTables.clear();
    }

    /** Registered negative test of the route. */
    @Test
    void aGuestTokenIsRefusedWith403AndOneRequestForbiddenEvent() throws Exception {
        UUID correlation = UUID.randomUUID();

        MockHttpServletResponse refused = call(get(SUMMARY)
                .header("Authorization", newGuest().bearer())
                .header("X-Correlation-Id", correlation.toString()));

        assertThat(refused.getStatus()).isEqualTo(403);
        assertThat(code(refused)).isEqualTo("FORBIDDEN_ROLE");
        assertThat(refused.getContentAsString()).doesNotContain("periods", "visits");
        assertThat(jdbc.sql("""
                                select count(*) from audit_outbox
                                where payload->>'correlationId' = :c and payload->>'action' = :a
                                """)
                        .param("c", correlation.toString())
                        .param("a", AuditActions.REQUEST_FORBIDDEN)
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    @Test
    void withoutATokenItIs401WithoutData() throws Exception {
        MockHttpServletResponse refused = call(get(SUMMARY));

        assertThat(refused.getStatus()).isEqualTo(401);
        assertThat(code(refused)).isEqualTo("UNAUTHENTICATED");
        assertThat(refused.getContentAsString()).doesNotContain("periods", "visits");
    }

    @Test
    void thePeriodsAreWholeUtcDaysWithTodayAndTheAnswerIsNotCached() throws Exception {
        visits(TODAY, 10);
        visits(TODAY.minusDays(6), 20);
        visits(TODAY.minusDays(7), 40);
        visits(TODAY.minusDays(27), 80);
        visits(TODAY.minusDays(28), 5_000);
        requests(TODAY, 12);
        requests(TODAY.minusDays(7), 3);
        requests(TODAY.minusDays(28), 700);

        MockHttpServletResponse response = summary();

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(json.readTree(response.getContentAsString())).isEqualTo(json.readTree("""
                        {"asOf":"2027-02-28T23:30:00Z","periods":[
                          {"period":"TODAY","visits":10,"requests":12,"conversion":"1.2000"},
                          {"period":"LAST_7_DAYS","visits":30,"requests":12,"conversion":"0.4000"},
                          {"period":"LAST_28_DAYS","visits":150,"requests":15,"conversion":"0.1000"}]}
                        """));
    }

    /** SD-6: the general rule of the API omits a null field; here the conversion always leaves. */
    @Test
    void withoutVisitsTheConversionIsAPresentNull() throws Exception {
        requests(TODAY, 2);

        MockHttpServletResponse response = summary();

        assertThat(response.getStatus()).isEqualTo(200);
        JsonNode periods = json.readTree(response.getContentAsString()).get("periods");
        assertThat(periods).hasSize(3).allSatisfy(period -> {
            assertThat(period.has("conversion")).isTrue();
            assertThat(period.get("conversion").isNull()).isTrue();
            assertThat(period.get("visits").asLong()).isZero();
            assertThat(period.get("requests").asLong()).isEqualTo(2);
        });
    }

    /** FR5.5: a request that left the list stays in the total of its day. */
    @Test
    void aDeletedRequestStillCounts() throws Exception {
        visits(TODAY, 4);
        requests(TODAY, 1);
        WaitlistTables.insert(jdbc, "gone@example.com", NOW);
        jdbc.sql("delete from waitlist_request").update();

        JsonNode today =
                json.readTree(summary().getContentAsString()).get("periods").get(0);

        assertThat(today.get("requests").asLong()).isEqualTo(1);
        assertThat(today.get("conversion").asText()).isEqualTo("0.2500");
    }

    /** RD-2, BR4.2: one unreadable total fails the whole read; a zero never takes its place. */
    @Test
    void anUnreadableTotalIs503() throws Exception {
        for (String table : List.of("site_visit_day", "waitlist_daily_total")) {
            connect(OWNER)
                    .sql("alter table " + table + " rename to " + table + "_away")
                    .update();
            MockHttpServletResponse failed;
            try {
                failed = summary();
            } finally {
                connect(OWNER)
                        .sql("alter table " + table + "_away rename to " + table)
                        .update();
            }
            assertUnavailable(failed, table);
        }
    }

    /** RD-2: with the database down, opening the transaction fails, which would be 500 without the translation. */
    @Test
    void aTransactionThatCannotBeOpenedIs503() throws Exception {
        doThrow(new CannotCreateTransactionException("no connection"))
                .when(transactions)
                .getTransaction(org.mockito.ArgumentMatchers.argThat(
                        definition -> definition != null && openedByTheSummary(definition)));

        assertUnavailable(summary(), "no connection");
    }

    /** PD-2, NFR2: two reads, whatever the volume, and the 28 full days in less than 1 s. */
    @Test
    void twoReadsAnswerThe28DaysInLessThanOneSecond() throws Exception {
        for (int day = 0; day < 28; day++) {
            visits(TODAY.minusDays(day), 100_000);
            requests(TODAY.minusDays(day), 5_000);
        }
        summary();
        long before = readsOfTheTotals();
        long started = System.nanoTime();

        MockHttpServletResponse response = summary();

        long elapsed = Duration.ofNanos(System.nanoTime() - started).toMillis();
        assertThat(readsOfTheTotals() - before).isEqualTo(2);
        assertThat(elapsed).isLessThan(1_000);
        JsonNode all =
                json.readTree(response.getContentAsString()).get("periods").get(2);
        assertThat(all.get("visits").asLong()).isEqualTo(2_800_000);
        assertThat(all.get("requests").asLong()).isEqualTo(140_000);
        assertThat(all.get("conversion").asText()).isEqualTo("0.0500");
    }

    private void assertUnavailable(MockHttpServletResponse failed, String detail) throws Exception {
        assertThat(failed.getStatus()).as(detail).isEqualTo(503);
        assertThat(code(failed)).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(failed.getContentAsString()).doesNotContain(detail, "periods");
    }

    /** Only the summary opens a transaction from its own class; the session of the administrator opens others. */
    private static boolean openedByTheSummary(TransactionDefinition definition) {
        return StackWalker.getInstance()
                .walk(frames -> frames.anyMatch(
                        frame -> frame.getClassName().endsWith("administration.application.WaitlistSummaryQuery")));
    }

    private long readsOfTheTotals() {
        return mockingDetails(statements).getInvocations().stream()
                .filter(call -> call.getMethod().getName().equals("sql"))
                .map(call -> call.getArgument(0, String.class))
                .filter(sql -> sql.contains("from site_visit_day") || sql.contains("from waitlist_daily_total"))
                .count();
    }

    private MockHttpServletResponse summary() throws Exception {
        return call(get(SUMMARY).header("Authorization", administrator));
    }

    private MockHttpServletResponse call(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse();
    }

    private String code(MockHttpServletResponse response) throws Exception {
        return json.readTree(response.getContentAsString()).get("code").asText();
    }

    private void visits(LocalDate day, long count) {
        SiteVisitTables.insert(jdbc, day, count);
    }

    private void requests(LocalDate day, int count) {
        jdbc.sql("insert into waitlist_daily_total (day, new_requests) values (:day, :count)")
                .param("day", day)
                .param("count", count)
                .update();
    }
}
