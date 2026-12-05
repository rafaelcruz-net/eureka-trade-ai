package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.memetrade.administration.application.DefaultFilterAdministration;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.discovery.infra.JdbcDefaultFilterRepository;
import com.memetrade.marketdata.infra.coingecko.CoinGeckoConfig;
import com.memetrade.shared.web.CorrelationId;
import com.memetrade.testsupport.AbstractU5AdminIT;
import com.memetrade.testsupport.AdminSessions.AdminSession;
import com.memetrade.testsupport.U5AdminRows;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 20 of 261201-bot-delete-discovery U5, Build and Test loop-back 1 (NFR3.11, NFR5.3, NFR5.5;
 * observability-design.md OB-2): the log lines of the U5 captured by a Logback {@link ListAppender} on the loggers of
 * {@code administration} and {@code discovery}.
 *
 * <ul>
 *   <li>a created version writes one INFO line with the version, the base version, {@code loosened} and the id of the
 *       administrator;
 *   <li>a refusal writes one INFO line with its code and without the body;
 *   <li>no line of the U5 carries the wallet address of the accounts this test seeded, the session token, the
 *       {@code Authorization} header nor the name of the CoinGecko key;
 *   <li>the {@code correlationId} of the body of every error (422, 409 and 403) is the one of the request and the one in
 *       the MDC of the refusal line.
 * </ul>
 *
 * Every assertion is about the requests of this test (their correlation ids, their own accounts and wallets), never
 * about the rows of other suites in the shared database nor a fixed date, so the result does not depend on the order of
 * execution.
 */
class AdminDiscoveryLogsIT extends AbstractU5AdminIT {

    private static final String CREATED = "Default filter version created:";
    private static final String REFUSED = "Default filter version refused:";

    private final Logger administration = (Logger) LoggerFactory.getLogger("com.memetrade.administration");
    private final Logger discovery = (Logger) LoggerFactory.getLogger("com.memetrade.discovery");
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private Level administrationLevel;
    private Level discoveryLevel;

    private AdminSession session;
    private UUID administratorId;

    @BeforeEach
    void captureLogs() {
        administrationLevel = administration.getLevel();
        discoveryLevel = discovery.getLevel();
        administration.setLevel(Level.INFO);
        discovery.setLevel(Level.INFO);
        appender.start();
        administration.addAppender(appender);
        discovery.addAppender(appender);
        var administrator = newAdministrator();
        administratorId = administrator.userId();
        session = sessionOf(administrator);
    }

    @AfterEach
    void releaseLogs() {
        administration.detachAppender(appender);
        discovery.detachAppender(appender);
        appender.stop();
        administration.setLevel(administrationLevel);
        discovery.setLevel(discoveryLevel);
    }

    /** NFR5.3: one INFO line per created version, with version, base, loosened and the administrator id. */
    @Test
    void aCreatedVersionWritesOneInfoLineWithVersionBaseLoosenedAndTheAdministrator() throws Exception {
        UUID tightening = UUID.randomUUID();
        assertThat(postVersion(session.bearer(), tighter(1), UUID.randomUUID(), tightening)
                        .getStatus())
                .isEqualTo(201);

        AffectedBots count = usage.countUsingDefaultFilter();
        UUID loosening = UUID.randomUUID();
        assertThat(postVersion(session.bearer(), confirmed(looser(2), count), UUID.randomUUID(), loosening)
                        .getStatus())
                .isEqualTo(201);

        ILoggingEvent tightened = single(tightening, CREATED);
        assertThat(tightened.getLevel()).isEqualTo(Level.INFO);
        assertThat(tightened.getLoggerName()).isEqualTo(JdbcDefaultFilterRepository.class.getName());
        assertThat(tightened.getFormattedMessage())
                .isEqualTo("Default filter version created: version=2, baseVersion=1, loosened=false, actor="
                        + administratorId);

        ILoggingEvent loosened = single(loosening, CREATED);
        assertThat(loosened.getLevel()).isEqualTo(Level.INFO);
        assertThat(loosened.getFormattedMessage())
                .isEqualTo("Default filter version created: version=3, baseVersion=2, loosened=true, actor="
                        + administratorId);
    }

