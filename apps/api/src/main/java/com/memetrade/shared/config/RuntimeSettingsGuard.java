package com.memetrade.shared.config;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Start-up range check of the pool sizes, per process (U4 infrastructure-specification.md, checked per process since
 * U5, NFR2.4). A value out of range stops the process with a message naming the variable.
 *
 * <ul>
 *   <li><b>api</b>: main connection pool ({@code DB_POOL_MAX_SIZE}) 10 to 50, scheduler pool
 *       ({@code SCHEDULER_POOL_SIZE}) 27 to 32 - one thread per {@code @Scheduled} method of the api: U1 to U3 (5)
 *       audit relay, idempotency cleanup, audit retention purge, audit outbox cleanup, login limiter eviction; U4 (3)
 *       collection dispatcher, history cleanup, scanner limiter eviction; U7 (4) marking, pending close,
 *       reconciliation, "check now" limiter eviction; U6 (1) purge of the old approved evaluations; U5 (1) the live
 *       channel mark poller ({@code DashboardMarkPoller}); U8 (2) the kill switch reconciliation
 *       ({@code KillSwitchReconciler}) and the feedback purge ({@code FeedbackPurgeJob}); u2-retention (2) the login
 *       challenge purge and the session purge ({@code IdentityJobSchedule}); u4-data-requests (3) the timers and the
 *       purge of the data subject requests ({@code PrivacyJobSchedule}) and the refresher of their counts
 *       ({@code DataRequestCountsRefresher}); the U5 of 261113-trading-real-bot (1) the purge of the REAL operations
 *       ({@code RealOpsPurgeJob}); the U7 of 261113-trading-real-bot (1) the purge of the REAL exits
 *       ({@code RealExitsPurgeJob}); the U1 of 261221-site-comercial (2) the purge of the requests for an invite
 *       ({@code WaitlistPurgeJob}) and the refresher of their total of the day
 *       ({@code WaitlistDailyTotalRefresher}); the U2 of 261229-cadastro-usuario (1) the purge of the e-mails of the
 *       ended invitations ({@code InviteEmailPurgeJob}) and its U4 (1) the refresher of the counts of accounts
 *       ({@code AccountCountsRefresher}). U8 also checks the origin of
 *       the administrator app ({@code ADMIN_APP_ORIGIN}): an http or https origin, never a wildcard. The U2 of
 *       261121-paper-real-unico checks the pool {@code pnl-mismatch-audit} ({@code memetrade.pnl.mismatch-audit.pool-size},
 *       1 to 2), the 2 connections of the bounded write of the event of a REAL P&L mismatch.
 *   <li><b>worker</b>: one scheduler thread per {@code @Scheduled} method of the worker (32 to 33 since
 *       261211-canvas-charts U1, which adds the scheduler of the chart series; connection pool 40 to 48), 28 to 32 since the U7 of
 *       261113-trading-real-bot (U5-NFR3.7, U7 pools): the bots (3: slot dispatch, midnight, decision purge), the bot wallet (3),
 *       CoinGecko (2), the REAL barrier (3 jobs and the reservation gauge), the REAL execution (7: queue, driver,
 *       confirmation, ambiguous, signing deadline, upstream health, liquidation) and the REAL operations (6: gates,
 *       reconciliation, kill switch cancel, TxSigner resend, restore check, gauges) and the REAL exits (3: conditional
 *       read, conditional cancel, exits gauges). Connection pool 36 to 48: 4 cycles, 4 reserve (the reconciliation
 *       executor of 4 uses them) and one per scheduled job.
 * </ul>
 *
 * <p>{@code MEMETRADE_PROCESS} itself must be {@code api} or {@code worker}.
 */
@Component
public class RuntimeSettingsGuard {

    static final String POOL_PROPERTY = "spring.datasource.hikari.maximum-pool-size";
    static final String SCHEDULER_PROPERTY = "spring.task.scheduling.pool.size";

    /** 261121-paper-real-unico U2: the size of the pool {@code pnl-mismatch-audit} of the api, 1 to 2. */
    static final String MISMATCH_AUDIT_POOL_PROPERTY = "memetrade.pnl.mismatch-audit.pool-size";

