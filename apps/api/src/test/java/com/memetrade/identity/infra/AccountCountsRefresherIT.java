package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.SyntheticIds;
import com.memetrade.testsupport.TestAccounts;
import com.memetrade.testsupport.TestStandings;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 261229-cadastro-usuario U4, Step 15 (BR7.3, NFR10.3): the gauge of the accounts without a registration, on
 * PostgreSQL. The other tests share the database, so the numbers are compared with the ones of before.
 */
class AccountCountsRefresherIT extends AbstractPostgresIT {

    @Autowired
    private RegistrationProperties registration;

    @Autowired
    private MeterRegistry published;

    private final MeterRegistry meters = new SimpleMeterRegistry();

    @AfterEach
    void noBlocks() {
        TestStandings.noBlocks(jdbc);
    }

    @Test
    void onlyTheGuestsInUseWithoutARegistrationAreCounted() {
        AccountCountsRefresher refresher = new AccountCountsRefresher(jdbc, registration, meters);
        refresher.refresh();
        long pending = gauge(meters, "pending");
        long refused = gauge(meters, "refused");
        long blocked = gauge(meters, "blocked");

        TestStandings.makePending(jdbc, guest().userId());
        TestAccounts.Seeded marked = guest();
        TestStandings.makeRefused(jdbc, marked.tenantId(), marked.userId());
        guest();
        TestAccounts.Seeded outOfUse = guest();
        TestStandings.makePending(jdbc, outOfUse.userId());
        TestAccounts.setUserStatus(jdbc, outOfUse.userId(), "DISABLED");
        TestAccounts.Seeded administrator = guest();
        TestStandings.makePending(jdbc, administrator.userId());
        jdbc.sql("update app_user set role = 'ADMIN' where user_id = :user")
                .param("user", administrator.userId())
                .update();
        // U7 (BR6.3): blocked, whatever else is stored, and only once.
        for (int i = 0; i < 3; i++) {
            TestAccounts.Seeded stopped = guest();
            if (i == 1) {
                TestStandings.makePending(jdbc, stopped.userId());
            } else if (i == 2) {
                TestStandings.makeRefused(jdbc, stopped.tenantId(), stopped.userId());
            }
            TestStandings.block(jdbc, stopped.tenantId(), stopped.userId());
        }
        TestAccounts.Seeded blockedOutOfUse = guest();
        TestStandings.block(jdbc, blockedOutOfUse.tenantId(), blockedOutOfUse.userId());
        TestAccounts.setUserStatus(jdbc, blockedOutOfUse.userId(), "DISABLED");
        refresher.refresh();

        assertThat(gauge(meters, "blocked")).isEqualTo(blocked + 3);
        assertThat(gauge(published, "blocked")).isNotNegative();
        assertThat(gauge(meters, "pending")).isEqualTo(pending + 1);
        assertThat(gauge(meters, "refused")).isEqualTo(refused + 1);
        // The application publishes the two numbers from the start.
        assertThat(gauge(published, "pending")).isNotNegative();
        assertThat(gauge(published, "refused")).isNotNegative();
    }

    @Test
    void aFailureKeepsTheLastNumbersAndTheLogNamesOnlyTheClassOfTheError() {
        TestStandings.makePending(jdbc, guest().userId());
        JdbcClient failing = spy(jdbc);
        AccountCountsRefresher refresher = new AccountCountsRefresher(failing, registration, meters);
        refresher.refresh();
        long pending = gauge(meters, "pending");
        assertThat(pending).isPositive();
        JdbcClient.StatementSpec broken = mock(JdbcClient.StatementSpec.class);
        doReturn(broken).when(failing).sql(anyString());
        doThrow(new DataAccessResourceFailureException("synthetic detail"))
                .when(broken)
                .query(org.mockito.ArgumentMatchers.<org.springframework.jdbc.core.RowMapper<Object>>any());

        List<String> lines = logged(refresher::refresh);

        assertThat(gauge(meters, "pending")).isEqualTo(pending);
        assertThat(lines)
                .singleElement()
                .asString()
                .contains("DataAccessResourceFailureException")
                .doesNotContain("synthetic detail");
    }

    @Test
    void withTheRegistrationOffOnlyTheBlockedOnesAreCounted() {
        TestStandings.makePending(jdbc, guest().userId());
        TestAccounts.Seeded stopped = guest();
        TestStandings.block(jdbc, stopped.tenantId(), stopped.userId());
        AccountCountsRefresher refresher = new AccountCountsRefresher(
                jdbc, new RegistrationProperties(false, null, null, null, null, null), meters);

        refresher.onReady();
        assertThat(gauge(meters, "blocked")).isPositive();
        TestStandings.noBlocks(jdbc);
        refresher.everyMinute();

        assertThat(gauge(meters, "pending")).isZero();
        assertThat(gauge(meters, "refused")).isZero();
        assertThat(gauge(meters, "blocked")).isZero();
    }

    private TestAccounts.Seeded guest() {
        return TestAccounts.betaUser(jdbc, SyntheticIds.mint());
    }

    private static long gauge(MeterRegistry registry, String state) {
        return (long)
                registry.get("memetrade.accounts").tag("state", state).gauge().value();
    }

    private static List<String> logged(Runnable work) {
        Logger logger = (Logger) LoggerFactory.getLogger(AccountCountsRefresher.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            work.run();
        } finally {
            logger.detachAppender(appender);
        }
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }
}