    /** NFR5.3: a refusal writes one INFO line with its code and none of the values of the body. */
    @Test
    void aRefusalWritesOneInfoLineWithItsCodeAndWithoutTheBody() throws Exception {
        UUID belowMinimum = UUID.randomUUID();
        MockHttpServletResponse refused = postVersion(
                session.bearer(), versionBody(1, "61234", "123456", "10", "91", "61"), UUID.randomUUID(), belowMinimum);
        assertThat(refused.getStatus()).isEqualTo(422);
        assertThat(body(refused).get("code").asText()).isEqualTo("FILTER_BELOW_MINIMUM");

        UUID countChanged = UUID.randomUUID();
        MockHttpServletResponse changed = postVersion(session.bearer(), looser(1), UUID.randomUUID(), countChanged);
        assertThat(changed.getStatus()).isEqualTo(409);
        assertThat(body(changed).get("code").asText()).isEqualTo("AFFECTED_COUNT_CHANGED");

        ILoggingEvent below = single(belowMinimum, REFUSED);
        assertThat(below.getLevel()).isEqualTo(Level.INFO);
        assertThat(below.getLoggerName()).isEqualTo(DefaultFilterAdministration.class.getName());
        assertThat(below.getFormattedMessage())
                .isEqualTo("Default filter version refused: code=FILTER_BELOW_MINIMUM, baseVersion=1,"
                        + " currentVersion=1");
        for (String fromTheBody : List.of("61234", "123456", "LIQUIDITY", "rules", "91")) {
            assertThat(below.getFormattedMessage()).doesNotContain(fromTheBody);
        }

        ILoggingEvent count = single(countChanged, REFUSED);
        assertThat(count.getLevel()).isEqualTo(Level.INFO);
        assertThat(count.getFormattedMessage())
                .isEqualTo("Default filter version refused: code=AFFECTED_COUNT_CHANGED, baseVersion=1,"
                        + " currentVersion=1");
        assertThat(versionCount()).isEqualTo(1);
    }

    /** NFR3.11: no captured line carries a seeded wallet, a session token, the Authorization header or the key name. */
    @Test
    void noLineOfTheU5CarriesAWalletASessionTokenTheAuthorizationHeaderOrTheCoinGeckoKey() throws Exception {
        U5AdminRows.Guest seeded = rows.guest(Instant.now().minusSeconds(3_600));
        rows.bot(seeded, "PAPER", "DISCOVERY", "STOPPED", Instant.now().minusSeconds(3_000));
        Guest guest = newGuest();

        // created, FILTER_UNCHANGED, AFFECTED_COUNT_CHANGED, created after the confirmation, and a guest's 403
        assertThat(postVersion(session.bearer(), tighter(1)).getStatus()).isEqualTo(201);
        assertThat(postVersion(session.bearer(), tighter(2)).getStatus()).isEqualTo(422);
        assertThat(postVersion(session.bearer(), looser(2)).getStatus()).isEqualTo(409);
        assertThat(postVersion(session.bearer(), confirmed(looser(2), usage.countUsingDefaultFilter()))
                        .getStatus())
                .isEqualTo(201);
        assertThat(postVersion(guest.bearer(), tighter(3)).getStatus()).isEqualTo(403);
        assertThat(getRoute(VERSIONS, session.bearer()).getStatus()).isEqualTo(200);
        assertThat(getRoute(AFFECTED, session.bearer()).getStatus()).isEqualTo(200);
        assertThat(getRoute(GOALS, session.bearer()).getStatus()).isEqualTo(200);

        List<String> lines =
                appender.list.stream().map(AdminDiscoveryLogsIT::text).toList();
        assertThat(lines)
                .as("the requests of this test wrote U5 lines")
                .anyMatch(line -> line.startsWith(CREATED))
                .anyMatch(line -> line.startsWith(REFUSED));

        List<String> forbidden = new ArrayList<>();
        forbidden.add(walletOf(administratorId));
        forbidden.add(walletOf(guest.principal().userId()));
        forbidden.add(seeded.wallet());
        forbidden.add(rawToken(session.bearer()));
        forbidden.add(rawToken(guest.bearer()));
        for (String line : lines) {
            for (String secret : forbidden) {
                assertThat(line).as("a U5 log line").doesNotContain(secret);
            }
            String lower = line.toLowerCase(Locale.ROOT);
            assertThat(lower).doesNotContain("authorization").doesNotContain("bearer ");
            assertThat(lower)
                    .doesNotContain(CoinGeckoConfig.API_KEY_VARIABLE.toLowerCase(Locale.ROOT))
                    .doesNotContain("x-cg-pro-api-key")
                    .doesNotContain("x-cg-demo-api-key");
        }
    }

