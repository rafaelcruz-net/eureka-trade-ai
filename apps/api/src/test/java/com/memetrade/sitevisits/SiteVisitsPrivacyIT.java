package com.memetrade.sitevisits;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.MutableClock;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261221-site-comercial U6, Step 5 (NFR3, BR1.2, SD-4, OD-2): after every result of the route, the address, the browser
 * header, the key and the body of the caller are in no table, answer, log, metric or audit event.
 */
@TestPropertySource(properties = "memetrade.waitlist.enabled=true")
class SiteVisitsPrivacyIT extends AbstractPostgresIT {

    private static final String ADDRESS = "203.0.113.188";
    private static final String PROBE = "visitprobe7351";
    private static final String KEY = UUID.randomUUID().toString();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MeterRegistry registry;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final List<String> answers = new ArrayList<>();
    private long auditedBefore;

    /** One call for each of the seven results, all with the same address, browser and key. */
    @BeforeEach
    void everyResultOnce() throws Exception {
        SiteVisitTables.clear();
        auditedBefore = auditEvents();
        logs.start();
        root.addAppender(logs);
        expect(204, call());
        expect(204, call().browser(PROBE + " Googlebot/2.1"));
        expect(400, call().body(PROBE));
        expect(403, call().path(VisitCalls.ROUTE + "?mode=" + PROBE));
        expect(400, call().key(PROBE));
        connect(OWNER)
                .sql("alter table site_visit_day rename to site_visit_day_away")
                .update();
        try {
            expect(503, call());
        } finally {
            connect(OWNER)
                    .sql("alter table site_visit_day_away rename to site_visit_day")
                    .update();
        }
        for (int attempt = 7; attempt <= 60; attempt++) {
            call().browser(VisitCalls.ROBOT).send(mvc);
        }
        expect(429, call());
        root.detachAppender(logs);
    }

    @AfterEach
    void leaveNothing() {
        root.detachAppender(logs);
        SiteVisitTables.clear();
    }

    @Test
    void theTableHasOnlyTheDayAndTheNumberAndNoOtherTableHasTheCaller() {
        assertThat(jdbc.sql("select row_to_json(t)::text from site_visit_day t")
                        .query(String.class)
                        .list())
                .containsExactly("{\"day\":\"" + LocalDate.ofInstant(MutableClock.DEFAULT_START, ZoneOffset.UTC)
                        + "\",\"visits\":1}");

        List<String> tables = jdbc.sql("""
                        select quote_ident(schemaname) || '.' || quote_ident(tablename) from pg_tables
                        where schemaname not in ('pg_catalog', 'information_schema') order by 1
                        """).query(String.class).list();
        assertThat(tables).hasSizeGreaterThan(50);
        assertThat(tables)
                .filteredOn(table -> connect(SUPERUSER)
                                .sql("select count(*) from " + table + " t where t::text ilike any (array[" + "'%"
                                        + PROBE + "%', '%" + ADDRESS + "%', '%" + KEY + "%'])")
                                .query(Long.class)
                                .single()
                        > 0)
                .isEmpty();
    }

    @Test
    void noAnswerRepeatsWhatTheCallerSentNorSetsACookie() {
        assertThat(answers).hasSize(7);
        answers.forEach(this::assertAnonymous);
        assertThat(answers).noneMatch(answer -> answer.contains("Set-Cookie") || answer.contains("site_visit_day"));
    }

    @Test
    void theLogHasOneLineForEachCallWithOnlyTheRouteTheResultAndTheDuration() {
        for (ILoggingEvent event : List.copyOf(logs.list)) {
            assertAnonymous(event.getFormattedMessage()
                    + event.getMDCPropertyMap()
                    + (event.getThrowableProxy() == null
                            ? ""
                            : ThrowableProxyUtil.asString(event.getThrowableProxy())));
        }
        List<ILoggingEvent> lines = logs.list.stream()
                .filter(event -> event.getLoggerName().endsWith("VisitGateFilter"))
                .toList();
        assertThat(lines).hasSize(61);
        assertThat(lines.subList(0, 6))
                .extracting(line -> line.getFormattedMessage().replaceAll("durationMs=\\d+", "durationMs="))
                .containsExactly(
                        "Site visit: route=/api/v1/site/visits, outcome=counted, durationMs=",
                        "Site visit: route=/api/v1/site/visits, outcome=robot, durationMs=",
                        "Site visit: route=/api/v1/site/visits, outcome=body, durationMs=",
                        "Site visit: route=/api/v1/site/visits, outcome=mode, durationMs=",
                        "Site visit: route=/api/v1/site/visits, outcome=key, durationMs=",
                        "Site visit: route=/api/v1/site/visits, outcome=failure, durationMs=, sqlState=42P01");
        assertThat(lines.subList(0, 5)).extracting(ILoggingEvent::getLevel).containsOnly(Level.INFO);
        assertThat(lines.get(5).getLevel()).isEqualTo(Level.ERROR);
        assertThat(lines.getLast().getLevel()).isEqualTo(Level.WARN);
        assertThat(lines.getLast().getFormattedMessage()).contains("outcome=ip_limit");
        assertThat(lines)
                .allSatisfy(line -> assertThat(line.getMDCPropertyMap()).isNotEmpty());
    }

    @Test
    void noMetricHasTheCallerAndNoResultWritesAnAuditEvent() {
        registry.getMeters().forEach(meter -> assertAnonymous(meter.getId().toString()));
        assertThat(registry.find("site_visits_total").counters())
                .allSatisfy(counter -> assertThat(counter.getId().getTags())
                        .extracting(io.micrometer.core.instrument.Tag::getKey)
                        .contains("outcome")
                        .doesNotContain("ip", "origin", "user_agent", "key"));
        assertThat(auditEvents()).isEqualTo(auditedBefore);
    }

    private static VisitCalls call() {
        return new VisitCalls().from(ADDRESS).browser(PROBE).key(KEY);
    }

    private void expect(int status, VisitCalls call) throws Exception {
        MockHttpServletResponse response = call.send(mvc);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        answers.add(response.getHeaderNames().stream()
                        .map(name -> name + response.getHeaders(name))
                        .toList()
                + response.getContentAsString());
    }

    private long auditEvents() {
        return jdbc.sql("select count(*) from audit_outbox").query(Long.class).single();
    }

    private void assertAnonymous(String text) {
        assertThat(text).doesNotContain(PROBE, ADDRESS, KEY);
    }
}
