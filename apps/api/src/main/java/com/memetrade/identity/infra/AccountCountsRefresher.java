package com.memetrade.identity.infra;

import com.memetrade.shared.config.ProcessRole;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The gauge {@code memetrade_accounts} (261229-cadastro-usuario U4, BR7.3, NFR10.3, OD-1): how many accounts of guests
 * in use still have no registration, how many of them were refused and how many are blocked (U7, BR6.3), who do not count
 * in the other two. One aggregate query when the api is ready and
 * every minute, in each instance; it returns no row of a person. With the registration off only the
 * blocked ones are asked for and the other two are zero. When the query fails the last numbers stay and the log has the class of the error only.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class AccountCountsRefresher {

    static final String METRIC = "memetrade.accounts";

    private static final Logger LOG = LoggerFactory.getLogger(AccountCountsRefresher.class);

    private static final String COUNT = """
            select count(*) filter (where b.user_id is null and r.user_id is null and f.user_id is null) as pending,
                   count(*) filter (where b.user_id is null and r.user_id is null and f.user_id is not null) as refused,
                   count(b.user_id) as blocked
            from app_user u
            left join registration_refusal f on f.user_id = u.user_id and f.tenant_id = u.tenant_id
            left join user_registration r on r.user_id = u.user_id and r.tenant_id = u.tenant_id
            left join account_block b on b.user_id = u.user_id and b.tenant_id = u.tenant_id
            where u.role = 'BETA_USER' and u.status = 'ACTIVE'
            """;

    private static final String COUNT_BLOCKED = """
            select 0 as pending, 0 as refused, count(*) as blocked
            from account_block b
            join app_user u on u.user_id = b.user_id and u.tenant_id = b.tenant_id
            where u.role = 'BETA_USER' and u.status = 'ACTIVE'
            """;

    private record Counts(long pending, long refused, long blocked) {}

    private final JdbcClient jdbc;
    private final RegistrationProperties registration;
    private volatile Counts counts = new Counts(0, 0, 0);

    public AccountCountsRefresher(JdbcClient jdbc, RegistrationProperties registration, MeterRegistry registry) {
        this.jdbc = jdbc;
        this.registration = registration;
        Gauge.builder(METRIC, this, refresher -> refresher.counts.pending())
                .description("Accounts of guests in use, by standing")
                .tag("state", "pending")
                .register(registry);
        Gauge.builder(METRIC, this, refresher -> refresher.counts.refused())
                .description("Accounts of guests in use, by standing")
                .tag("state", "refused")
                .register(registry);
        Gauge.builder(METRIC, this, refresher -> refresher.counts.blocked())
                .description("Accounts of guests in use, by standing")
                .tag("state", "blocked")
                .register(registry);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        refresh();
    }

    @Scheduled(initialDelay = 60, fixedDelay = 60, timeUnit = TimeUnit.SECONDS)
    public void everyMinute() {
        refresh();
    }

    void refresh() {
        try {
            counts = jdbc.sql(registration.enabled() ? COUNT : COUNT_BLOCKED)
                    .query((row, number) ->
                            new Counts(row.getLong("pending"), row.getLong("refused"), row.getLong("blocked")))
                    .single();
        } catch (DataAccessException unavailable) {
            LOG.error(
                    "Account counts could not be refreshed; the previous values stay: error={}",
                    unavailable.getClass().getSimpleName());
        }
    }
}
