package com.memetrade.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.api.AuthContext;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.testsupport.AbstractU5IT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

/**
 * Passo 1 of U5 (C20, NFR10.9, infrastructure-specification.md "Trabalhos por processo"): in the API process, the jobs
 * are exactly those of the table, every one carries {@code @ProcessRole}, the controllers exist, and none of the bot
 * jobs of the worker runs here.
 */
class ProcessRoleContextIT extends AbstractU5IT {

    /** The jobs of the api (U1 to U7 and the U5 live channel poller), found in the code at Passo 1. */
    static final java.util.Set<String> API_JOBS = java.util.Set.of(
            "AuditRelayJob",
            "AuditJobSchedule",
            "AuditStartup",
            "IdempotencyCleanupJob",
            "LoginLimiterEvictionJob",
            "MarketCollectorJob",
            "MarketHistoryCleanup",
            "ScannerRateLimitEvictionJob",
            "PendingCloseJob",
            "EquityMarkingJob",
            "ReconciliationJob",
            "ReconciliationRunLimiterEvictionJob",
            "RiskEvaluationPurgeJob",
            "DashboardMarkPoller",
            // U8: the kill switch reconciliation, its start-up round and the feedback purge (api only).
            "KillSwitchReconciler",
            "KillSwitchStartup",
            "FeedbackPurgeJob",
            // u2-retention: the login challenge and session purges and their start-up recovery (api only).
            "IdentityJobSchedule",
            "IdentityJobStartup",
            // u4-data-requests: the timers and the purge of the requests, their start-up recovery and the refresher
            // of the cached counts (api only).
            "PrivacyJobSchedule",
            "PrivacyJobStartup",
            "DataRequestCountsRefresher",
            // u3-reacceptance (Build and Test loop-back 1): the warm-up of the lock query at start-up (api only).
            "TermsReacceptanceWarmup",
            // 261113-trading-real-bot U3: the purge of the REAL barrier at 04:00 UTC, through the retention pool (api
            // only); the jobs F3, F4, F5 and the reservation gauge run only in the worker, with scheduling on.
            "RealRiskPurgeJob",
            // 261113-trading-real-bot U4: the purge of the REAL execution at 04:30 UTC, through the same retention
            // pool (api only); the seven jobs of RealExecutionSchedule run only in the worker.
            "RealExecutionPurgeJob",
            // 261113-trading-real-bot U5: the purge of the operations of the REAL at 05:00 UTC, through the same
            // retention pool (api only); the gates, reconciliation, kill switch, command and restore jobs run in the
            // worker.
            "RealOpsPurgeJob",
            // 261113-trading-real-bot U7: the purge of the REAL exits at 05:30 UTC, through the same retention pool
            // (api
            // only); the read, the cancellation and the gauges of the conditionals run in the worker.
            "RealExitsPurgeJob",
            // 261221-site-comercial U1: the hourly purge of the requests for an invite and the refresher of the total
            // of the day (api only).
            "WaitlistPurgeJob",
            "WaitlistDailyTotalRefresher",
            // 261229-cadastro-usuario U2: the hourly purge of the e-mails of ended invitations (api only).
            "InviteEmailPurgeJob",
            // 261229-cadastro-usuario U4: the refresher of the counts of accounts (api only).
            "AccountCountsRefresher");

    @Autowired
    private ApplicationContext context;

    @Autowired
    private Environment environment;

    @Test
    void theApiRunsExactlyTheJobsOfTheTableAndEachOneHasItsRole() {
        assertThat(ProcessRole.Kind.parse(environment.getProperty(ProcessRole.PROPERTY)))
                .isEqualTo(ProcessRole.Kind.API);
        // AuditStartup exists only with memetrade.scheduling.enabled (off in the tests, which drive jobs directly).
        java.util.Set<String> expected = new java.util.TreeSet<>(API_JOBS);
        expected.remove("AuditStartup");
        expected.remove("KillSwitchStartup");
        expected.remove("IdentityJobStartup");
        expected.remove("PrivacyJobStartup");
        expected.remove("TermsReacceptanceWarmup");
        assertThat(ProcessJobs.jobs(context)).containsExactlyInAnyOrderElementsOf(expected);
        assertThat(ProcessJobs.jobsWithoutRole(context)).isEmpty();
    }

