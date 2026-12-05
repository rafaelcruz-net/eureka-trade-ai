package com.memetrade.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.administration.application.DefaultFilterAdministration;
import com.memetrade.administration.application.DefaultFilterAdministration.CreateCommand;
import com.memetrade.audit.api.AuditActions;
import com.memetrade.audit.api.AuditEventPublisher;
import com.memetrade.bots.api.DiscoveryUsage.AffectedBots;
import com.memetrade.discovery.api.DefaultFilterCommands.DraftRule;
import com.memetrade.discovery.api.DefaultFilterRefused;
import com.memetrade.identity.api.Principal;
import com.memetrade.testsupport.AbstractU5AdminIT;
import com.memetrade.testsupport.AdminSessions.AdminSession;
import com.memetrade.testsupport.Concurrently;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Step 7 of 261201-bot-delete-discovery U5 (BR1.4, BR1.5, BR1.7, BR2.3, BR2.4, BR3.1, BR3.2; NFR3.2, NFR3.5, NFR3.7,
 * NFR3.8, NFR4.12, NFR10.2, NFR10.5; security-design.md SD-4, scalability-design.md SC-3): the creation of a version
 * through the administrative route, its audit in the transaction of the INSERT, the audit of the refusals in their own
 * transaction, the recount of the affected bots and two creations from the same base at the same time. The publisher is
 * the real one, spied, and fails only where a case says so.
 */
class DefaultFilterCreationIT extends AbstractU5AdminIT {

    private static final Instant AT = Instant.parse("2026-12-03T10:00:00Z");

    @MockitoSpyBean
    private AuditEventPublisher audit;

    @Autowired
    private DefaultFilterAdministration administration;

    private Principal admin;
    private AdminSession session;

    @BeforeEach
    void administrator() {
        admin = newAdministrator();
        session = sessionOf(admin);
    }

    @AfterEach
    void restorePublisher() {
        reset(audit);
    }

    @Test
    void aVersionThatTightensIsCreatedAndAuditedWithThePreviousTheNewAndTheAuthor() throws Exception {
        UUID correlation = UUID.randomUUID();

        MockHttpServletResponse created = postVersion(session.bearer(), tighter(1), UUID.randomUUID(), correlation);

        assertThat(created.getStatus()).isEqualTo(201);
        JsonNode body = body(created);
        assertThat(body.get("version").asInt()).isEqualTo(2);
        assertThat(body.get("createdBy").asText()).isEqualTo(admin.userId().toString());
        assertThat(body.get("rules").get(0).get("value").asText()).isEqualTo("60000");
        String event = AuditActions.DEFAULT_FILTER_VERSION_CREATED;
        assertThat(events(correlation, event)).isEqualTo(1);
        assertThat(eventActor(correlation, event)).isEqualTo(admin.userId().toString());
        assertThat(eventDetail(correlation, event, "previousVersion")).isEqualTo("1");
        assertThat(eventDetail(correlation, event, "previousLiquidityMin")).isEqualTo("50000");
        assertThat(eventDetail(correlation, event, "newVersion")).isEqualTo("2");
        assertThat(eventDetail(correlation, event, "newRiskScoreMax")).isEqualTo("60");
        assertThat(eventDetail(correlation, event, "loosened")).isEqualTo("false");
        assertThat(eventDetail(correlation, event, "riskWeightSetVersion")).isNotBlank();
        assertThat(events(correlation, AuditActions.DEFAULT_FILTER_VERSION_REFUSED))
                .isZero();
    }

    @Test
    void aVersionThatLoosensIsCreatedWithTheRightCountAndTheCountIsAudited() throws Exception {
        rows.bot(rows.guest(AT), "PAPER", "DISCOVERY", "ACTIVE", AT);
        AffectedBots count = usage.countUsingDefaultFilter();
        UUID correlation = UUID.randomUUID();

        MockHttpServletResponse created =
                postVersion(session.bearer(), confirmed(looser(1), count), UUID.randomUUID(), correlation);

        assertThat(created.getStatus()).isEqualTo(201);
        String event = AuditActions.DEFAULT_FILTER_VERSION_CREATED;
        assertThat(eventDetail(correlation, event, "loosened")).isEqualTo("true");
        assertThat(eventDetail(correlation, event, "confirmedPaper")).isEqualTo(Integer.toString(count.paper()));
        assertThat(eventDetail(correlation, event, "confirmedReal")).isEqualTo(Integer.toString(count.real()));
    }

    @Test
    void aDifferentCountIsRefusedWithTheRecountAndOneRefusalEvent() throws Exception {
        AffectedBots count = usage.countUsingDefaultFilter();
        AffectedBots stale = new AffectedBots(count.paper() + 1, count.real());
        UUID correlation = UUID.randomUUID();

        MockHttpServletResponse refused =
                postVersion(session.bearer(), confirmed(looser(1), stale), UUID.randomUUID(), correlation);

        assertThat(refused.getStatus()).isEqualTo(409);
        JsonNode body = body(refused);
        assertThat(body.get("code").asText()).isEqualTo("AFFECTED_COUNT_CHANGED");
        assertThat(body.get("affected").get("paper").asInt()).isEqualTo(count.paper());
        assertThat(body.get("affected").get("real").asInt()).isEqualTo(count.real());
        assertThat(body.get("affected").has("total")).isFalse();
        assertThat(versionCount()).isEqualTo(1);
        assertThat(events(correlation, AuditActions.DEFAULT_FILTER_VERSION_REFUSED))
                .isEqualTo(1);
        assertThat(eventDetail(correlation, AuditActions.DEFAULT_FILTER_VERSION_REFUSED, "code"))
                .isEqualTo("AFFECTED_COUNT_CHANGED");
        assertThat(events(correlation, AuditActions.DEFAULT_FILTER_VERSION_CREATED))
                .isZero();
    }

