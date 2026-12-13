package com.memetrade.pnl.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.pnl.PnlViewsRows;
import com.memetrade.pnl.domain.PnlSnapshot;
import com.memetrade.pnl.domain.SeriesValue;
import com.memetrade.pnl.infra.JdbcPnlSnapshotStore;
import com.memetrade.testsupport.AbstractPaperRealIT;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261211-canvas-charts U1, Step 10 (C1; BR2.1, BR2.2, BR2.5, BR2.7, BR2.8; NFR4.1, NFR4.2, NFR4.4; US1.1, US1.4): the
 * route of the series of the P&L PAPER through the real filters (access token, terms, correlation), on the real
 * PostgreSQL. The clock is fixed at 2026-10-28T12:00Z, so the last closed hour is 11:00.
 */
@Tag("u1-pnl-chart")
class PnlHistoryControllerIT extends AbstractPaperRealIT {

    private static final String ROUTE = "/api/v1/pnl/paper/history";
    private static final Instant LAST_CLOSED = Instant.parse("2026-10-28T11:00:00Z");

    @Autowired
    private JdbcPnlSnapshotStore store;

    @Autowired
    private PnlHistoryRateLimiter limiter;

    @BeforeEach
    void clearTheLimiter() {
        limiter.clear();
    }

    @Test
    void theThreePeriodsAnswerTheirBucketsInUtcWithoutAnySnapshot() throws Exception {
        Person person = signIn(true, true);

        JsonNode oneDay = ok(person, ROUTE + "?period=1D");
        JsonNode sevenDays = ok(person, ROUTE + "?period=7D");
        JsonNode thirtyDays = ok(person, ROUTE + "?period=30D");

        assertThat(oneDay.get("period").asText()).isEqualTo("1D");
        assertThat(oneDay.get("bucket").asText()).isEqualTo("PT1H");
        assertThat(oneDay.get("currency").asText()).isEqualTo("USD");
        assertThat(oneDay.get("points")).hasSize(24);
        assertThat(oneDay.get("points").get(23).get("at").asText()).isEqualTo(LAST_CLOSED.toString());
        assertThat(sevenDays.get("points")).hasSize(168);
        assertThat(thirtyDays.get("bucket").asText()).isEqualTo("PT4H");
        assertThat(thirtyDays.get("points")).hasSize(180);
        assertThat(thirtyDays.get("points").get(179).get("at").asText()).isEqualTo("2026-10-28T08:00:00Z");
        assertThat(oneDay.has("firstSnapshotAt")).as("absent, never null").isFalse();
        assertThat(oneDay.get("hasPaperBot").asBoolean()).isFalse();
        assertThat(oneDay.get("points").get(0).get("value").get("status").asText())
                .isEqualTo("UNKNOWN");
        assertThat(oneDay.get("points").get(0).get("value").get("reason").asText())
                .isEqualTo("BEFORE_HISTORY");
    }

    @Test
    void theAmountIsTheExactDecimalOfTheSnapshotAndTheGapsKeepTheirReasons() throws Exception {
        Person person = signIn(true, true);
        new PnlViewsRows(jdbc).paperBot(person.tenantId(), person.userId(), "Simulado", PnlViewsRows.STRATEGY);
        Instant first = LAST_CLOSED.minus(Duration.ofHours(3));
        write(person, first, new SeriesValue.Known(new BigDecimal("-0.500000")));
        write(
                person,
                first.plus(Duration.ofHours(1)),
                new SeriesValue.Unknown(SeriesValue.UnknownReason.PRICE_UNKNOWN));
        write(person, LAST_CLOSED, new SeriesValue.Known(new BigDecimal("12.345678")));

        MockHttpServletResponse response = read(person, get(ROUTE + "?period=1D"));
        JsonNode points = body(response).get("points");

        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        assertThat(body(response).get("firstSnapshotAt").asText()).isEqualTo(first.toString());
        assertThat(body(response).get("hasPaperBot").asBoolean()).isTrue();
        assertThat(points.get(23).get("value").get("status").asText()).isEqualTo("KNOWN");
        assertThat(points.get(23).get("value").get("value").asText())
                .as("exact decimal as text")
                .isEqualTo("12.345678");
        assertThat(points.get(20).get("value").get("value").asText()).isEqualTo("-0.500000");
        assertThat(points.get(21).get("value").get("reason").asText()).isEqualTo("PRICE_UNKNOWN");
        assertThat(points.get(22).get("value").get("reason").asText()).isEqualTo("NOT_RECORDED");
        assertThat(points.get(19).get("value").get("reason").asText()).isEqualTo("BEFORE_HISTORY");
    }