    /** Whatever the profile or switch, every job class of the code carries @ProcessRole (the table of Passo 1). */
    @Test
    void everyJobClassOfTheCodeCarriesItsRole() throws Exception {
        assertThat(ProcessJobs.jobClassesWithoutRole()).isEmpty();
        assertThat(ProcessJobs.jobClasses()).containsAll(API_JOBS);
    }

    @Test
    void theApiHasTheControllersAndNoBotJobOfTheWorker() {
        assertThat(ProcessJobs.controllers(context)).contains("ScannerController", "PnlController", "BotController");
        assertThat(ProcessJobs.jobs(context))
                .doesNotContain("BotSchedules", "SlotDispatcher", "MidnightJob", "ClosingCheckJob", "DecisionPurgeJob");
        assertThat(environment.getProperty("memetrade.bots.scheduler.enabled")).isEqualTo("false");
    }

    /** u3-reacceptance (NFR2.2): the reacceptance lock is a request filter of the api only (absent in the worker). */
    @Test
    void theApiHasExactlyOneReacceptanceLockWithItsOrder() {
        assertThat(context.getBeanNamesForType(com.memetrade.identity.web.TermsReacceptanceFilter.class))
                .hasSize(1);
        assertThat(com.memetrade.identity.web.TermsReacceptanceFilter.class
                        .getAnnotation(ProcessRole.class)
                        .value())
                .isEqualTo(ProcessRole.Kind.API);
        assertThat(com.memetrade.shared.web.FilterOrder.TERMS_REACCEPTANCE)
                .isGreaterThan(com.memetrade.shared.web.FilterOrder.ADMIN_ROUTE)
                .isLessThan(com.memetrade.shared.web.FilterOrder.RATE_LIMIT);
    }

    /**
     * 261201-bot-delete-discovery U4, Step 11 (BR2.1; PD-1; NFR4.3, NFR4.7): the read of the positions of the bot, its
     * adapter and its dependencies exist in the api for the close request and the deletion, with the budget of 1 s.
     */
    @Test
    void theApiHasTheReadOfThePositionsOfTheBotWithItsBudgetOfOneSecond() {
        assertThat(context.getBeanNamesForType(com.memetrade.pnl.api.RealBotHoldings.class))
                .hasSize(1);
        assertThat(context.getBeanNamesForType(com.memetrade.realexecution.api.CloseQuantitySource.class))
                .hasSize(1);
        assertThat(context.getBeanNamesForType(com.memetrade.ledger.api.RealLedger.class))
                .isNotEmpty();
        assertThat(context.getBeanNamesForType(com.memetrade.botwallet.api.RealStateQuery.class))
                .isNotEmpty();
        assertThat(context.getBeanNamesForType(com.memetrade.ledger.api.RealCostMethod.class))
                .isNotEmpty();
        assertThat(environment.getProperty("memetrade.real.close.holdings-budget"))
                .isEqualTo("1s");
        assertThat(com.memetrade.pnl.application.RealBotHoldingsReader.class.isAnnotationPresent(ProcessRole.class))
                .as("the read is not a job: it carries no role")
                .isFalse();
    }

    @Test
    void theApiKeepsTheRequestAuthenticationContextAndHasNoCycleContextBean() {
        assertThat(context.getBeanNamesForType(com.memetrade.identity.web.RequestAuthContext.class))
                .hasSize(1);
        assertThat(context.getBeanNamesForType(com.memetrade.bots.infra.CycleAuthContext.class))
                .isEmpty();
        assertThat(context.getBeansOfType(AuthContext.class)).isNotEmpty();
    }
}