    /** U8: origin of the administrator app accepted by the administrative CORS policy. */
    static final String ADMIN_ORIGIN_PROPERTY = "memetrade.admin.app-origin";

    /**
     * The smallest scheduler pool of the api: its 27 scheduled jobs (13 of U1 to U7, the U5 mark poller, the two jobs
     * of U8, the login challenge and session purges of u2-retention, the timers, purge and count refresher of
     * u4-data-requests, the purge of the REAL operations of the U5 and the purge of the REAL exits of the U7 of
     * 261113-trading-real-bot, the purge and the daily total of the requests for an invite of 261221-site-comercial, the
     * purge of the e-mails of the ended invitations and the refresher of the counts of accounts of
     * 261229-cadastro-usuario).
     */
    public static final int MIN_SCHEDULER_POOL = 27;

    /**
     * The smallest scheduler pool of the worker: its 30 scheduled methods (28 since the U7 of 261113-trading-real-bot,
     * plus {@code MarketTokenResolvedRefresher} and {@code DiscoveryStarvationJob} of 261201-bot-delete-discovery U1;
     * 31 since the U4 of 261201-bot-delete-discovery: the job of the closing, SC-2; 32 since 261211-canvas-charts U1:
     * the {@code ChartSeriesScheduler}, NFR7.8). The count test ({@code RuntimeSettingsGuardWorkerCountTest}) fails
     * when the worker gets a scheduled method more than this.
     */
    public static final int MIN_WORKER_SCHEDULER_POOL = 32;

    /** The largest scheduler pool of the worker (the REAL overlay uses 32: one more for the recorded swap). */
    public static final int MAX_WORKER_SCHEDULER_POOL = 33;

    /**
     * The smallest connection pool of the worker: 4 cycles + 4 reserve + 32 scheduled jobs (SC-2; 261211-canvas-charts
     * U1, NFR7.8).
     */
    public static final int MIN_WORKER_POOL = 40;

    /** The largest connection pool of the worker. */
    public static final int MAX_WORKER_POOL = 48;

    public RuntimeSettingsGuard(Environment environment) {
        ProcessRole.Kind process = ProcessRole.Kind.parse(environment.getProperty(ProcessRole.PROPERTY));
        if (process == ProcessRole.Kind.WORKER) {
            check(environment, POOL_PROPERTY, "DB_POOL_MAX_SIZE", MIN_WORKER_POOL, MAX_WORKER_POOL);
            check(
                    environment,
                    SCHEDULER_PROPERTY,
                    "SCHEDULER_POOL_SIZE",
                    MIN_WORKER_SCHEDULER_POOL,
                    MAX_WORKER_SCHEDULER_POOL);
        } else {
            check(environment, POOL_PROPERTY, "DB_POOL_MAX_SIZE", 10, 50);
            check(environment, SCHEDULER_PROPERTY, "SCHEDULER_POOL_SIZE", MIN_SCHEDULER_POOL, 32);
            // 261121-paper-real-unico U2 (NFR1.16, NFR3.15): the pool pnl-mismatch-audit of the api, 2 fixed
            // connections and the threads of its executor; named by its property (no variable of the task sets it).
            check(environment, MISMATCH_AUDIT_POOL_PROPERTY, MISMATCH_AUDIT_POOL_PROPERTY, 1, 2);
            checkAdminOrigin(environment.getProperty(ADMIN_ORIGIN_PROPERTY));
            checkUndoWindow(environment.getProperty(UNDO_WINDOW_PROPERTY));
            checkTrendReadTimeout(environment.getProperty(TREND_READ_TIMEOUT_PROPERTY));
        }
    }

    /** 261211-canvas-charts U2 (NFR1.12): the statement_timeout of the trend query of the scanner, 1 s to 5 s. */
    static final String TREND_READ_TIMEOUT_PROPERTY = "memetrade.marketdata.trend-read-timeout";

    static final java.time.Duration MIN_TREND_READ_TIMEOUT = java.time.Duration.ofSeconds(1);
    static final java.time.Duration MAX_TREND_READ_TIMEOUT = java.time.Duration.ofSeconds(5);