    @Test
    void anAbsentRepeatedOrNotExactPeriodIsA400WithoutEchoingTheValue() throws Exception {
        Person person = signIn(true, true);

        for (String query : List.of("", "?period=1d", "?period=2D", "?period=30D&period=1D", "?period=%3Cb%3E7D")) {
            MockHttpServletResponse response = read(person, get(ROUTE + query));
            assertThat(response.getStatus()).as(query).isEqualTo(400);
            JsonNode problem = body(response);
            assertThat(problem.get("code").asText()).isEqualTo("VALIDATION_FAILED");
            assertThat(problem.get("fields").get(0).get("field").asText()).isEqualTo("period");
            // The random correlationId may hold any hex pair (such as "1d"), so it is left out of the check.
            ((ObjectNode) problem).remove("correlationId");
            assertThat(problem.toString())
                    .doesNotContain("1d")
                    .doesNotContain("2D")
                    .doesNotContain("<b>");
        }
    }

    @Test
    void aPersonWithoutTheCurrentTermsIs403() throws Exception {
        Person stale = staleTermsPerson();

        MockHttpServletResponse response = read(stale, get(ROUTE + "?period=1D"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(body(response).get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
    }

    @Test
    void theThirtyFirstReadOfAMinuteIs429WithRetryAfterBeforeAnyValidation() throws Exception {
        Person person = signIn(true, true);
        for (int i = 0; i < 30; i++) {
            assertThat(read(person, get(ROUTE + "?period=1D")).getStatus()).isEqualTo(200);
        }

        MockHttpServletResponse limited = read(person, get(ROUTE + "?period=1D"));
        MockHttpServletResponse limitedInvalid = read(person, get(ROUTE + "?period=nope"));

        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(body(limited).get("code").asText()).isEqualTo("RATE_LIMITED");
        assertThat(Long.parseLong(limited.getHeader("Retry-After"))).isPositive();
        assertThat(limitedInvalid.getStatus())
                .as("the limiter comes before the validation")
                .isEqualTo(429);
        Person other = signIn(true, true);
        assertThat(read(other, get(ROUTE + "?period=1D")).getStatus())
                .as("per person")
                .isEqualTo(200);
        clock.advance(Duration.ofSeconds(61));
        assertThat(read(person, get(ROUTE + "?period=1D")).getStatus()).isEqualTo(200);
    }

    @Test
    void theSeriesIsAlwaysThatOfThePersonOfTheTokenAndAUserIdInTheQueryIsIgnored() throws Exception {
        Person owner = signIn(true, true);
        Person intruder = signIn(true, true);
        write(owner, LAST_CLOSED, new SeriesValue.Known(new BigDecimal("777.000000")));

        JsonNode own = ok(owner, ROUTE + "?period=1D");
        JsonNode theirs = ok(intruder, ROUTE + "?period=1D&userId=" + owner.userId() + "&tenantId=" + owner.tenantId());

        assertThat(own.get("points").get(23).get("value").get("value").asText()).isEqualTo("777.000000");
        assertThat(theirs.toString()).doesNotContain("777.000000");
        assertThat(theirs.has("firstSnapshotAt")).isFalse();
        assertThat(theirs.get("points").get(23).get("value").get("reason").asText())
                .isEqualTo("BEFORE_HISTORY");
    }

    @Test
    void theReadsAreCountedByPeriodAndOutcomeWithoutAnyAccount() throws Exception {
        Person person = signIn(true, true);
        double before = meters.counter(PnlHistoryController.READS, "period", "7D", "outcome", "ok")
                .count();
        double invalidBefore = meters.counter(PnlHistoryController.READS, "period", "none", "outcome", "invalid")
                .count();

        ok(person, ROUTE + "?period=7D");
        read(person, get(ROUTE + "?period=8D"));

        assertThat(meters.counter(PnlHistoryController.READS, "period", "7D", "outcome", "ok")
                        .count())
                .isEqualTo(before + 1);
        assertThat(meters.counter(PnlHistoryController.READS, "period", "none", "outcome", "invalid")
                        .count())
                .isEqualTo(invalidBefore + 1);
        assertThat(meters.find(PnlHistoryController.READS).meters())
                .allSatisfy(meter -> assertThat(meter.getId().getTags())
                        .extracting(io.micrometer.core.instrument.Tag::getKey)
                        .containsExactlyInAnyOrder("period", "outcome"));
    }

    private void write(Person person, Instant hour, SeriesValue value) {
        store.write(new PnlSnapshot(person.tenantId(), person.userId(), hour, value, hour.plus(Duration.ofMinutes(5))));
    }

    private JsonNode ok(Person person, String route) throws Exception {
        MockHttpServletResponse response = read(person, get(route));
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return body(response);
    }
}
