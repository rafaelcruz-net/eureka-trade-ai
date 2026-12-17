package com.memetrade.pnl.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.pnl.application.PaperEquityQuery;
import com.memetrade.testsupport.AbstractPaperRealIT;
import com.memetrade.testsupport.CountingDataSourceConfig;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261216-web-canvas-fidelity U2, Step 9 (test after the layer; F2; BR2.5, BR2.6; NFR8.5, NFR8.7, NFR8.8, NFR8.12): the
 * route of the PAPER equity through the real filters (access token, terms, correlation), on the real PostgreSQL. The
 * amount is the exact decimal as text; an unknown keeps its reason and is never a zero; a userId or tenantId in the
 * query is ignored; a failed read answers 200 unknown and is counted; two statements whatever the number of accounts.
 */
@Import(CountingDataSourceConfig.class)
class PaperEquityControllerIT extends AbstractPaperRealIT {

    private static final String ROUTE = "/api/v1/pnl/paper/equity";

    @Test
    void theEquityIsTheExactSumAsOfTheOldestMarking() throws Exception {
        Person person = signIn(false, false);
        Instant now = clock.instant();
        account(person, "OPEN", "100.250000", now.minusSeconds(40));
        account(person, "CLOSING", "0.000001", now.minusSeconds(90));

        MockHttpServletResponse response = read(person, get(ROUTE));
        JsonNode body = body(response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeader("Cache-Control")).contains("no-store");
        assertThat(body.get("kind").asText()).isEqualTo("AT");
        assertThat(body.get("currency").asText()).isEqualTo("USD");
        assertThat(body.get("amount").asText()).isEqualTo("100.250001");
        assertThat(body.get("asOf").asText()).isEqualTo(now.minusSeconds(90).toString());
    }

    @Test
    void anUnpricedMarkingIsUnknownWithItsReasonAndNeverZero() throws Exception {
        Person person = signIn(false, false);
        account(person, "OPEN", null, clock.instant().minusSeconds(10));
        double before = unknown("PRICE_UNKNOWN");

        JsonNode body = body(read(person, get(ROUTE)));

        assertThat(body.get("kind").asText()).isEqualTo("UNKNOWN");
        assertThat(body.get("reason").asText()).isEqualTo("PRICE_UNKNOWN");
        assertThat(body.has("amount")).isFalse();
        assertThat(unknown("PRICE_UNKNOWN")).isEqualTo(before + 1);
    }

    @Test
    void aPersonWithoutAnAccountHasZeroWithoutAsOf() throws Exception {
        Person person = signIn(false, false);

        JsonNode body = body(read(person, get(ROUTE)));

        assertThat(body.get("kind").asText()).isEqualTo("AT");
        assertThat(body.get("amount").asText()).isEqualTo("0.000000");
        assertThat(body.has("asOf")).as("absent, never null").isFalse();
    }

    @Test
    void theEquityIsAlwaysThatOfThePersonOfTheTokenAndAUserIdInTheQueryIsIgnored() throws Exception {
        Person owner = signIn(false, false);
        Person intruder = signIn(false, false);
        account(owner, "OPEN", "777.000000", clock.instant().minusSeconds(30));

        JsonNode own = body(read(owner, get(ROUTE)));
        JsonNode theirs =
                body(read(intruder, get(ROUTE + "?userId=" + owner.userId() + "&tenantId=" + owner.tenantId())));

        assertThat(own.get("amount").asText()).isEqualTo("777.000000");
        assertThat(theirs.toString()).doesNotContain("777");
        assertThat(theirs.get("amount").asText()).isEqualTo("0.000000");
    }

    @Test
    void aPersonWithoutTheCurrentTermsIs403() throws Exception {
        Person stale = staleTermsPerson();

        MockHttpServletResponse response = read(stale, get(ROUTE));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(body(response).get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
    }

    @Test
    void aReadThatRunsOutOfTimeAnswers200UnknownAndIsCounted() throws Exception {
        Person person = signIn(false, false);
        account(person, "OPEN", "10.000000", clock.instant().minusSeconds(10));
        double before = unknown("READ_FAILED");

        MockHttpServletResponse response;
        try (Connection blocker = DriverManager.getConnection(jdbcUrl(), OWNER.user(), OWNER.password())) {
            blocker.setAutoCommit(false);
            try (Statement lock = blocker.createStatement()) {
                lock.execute("lock table equity_peak in access exclusive mode");
            }
            response = read(person, get(ROUTE));
            blocker.rollback();
        }

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body(response).get("kind").asText()).isEqualTo("UNKNOWN");
        assertThat(body(response).get("reason").asText()).isEqualTo("READ_FAILED");
        assertThat(unknown("READ_FAILED")).isEqualTo(before + 1);
    }

    /** NFR8.5: the open accounts and their markings, two statements whatever the number of accounts. */
    @Test
    void theEquityReadsTwoStatementsWithOneAndWithTwentyAccounts() throws Exception {
        Person one = signIn(false, false);
        Person twenty = signIn(false, false);
        account(one, "OPEN", "1.000000", clock.instant().minusSeconds(10));
        for (int index = 0; index < 20; index++) {
            account(twenty, "OPEN", "1.000000", clock.instant().minusSeconds(10));
        }

        long withOne = statementsOf(one);
        long withTwenty = statementsOf(twenty);

        assertThat(withOne).isEqualTo(2);
        assertThat(withTwenty).isEqualTo(2);
        assertThat(body(read(twenty, get(ROUTE))).get("amount").asText()).isEqualTo("20.000000");
    }

    private long statementsOf(Person person) throws Exception {
        CountingDataSourceConfig.LOG.clear();
        assertThat(read(person, get(ROUTE)).getStatus()).isEqualTo(200);
        return CountingDataSourceConfig.LOG.count("from paper_account")
                + CountingDataSourceConfig.LOG.count("from equity_peak");
    }

    private double unknown(String reason) {
        return meters.counter(PaperEquityQuery.UNKNOWN_COUNTER, "reason", reason)
                .count();
    }

    /** A PAPER account of the person in {@code status}, marked at {@code markedAt} ({@code null}: without a price). */
    private void account(Person person, String status, String equity, Instant markedAt) {
        UUID botId = UUID.randomUUID();
        jdbc.sql("""
                        insert into paper_account (bot_id, tenant_id, owner_user_id, mode, status, created_at)
                        values (:bot, :tenant, :user, 'PAPER', :status, :at)""")
                .param("bot", botId)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("status", status)
                .param("at", Timestamp.from(markedAt.minusSeconds(3_600)))
                .update();
        jdbc.sql("""
                        insert into equity_peak (bot_id, tenant_id, owner_user_id, mode, peak_equity, peak_at,
                          last_equity, last_equity_at)
                        values (:bot, :tenant, :user, 'PAPER', 1000, :at, :equity, :at)""")
                .param("bot", botId)
                .param("tenant", person.tenantId())
                .param("user", person.userId())
                .param("equity", equity == null ? null : new BigDecimal(equity))
                .param("at", Timestamp.from(markedAt))
                .update();
    }
}