    /**
     * 261211-canvas-charts U2 (NFR1.12, reliability-design.md): an absent value keeps the default of
     * {@code application.yml} (2s); anything that is not a duration from 1 s to 5 s stops the api naming the property.
     */
    static void checkTrendReadTimeout(String raw) {
        if (raw == null) {
            return;
        }
        java.time.Duration timeout;
        try {
            timeout = org.springframework.boot.convert.DurationStyle.detectAndParse(raw.trim());
        } catch (IllegalArgumentException malformed) {
            throw invalidTrendReadTimeout();
        }
        if (timeout.compareTo(MIN_TREND_READ_TIMEOUT) < 0 || timeout.compareTo(MAX_TREND_READ_TIMEOUT) > 0) {
            throw invalidTrendReadTimeout();
        }
    }

    private static IllegalArgumentException invalidTrendReadTimeout() {
        return new IllegalArgumentException(
                TREND_READ_TIMEOUT_PROPERTY + " is out of range: expected a duration between 1s and 5s");
    }

    /** 261201-bot-delete-discovery U2 (NFR10.4, RD-3): the window of the undo of a bot deletion, 10 s to 30 s. */
    static final String UNDO_WINDOW_PROPERTY = "memetrade.bots.deletion.undo-window";

    static final java.time.Duration MIN_UNDO_WINDOW = java.time.Duration.ofSeconds(10);
    static final java.time.Duration MAX_UNDO_WINDOW = java.time.Duration.ofSeconds(30);

    /**
     * 261201-bot-delete-discovery U2 (NFR10.4, RD-3): an absent value keeps the default of {@code application.yml}
     * (PT15S); anything that is not a duration from 10 s to 30 s stops the api naming the property.
     */
    static void checkUndoWindow(String raw) {
        if (raw == null) {
            return;
        }
        java.time.Duration window;
        try {
            window = org.springframework.boot.convert.DurationStyle.detectAndParse(raw.trim());
        } catch (IllegalArgumentException malformed) {
            throw invalidUndoWindow();
        }
        if (window.compareTo(MIN_UNDO_WINDOW) < 0 || window.compareTo(MAX_UNDO_WINDOW) > 0) {
            throw invalidUndoWindow();
        }
    }

    private static IllegalArgumentException invalidUndoWindow() {
        return new IllegalArgumentException(
                UNDO_WINDOW_PROPERTY + " is out of range: expected a duration between 10s and 30s");
    }

    /**
     * U8 (security-design.md, CORS): one explicit origin, {@code http} or {@code https} with a host, no path and never
     * a wildcard. An absent value keeps the shipped default of {@code application.yml}.
     */
    static void checkAdminOrigin(String raw) {
        if (raw == null) {
            return;
        }
        String value = raw.trim();
        java.net.URI origin;
        try {
            origin = java.net.URI.create(value);
        } catch (IllegalArgumentException malformed) {
            throw invalidAdminOrigin();
        }
        boolean web = "http".equals(origin.getScheme()) || "https".equals(origin.getScheme());
        boolean bare = origin.getHost() != null
                && (origin.getPath() == null || origin.getPath().isEmpty() || "/".equals(origin.getPath()))
                && origin.getQuery() == null
                && origin.getUserInfo() == null;
        if (value.contains("*") || value.contains(",") || !web || !bare) {
            throw invalidAdminOrigin();
        }
    }

    private static IllegalArgumentException invalidAdminOrigin() {
        return new IllegalArgumentException(
                "ADMIN_APP_ORIGIN must be one http(s) origin such as http://localhost:3001, never a wildcard");
    }

    static void check(Environment environment, String property, String variable, int min, int max) {
        String raw = environment.getProperty(property);
        if (raw == null) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException notANumber) {
            throw outOfRange(variable, min, max);
        }
        if (value < min || value > max) {
            throw outOfRange(variable, min, max);
        }
    }

    private static IllegalArgumentException outOfRange(String variable, int min, int max) {
        return new IllegalArgumentException(
                variable + " is out of range: expected an integer between " + min + " and " + max);
    }
}