    /** NFR5.5: the correlation id of each error body is the request's and the one in the MDC of the refusal line. */
    @Test
    void theCorrelationIdOfEachErrorIsTheOneOfTheRequestAndOfTheRefusalLine() throws Exception {
        UUID unchanged = UUID.randomUUID();
        MockHttpServletResponse invalid = postVersion(
                session.bearer(), versionBody(1, "50000", "100000", "200", "60", "69"), UUID.randomUUID(), unchanged);
        assertThat(invalid.getStatus()).isEqualTo(422);
        assertThat(body(invalid).get("code").asText()).isEqualTo("FILTER_UNCHANGED");
        sameCorrelation(invalid, unchanged);
        assertThat(single(unchanged, REFUSED).getFormattedMessage()).contains("code=FILTER_UNCHANGED");

        UUID conflict = UUID.randomUUID();
        MockHttpServletResponse stale = postVersion(
                session.bearer(), versionBody(2, "70000", "130000", "260", "95", "55"), UUID.randomUUID(), conflict);
        assertThat(stale.getStatus()).isEqualTo(409);
        assertThat(body(stale).get("code").asText()).isEqualTo("FILTER_VERSION_CONFLICT");
        sameCorrelation(stale, conflict);
        assertThat(single(conflict, REFUSED).getFormattedMessage()).contains("code=FILTER_VERSION_CONFLICT");

        UUID countChanged = UUID.randomUUID();
        MockHttpServletResponse changed = postVersion(session.bearer(), looser(1), UUID.randomUUID(), countChanged);
        assertThat(changed.getStatus()).isEqualTo(409);
        assertThat(body(changed).get("code").asText()).isEqualTo("AFFECTED_COUNT_CHANGED");
        sameCorrelation(changed, countChanged);
        assertThat(single(countChanged, REFUSED).getFormattedMessage()).contains("code=AFFECTED_COUNT_CHANGED");

        // 403: refused before the controller (AdminRouteFilter); its trail is the REQUEST_FORBIDDEN audit event.
        Guest guest = newGuest();
        UUID forbiddenCall = UUID.randomUUID();
        MockHttpServletResponse forbidden = mvc.perform(post(VERSIONS)
                        .header("Authorization", guest.bearer())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .header(CorrelationId.HEADER, forbiddenCall.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(tighter(1))))
                .andReturn()
                .getResponse();
        assertThat(forbidden.getStatus()).isEqualTo(403);
        assertThat(body(forbidden).get("code").asText()).isEqualTo("FORBIDDEN_ROLE");
        sameCorrelation(forbidden, forbiddenCall);
        assertThat(events(forbiddenCall, AuditActions.REQUEST_FORBIDDEN)).isEqualTo(1);
        assertThat(eventsOf(forbiddenCall))
                .as("a 403 never reaches the refusal of a version")
                .isEmpty();

        assertThat(versionCount()).isEqualTo(1);
    }

    private void sameCorrelation(MockHttpServletResponse response, UUID request) throws Exception {
        JsonNode problem = body(response);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(problem.get("correlationId").asText()).isEqualTo(request.toString());
        assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo(request.toString());
    }

    /** The single captured line of one request (its correlation id in the MDC) that starts with {@code prefix}. */
    private ILoggingEvent single(UUID correlationId, String prefix) {
        List<ILoggingEvent> found = eventsOf(correlationId).stream()
                .filter(event -> event.getFormattedMessage().startsWith(prefix))
                .toList();
        assertThat(found).as(prefix + " of " + correlationId).hasSize(1);
        return found.get(0);
    }

    private List<ILoggingEvent> eventsOf(UUID correlationId) {
        return appender.list.stream()
                .filter(event -> correlationId
                        .toString()
                        .equals(event.getMDCPropertyMap().get(CorrelationId.MDC_KEY)))
                .toList();
    }

    /** Everything a line can show: the message, its MDC values and the messages of its exception chain. */
    private static String text(ILoggingEvent event) {
        StringBuilder text = new StringBuilder(event.getFormattedMessage());
        event.getMDCPropertyMap().values().forEach(value -> text.append(' ').append(value));
        for (IThrowableProxy cause = event.getThrowableProxy(); cause != null; cause = cause.getCause()) {
            text.append(' ').append(cause.getClassName()).append(' ').append(cause.getMessage());
        }
        return text.toString();
    }

    private String walletOf(UUID userId) {
        String address = jdbc.sql("select address from wallet where user_id = :u")
                .param("u", userId)
                .query(String.class)
                .single();
        assertThat(address).isNotBlank();
        return address;
    }

    private static String rawToken(String bearer) {
        assertThat(bearer).startsWith("Bearer ");
        String token = bearer.substring("Bearer ".length());
        assertThat(token).isNotBlank();
        return token;
    }
}