    @Test
    void aLooseningWithoutACountIsRefusedAndATighteningIgnoresASentCount() throws Exception {
        MockHttpServletResponse refused = postVersion(session.bearer(), looser(1));

        assertThat(refused.getStatus()).isEqualTo(409);
        assertThat(body(refused).get("code").asText()).isEqualTo("AFFECTED_COUNT_CHANGED");
        assertThat(versionCount()).isEqualTo(1);

        MockHttpServletResponse tightened =
                postVersion(session.bearer(), confirmed(tighter(1), new AffectedBots(999_999, 999_999)));
        assertThat(tightened.getStatus()).isEqualTo(201);
    }

    /** BR3.1, NFR3.7: the event of the creation is in the transaction of the INSERT; without it, no version. */
    @Test
    void aFailedAuditOfTheCreationLeavesNoVersionAndAnswers503() throws Exception {
        doThrow(new IllegalStateException("injected"))
                .when(audit)
                .publish(argThat(event -> AuditActions.DEFAULT_FILTER_VERSION_CREATED.equals(event.action())));
        UUID key = UUID.randomUUID();

        MockHttpServletResponse failed = postVersion(session.bearer(), tighter(1), key, UUID.randomUUID());

        assertThat(failed.getStatus()).isEqualTo(503);
        assertThat(versionCount()).isEqualTo(1);
        reset(audit);
        assertThat(postVersion(session.bearer(), tighter(1), key, UUID.randomUUID())
                        .getStatus())
                .as("the key was rolled back with the version")
                .isEqualTo(201);
    }

    /** SD-4, Q1 of the NFR Design: the refusal wrote nothing, so it keeps its 4xx when its own event fails. */
    @Test
    void aFailedAuditOfTheRefusalKeepsThe4xx() throws Exception {
        doThrow(new IllegalStateException("injected"))
                .when(audit)
                .publish(argThat(event -> AuditActions.DEFAULT_FILTER_VERSION_REFUSED.equals(event.action())));
        UUID correlation = UUID.randomUUID();

        MockHttpServletResponse refused = postVersion(
                session.bearer(), versionBody(1, "100", "120000", "250", "90", "60"), UUID.randomUUID(), correlation);

        assertThat(refused.getStatus()).isEqualTo(422);
        assertThat(body(refused).get("code").asText()).isEqualTo("FILTER_BELOW_MINIMUM");
        assertThat(events(correlation, AuditActions.DEFAULT_FILTER_VERSION_REFUSED))
                .isZero();
    }

    /** SC-3, NFR4.12: two creations from the same base at the same time: one version, one conflict. */
    @Test
    void twoCreationsFromTheSameBaseAtTheSameTimeGiveOneVersionAndOneConflict() {
        List<DraftRule> first = rules("60000", "120000", "250", "90", "60");
        List<DraftRule> second = rules("70000", "130000", "260", "95", "55");

        List<Concurrently.Outcome<Integer>> outcomes = Concurrently.run(() -> create(first), () -> create(second));

        assertThat(outcomes).filteredOn(outcome -> !outcome.failed()).hasSize(1);
        assertThat(outcomes)
                .filteredOn(Concurrently.Outcome::failed)
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.failure())
                        .isInstanceOfSatisfying(DefaultFilterRefused.class, refused -> assertThat(refused.code())
                                .isEqualTo(DefaultFilterRefused.Code.FILTER_VERSION_CONFLICT)));
        assertThat(versionCount()).isEqualTo(2);
    }

    /** SD-1, NFR3.2: the author is the principal of the token; a body that names an author is not accepted. */
    @Test
    void theAuthorComesFromTheTokenAndNeverFromTheBody() throws Exception {
        Principal other = newAdministrator();
        ObjectNode withAuthor = tighter(1).put("createdBy", other.userId().toString());

        MockHttpServletResponse refused = postVersion(session.bearer(), withAuthor);

        assertThat(refused.getStatus()).isEqualTo(400);
        assertThat(body(refused).get("fields").get(0).get("field").asText()).isEqualTo("createdBy");
        assertThat(versionCount()).isEqualTo(1);

        MockHttpServletResponse created = postVersion(session.bearer(), tighter(1));
        assertThat(created.getStatus()).isEqualTo(201);
        assertThat(body(created).get("createdBy").asText())
                .isEqualTo(admin.userId().toString())
                .isNotEqualTo(other.userId().toString());
        assertThat(jdbc.sql("select created_by from default_filter_version where version = 2")
                        .query(String.class)
                        .single())
                .isEqualTo(admin.userId().toString());
    }

    private Integer create(List<DraftRule> rules) {
        return administration
                .create(
                        admin,
                        UUID.randomUUID().toString(),
                        new CreateCommand(1, rules, Optional.empty()),
                        view -> view)
                .status();
    }

    private static List<DraftRule> rules(String liquidity, String volume, String holders, String age, String risk) {
        return List.of(
                new DraftRule("LIQUIDITY", "GTE", liquidity),
                new DraftRule("VOLUME_24H", "GTE", volume),
                new DraftRule("HOLDERS", "GTE", holders),
                new DraftRule("AGE_MINUTES", "GTE", age),
                new DraftRule("RISK_SCORE", "LTE", risk));
    }
}
