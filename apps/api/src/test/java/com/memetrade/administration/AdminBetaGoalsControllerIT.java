package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockingDetails;

import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.testsupport.AbstractU5AdminIT;
import com.memetrade.testsupport.AdminSessions.AdminSession;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Step 9 of 261201-bot-delete-discovery U5 (BR1.1, BR4.1, BR4.5; NFR3.9, NFR3.10, NFR4.6; security-design.md SD-5,
 * performance-design.md PD-2): the route of the goals of the beta. The read covers every guest of the database, so the
 * guests of this class log in first ({@link #early}, one day before the oldest guest any suite has written so far,
 * never a fixed date that another suite may precede in the full run): the window starts with them and the cases look
 * for their own short identifiers. The {@link JdbcClient} is spied to count the statements of one request.
 */
class AdminBetaGoalsControllerIT extends AbstractU5AdminIT {

    private static final Instant LATEST_EARLY = Instant.parse("2025-06-01T00:00:00Z");

    @MockitoSpyBean
    private JdbcClient statements;

    private AdminSession session;

    private Instant early;

    @BeforeEach
    void administrator() {
        session = sessionOf(newAdministrator());
        Instant oldestGuest = statements
                .sql("select min(created_at) from app_user where role = 'BETA_USER'")
                .query(java.sql.Timestamp.class)
                .list()
                .stream()
                .filter(java.util.Objects::nonNull)
                .map(java.sql.Timestamp::toInstant)
                .findFirst()
                .orElse(LATEST_EARLY);
        early = (oldestGuest.isBefore(LATEST_EARLY) ? oldestGuest : LATEST_EARLY).minus(Duration.ofDays(1));
    }

    @Test
    void aGuestIsRefusedWith403() throws Exception {
        Guest guest = newGuest();
        UUID correlation = UUID.randomUUID();

        MockHttpServletResponse refused = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(GOALS)
                                .header("Authorization", guest.bearer())
                                .header("X-Correlation-Id", correlation.toString()))
                .andReturn()
                .getResponse();

        assertThat(refused.getStatus()).isEqualTo(403);
        assertThat(body(refused).get("code").asText()).isEqualTo("FORBIDDEN_ROLE");
        assertThat(events(correlation, AuditActions.REQUEST_FORBIDDEN)).isEqualTo(1);
        assertThat(refused.getContentAsString()).doesNotContain("discoveryShare");
    }

    /** BR4.5, SD-5: only the 8 first characters of each account; never a wallet. */
    @Test
    void theAnswerHasNoWalletAddress() throws Exception {
        List<String> wallets = new ArrayList<>();
        List<String> refs = new ArrayList<>();
        for (int index = 0; index < 3; index++) {
            var guest = rows.guest(early.plusSeconds(index));
            rows.createdBot(guest, "PAPER", "DISCOVERY", early.plusSeconds(60 + index));
            wallets.add(guest.wallet());
            refs.add(guest.tenantId().toString().substring(0, 8));
        }

        MockHttpServletResponse response = getRoute(GOALS, session.bearer());

        assertThat(response.getStatus()).isEqualTo(200);
        String text = response.getContentAsString();
        assertThat(wallets).allSatisfy(wallet -> assertThat(text).doesNotContain(wallet));
        JsonNode body = body(response);
        assertThat(body.get("guests").findValuesAsText("accountRef")).containsAll(refs);
        assertThat(body.get("note").asText()).isEqualTo("DELETED_BOTS_COUNT_ERASED_DRAFTS_DO_NOT");
        assertThat(body.get("discoveryShare").get("threshold").asText()).isEqualTo("0.5");
        assertThat(body.get("guests").get(0).has("tenantId")).isFalse();
    }

    /** NFR4.6: the same number of statements with 5 and with 20 guests in the window. */
    @Test
    void theNumberOfStatementsDoesNotGrowWithTheGuests() throws Exception {
        seed(5, 0);
        statementsOfOneRequest();
        int withFive = statementsOfOneRequest();
        seed(15, 100);
        int withTwenty = statementsOfOneRequest();

        assertThat(withFive).isPositive().isEqualTo(withTwenty);
    }

    @Test
    void anAnonymizedAccountIsLeftOut() throws Exception {
        var active = rows.guest(early.plusSeconds(500));
        var anonymized = rows.account("BETA_USER", "ANONYMIZED", early.plusSeconds(501));

        JsonNode body = body(getRoute(GOALS, session.bearer()));

        List<String> refs = body.get("guests").findValuesAsText("accountRef");
        assertThat(refs)
                .contains(active.tenantId().toString().substring(0, 8))
                .doesNotContain(anonymized.tenantId().toString().substring(0, 8));
    }

    private void seed(int guests, int offset) {
        for (int index = 0; index < guests; index++) {
            var guest = rows.guest(early.plusSeconds(offset + index));
            rows.createdBot(
                    guest,
                    "PAPER",
                    "DISCOVERY",
                    early.plus(Duration.ofMinutes(2)).plusSeconds(index));
            rows.createdBot(
                    guest, "REAL", "TOKENS", early.plus(Duration.ofMinutes(3)).plusSeconds(index));
        }
    }

    private int statementsOfOneRequest() throws Exception {
        long before = sqlCalls();
        assertThat(getRoute(GOALS, session.bearer()).getStatus()).isEqualTo(200);
        return (int) (sqlCalls() - before);
    }

    private long sqlCalls() {
        return mockingDetails(statements).getInvocations().stream()
                .filter(invocation -> invocation.getMethod().getName().equals("sql"))
                .count();
    }
}
