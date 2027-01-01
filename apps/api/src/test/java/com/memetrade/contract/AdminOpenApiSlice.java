package com.memetrade.contract;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.audit.domain.AuditQueryService;
import com.memetrade.audit.web.AdminAuditController;
import com.memetrade.identity.api.IdempotencyGuard;
import com.memetrade.identity.domain.session.SessionService;
import com.memetrade.identity.web.LoginGate;
import com.memetrade.identity.web.LoginMetrics;
import com.memetrade.identity.web.RequestAuthContext;
import com.memetrade.shared.config.OpenApiConfig;
import com.memetrade.shared.web.ForbiddenRequestRecorder;
import com.memetrade.shared.web.ProblemWriter;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.junit.jupiter.api.Tag;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.webmvc.core.configuration.MultipleOpenApiSupportConfiguration;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Web slice that generates the administrative OpenAPI group (C8 operations provided by the modules) from the real
 * administrative controllers and DTOs without a database, so the contract check runs in the unit phase. Services are
 * mocks: only the shapes matter here.
 */
@Tag("u2")
@WebMvcTest(
        controllers = {
            AdminAuditController.class,
            com.memetrade.identity.web.AdminInviteController.class,
            // U8 (C8): the administrator entry, the kill switch, the system status, the tenants and the feedback.
            com.memetrade.identity.web.AdminAuthController.class,
            com.memetrade.administration.web.AdminKillSwitchController.class,
            com.memetrade.administration.web.AdminSystemController.class,
            com.memetrade.feedback.web.AdminFeedbackController.class,
            // u1-legal-documents (L1): the public legal documents, also in the administrative group.
            com.memetrade.identity.web.LegalDocumentsController.class,
            // u4-data-requests (P2): the data subject requests of the administrator.
            com.memetrade.privacy.web.AdminDataRequestController.class,
            // u5-anonymization (P2): the anonymization of the account of a DELETION request.
            com.memetrade.privacy.web.AdminAnonymizationController.class,
            // 261113-trading-real-bot U5 (R4): the administration of the bot wallets.
            com.memetrade.administration.web.RealAdminController.class,
            // 261201-bot-delete-discovery U5 (C5): the default filter of the discovery and the goals of the beta.
            com.memetrade.administration.web.AdminDiscoveryController.class,
            com.memetrade.administration.web.AdminBetaGoalsController.class,
            // 261221-site-comercial U3 (C3): the waitlist of the administrator.
            com.memetrade.waitlist.web.AdminWaitlistController.class,
            // 261221-site-comercial U6 (C4): the summary of the site.
            com.memetrade.administration.web.AdminWaitlistSummaryController.class,
            // 261229-cadastro-usuario U6 (C6): the people with an account.
            com.memetrade.administration.web.AdminUsersController.class
        })
@Import({OpenApiConfig.class, ProblemWriter.class})
@ImportAutoConfiguration({
    SpringDocConfiguration.class,
    SpringDocConfigProperties.class,
    SpringDocWebMvcConfiguration.class,
    MultipleOpenApiSupportConfiguration.class
})
public abstract class AdminOpenApiSlice {

    @Autowired
    protected MockMvc mvc;

    @MockitoBean
    AuditQueryService auditQueryService;

    /** U4 filter of the scanner routes, present in every web slice. */
    @MockitoBean
    com.memetrade.shared.web.PersonRouteRateLimiter personRouteRateLimiter;

    @MockitoBean
    com.memetrade.identity.web.AdminAuthorization adminAuthorization;

    @MockitoBean
    SessionService sessionService;

    @MockitoBean
    RequestAuthContext requestAuthContext;

    @MockitoBean
    IdempotencyGuard idempotencyGuard;

    @MockitoBean
    TransactionTemplate transactionTemplate;

    @MockitoBean
    LoginMetrics loginMetrics;

    @MockitoBean
    LoginGate loginGate;

    @MockitoBean
    Clock clock;

    @MockitoBean
    ForbiddenRequestRecorder forbiddenRequestRecorder;

    @MockitoBean
    AuditEventPublisher auditEventPublisher;

    @MockitoBean
    io.micrometer.core.instrument.MeterRegistry meterRegistry;

    /** U3 (C8): invitation routes of the administrator. */
    @MockitoBean
    com.memetrade.identity.api.IdentityAdministration identityAdministration;

    /** U8 (C8): the collaborators of the administrator entry, the kill switch, the status and the feedback list. */
    @MockitoBean
    com.memetrade.identity.domain.login.ChallengeService challengeService;

    @MockitoBean
    com.memetrade.identity.domain.login.AdminLoginService adminLoginService;

    @MockitoBean
    com.memetrade.identity.domain.login.AdminLoginSettings adminLoginSettings;

    @MockitoBean
    com.memetrade.identity.domain.ratelimit.AdminLoginLimiter adminLoginLimiter;

    @MockitoBean
    com.memetrade.identity.web.ClientIpResolver clientIpResolver;

    @MockitoBean
    com.memetrade.administration.domain.KillSwitchService killSwitchService;

    @MockitoBean
    com.memetrade.administration.infra.KillSwitchApplier killSwitchApplier;

    /** u5-anonymization (P2, J1): the anonymization service and the anonymized flag of the list. */
    @MockitoBean
    com.memetrade.privacy.domain.anonymization.AnonymizationService anonymizationService;

