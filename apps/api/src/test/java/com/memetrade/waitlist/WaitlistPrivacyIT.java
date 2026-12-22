package com.memetrade.waitlist;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.testsupport.AbstractPostgresIT;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261221-site-comercial U1, Step 12 (NFR3, BR2.7, SD-5): after every result of the route, the e-mail, the address of the
 * caller and the body are in no log, metric, audit event or error.
 */
@TestPropertySource(properties = "memetrade.waitlist.enabled=true")
class WaitlistPrivacyIT extends AbstractPostgresIT {

    private static final String ADDRESS = "203.0.113.177";
    private static final String PERSON = "privacy-probe-8213";
    private static final String EMAIL = PERSON + "@example.com";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MeterRegistry registry;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final List<String> errors = new ArrayList<>();

    @BeforeEach
    void listen() {
        WaitlistTables.clear();
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void stopListening() {
        root.detachAppender(logs);
        WaitlistTables.clear();
    }

    @Test
    void nothingThatIdentifiesThePersonLeavesTheTable() throws Exception {
        long auditedBefore = auditEvents();
        expect(202, WaitlistCalls.email(EMAIL));
        expect(202, WaitlistCalls.email(EMAIL));
        expect(400, new WaitlistCalls().body("{\"" + EMAIL + "\":1}"));
        expect(400, new WaitlistCalls().body("{\"email\":\"" + PERSON + " @example.com\"}"));
        expect(400, WaitlistCalls.email(EMAIL).key(EMAIL));
        expect(429, WaitlistCalls.email(EMAIL));
        clock.advance(java.time.Duration.ofMinutes(1));
        expect(403, new WaitlistCalls().body("{\"mode\":\"" + PERSON + "\",\"email\":\"" + EMAIL + "\"}"));
        expect(400, new WaitlistCalls().body("{\"email\":\"" + EMAIL + "\"" + " ".repeat(1100) + "}"));
        connect(OWNER)
                .sql("alter table waitlist_daily_total rename to waitlist_daily_total_away")
                .update();
        try {
            expect(503, WaitlistCalls.email("new-" + EMAIL));
        } finally {
            connect(OWNER)
                    .sql("alter table waitlist_daily_total_away rename to waitlist_daily_total")
                    .update();
        }

        assertThat(errors).hasSize(7);
        errors.forEach(this::assertAnonymous);
        for (ILoggingEvent event : List.copyOf(logs.list)) {
            assertAnonymous(event.getFormattedMessage()
                    + event.getMDCPropertyMap()
                    + (event.getThrowableProxy() == null
                            ? ""
                            : ThrowableProxyUtil.asString(event.getThrowableProxy())));
        }
        registry.getMeters().forEach(meter -> assertAnonymous(meter.getId().toString()));
        List<String> audited = jdbc.sql("select payload::text from audit_outbox order by created_at desc limit 20")
                .query(String.class)
                .list();
        assertThat(auditEvents()).as("the refusal of the mode guard").isGreaterThan(auditedBefore);
        audited.forEach(this::assertAnonymous);

        // One line per counted call, with its level; the accepted ones do not tell the new from the repeated.
        List<ILoggingEvent> lines = logs.list.stream()
                .filter(event -> event.getLoggerName().endsWith("WaitlistGateFilter"))
                .toList();
        assertThat(lines).hasSize(9);
        assertThat(lines.get(0).getFormattedMessage().replaceAll("durationMs=\\d+", ""))
                .isEqualTo(lines.get(1).getFormattedMessage().replaceAll("durationMs=\\d+", ""))
                .contains("route=/api/v1/waitlist/requests", "outcome=accepted");
        assertThat(lines.get(5).getLevel()).isEqualTo(Level.WARN);
        assertThat(lines.get(8).getLevel()).isEqualTo(Level.ERROR);
        assertThat(lines.get(8).getFormattedMessage()).contains("outcome=failure", "sqlState=42P01");
    }

    private void expect(int status, WaitlistCalls call) throws Exception {
        MockHttpServletResponse response = call.from(ADDRESS).send(mvc);
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(status);
        assertAnonymous(response.getHeaderNames().stream()
                .map(name -> name + response.getHeaders(name))
                .toList()
                .toString());
        if (status != 202) {
            errors.add(response.getContentAsString());
        }
    }

    private long auditEvents() {
        return jdbc.sql("select count(*) from audit_outbox").query(Long.class).single();
    }

    private void assertAnonymous(String text) {
        assertThat(text).doesNotContain(PERSON, ADDRESS);
    }
}
