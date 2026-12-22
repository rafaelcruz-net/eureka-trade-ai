package com.memetrade.waitlist.loadtest;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.waitlist.infra.WaitlistProperties;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * 261221-site-comercial U1, Step 22 (BR6.6, PD-6): the synthetic requests for an invite of the load scenario
 * {@code waitlist}, only with the {@code loadtest} profile and only when {@code memetrade.loadtest.waitlist.seed} is
 * above 0 (the default seeds nothing). The addresses are of the reserved domain {@code example.com}.
 *
 * <p>{@value #EXPIRING} of them complete their term one by one over the {@link #EXPIRING_WINDOW} after the seed, so the
 * purge works while the scenario sends; the others stay for the whole run. {@code scripts/load-test.sh} waits for the
 * line {@value #COMPLETED} before the first send. A second start does not seed twice.
 */
@Component
@Profile("loadtest")
@ProcessRole(ProcessRole.Kind.API)
public class WaitlistLoadSeed {

    static final int EXPIRING = 1_200;
    static final Duration EXPIRING_WINDOW = Duration.ofMinutes(5);
    static final String COMPLETED = "waitlist_load_seed_completed";

    private static final Logger log = LoggerFactory.getLogger(WaitlistLoadSeed.class);

    private final JdbcClient jdbc;
    private final Clock clock;
    private final Duration retention;
    private final int seed;

    public WaitlistLoadSeed(
            JdbcClient jdbc,
            Clock clock,
            WaitlistProperties properties,
            @Value("${memetrade.loadtest.waitlist.seed:0}") int seed) {
        if (seed < 0) {
            throw new IllegalArgumentException("memetrade.loadtest.waitlist.seed must not be negative");
        }
        this.jdbc = jdbc;
        this.clock = clock;
        this.retention = properties.retention();
        this.seed = seed;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        seed();
    }

    /** Seeds an empty list, in one statement; returns how many requests were written. */
    public int seed() {
        if (seed == 0) {
            return 0;
        }
        boolean seeded = jdbc.sql(
                        "select exists (select 1 from waitlist_request where email like 'carga-semeada-%@example.com')")
                .query(Boolean.class)
                .single();
        int written = seeded ? 0 : insert(clock.instant());
        log.info("{} written={} expiring={}", COMPLETED, written, Math.min(written, EXPIRING));
        return written;
    }

    private int insert(Instant now) {
        // The oldest of the others completes its term one day later, long after the run.
        return jdbc.sql("""
                        insert into waitlist_request (request_id, email, requested_at)
                        select gen_random_uuid(), 'carga-semeada-' || n || '@example.com',
                               case when n <= :expiring
                                    then cast(:oldest as timestamptz)
                                         + n * (:windowMillis / cast(:expiring as float8)) * interval '1 millisecond'
                                    else cast(:oldest as timestamptz) + interval '1 day'
                                         + n * (:restMillis / cast(:seed as float8)) * interval '1 millisecond'
                               end
                        from generate_series(1, :seed) n
                        """)
                .param("expiring", EXPIRING)
                .param("oldest", Timestamp.from(now.minus(retention)))
                .param("windowMillis", EXPIRING_WINDOW.toMillis())
                .param("restMillis", retention.minusDays(1).toMillis())
                .param("seed", seed)
                .update();
    }
}