    @MockitoBean
    com.memetrade.identity.api.AccountAnonymizationPort accountAnonymizationPort;

    @MockitoBean
    com.memetrade.administration.domain.KillSwitchStore killSwitchStore;

    @MockitoBean
    com.memetrade.administration.domain.ActiveBots activeBots;

    @MockitoBean
    com.memetrade.administration.domain.SystemStatusAssembler systemStatusAssembler;

    @MockitoBean
    com.memetrade.feedback.domain.FeedbackStore feedbackStore;

    @MockitoBean
    com.memetrade.feedback.infra.FeedbackProperties feedbackProperties;

    /** 261221-site-comercial U1: the collaborators of the gate of the waitlist, a filter of the web slice. */
    @MockitoBean
    com.memetrade.waitlist.infra.WaitlistProperties waitlistProperties;

    /** 261221-site-comercial U3 (C3): the list and the two actions of the administrator. */
    @MockitoBean
    com.memetrade.waitlist.api.WaitlistRequests waitlistRequests;

    @MockitoBean
    com.memetrade.waitlist.domain.WaitlistAdministration waitlistAdministration;

    @MockitoBean
    com.memetrade.waitlist.web.WaitlistIpLimiter waitlistIpLimiter;

    @MockitoBean
    com.memetrade.waitlist.web.WaitlistRouteMetrics waitlistRouteMetrics;

    /** 261229-cadastro-usuario U1: the collaborators of the gate of the check, a filter of the web slice. */
    @MockitoBean
    com.memetrade.identity.infra.RegistrationProperties registrationProperties;

    /** 261229-cadastro-usuario U2: the keyed digest of the body of the issuance. */
    @MockitoBean
    com.memetrade.identity.infra.RequestDigest requestDigest;

    @MockitoBean
    com.memetrade.identity.web.RegistrationCheckIpLimiter registrationCheckIpLimiter;

    /** 261229-cadastro-usuario U4: read by the gate of the standing, a filter of the web slice. */
    @MockitoBean
    com.memetrade.identity.api.AccountStandings accountStandings;

    /** 261229-cadastro-usuario U6: the list of the people and the correction (also asked by a filter of the slice). */
    @MockitoBean
    com.memetrade.identity.api.UserDirectory userDirectory;

    @MockitoBean
    com.memetrade.identity.api.RegistrationCorrections registrationCorrections;

    @MockitoBean
    com.memetrade.administration.application.CorrectRegistration correctRegistration;

    @MockitoBean
    com.memetrade.identity.api.AccountBlocks accountBlocks;

    @MockitoBean
    com.memetrade.administration.application.ChangeAccountBlock changeAccountBlock;

    /** 261221-site-comercial U6: the collaborators of the gate of the visits, a filter of the web slice. */
    @MockitoBean
    com.memetrade.sitevisits.web.VisitIpLimiter visitIpLimiter;

    @MockitoBean
    com.memetrade.sitevisits.web.SiteVisitMetrics siteVisitMetrics;

    /** u1-legal-documents (L1): the public legal documents, read by the administrator app too. */
    @MockitoBean
    com.memetrade.identity.web.LegalDocumentsView legalDocumentsView;

    @MockitoBean
    com.memetrade.identity.domain.ratelimit.LegalDocumentsRateLimiter legalDocumentsRateLimiter;

    /** u3-reacceptance (L3): the collaborators of the reacceptance lock, a filter of the web slice. */
    @MockitoBean
    com.memetrade.identity.domain.terms.CurrentTerms currentTerms;

    @MockitoBean
    com.memetrade.identity.domain.terms.TermsAcceptanceLookup termsAcceptanceLookup;

    @MockitoBean
    com.memetrade.identity.domain.terms.TermsEvents termsEvents;

    @MockitoBean
    com.memetrade.identity.infra.ReacceptanceProperties reacceptanceProperties;

    /** u4-data-requests (P2): the requests and the verification of the administrator. */
    @MockitoBean
    com.memetrade.privacy.domain.request.DataRequestService dataRequestService;

    @MockitoBean
    com.memetrade.privacy.domain.request.IdentityVerificationService identityVerificationService;

    @MockitoBean
    com.memetrade.privacy.infra.PrivacyProperties privacyProperties;

    /** 261113-trading-real-bot U5 (R4): the M1, the M7 and the M5 behind the administration of the bot wallets. */
    @MockitoBean
    com.memetrade.botwallet.api.RealAdministration realAdministration;

    @MockitoBean
    com.memetrade.botwallet.api.RealKillSwitchState realKillSwitchState;

    @MockitoBean
    com.memetrade.riskcontrol.api.RealRiskGate realRiskGate;

    /** 261201-bot-delete-discovery U5 (C5): the orchestration of the default filter and the goals of the beta. */
    @MockitoBean
    com.memetrade.administration.application.DefaultFilterAdministration defaultFilterAdministration;

    @MockitoBean
    com.memetrade.administration.application.BetaGoalsQuery betaGoalsQuery;

    /** 261221-site-comercial U6 (C4): the summary of the site. */
    @MockitoBean
    com.memetrade.administration.application.WaitlistSummaryQuery waitlistSummaryQuery;

    protected String generatedYaml() throws Exception {
        return mvc.perform(get("/v3/api-docs.yaml/admin"))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }
}
