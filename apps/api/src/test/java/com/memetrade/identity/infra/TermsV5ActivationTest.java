package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.RetentionTableSource;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.domain.idempotency.IdempotencyService;
import com.memetrade.identity.domain.idempotency.InMemoryIdempotencyStore;
import com.memetrade.identity.domain.legal.DeploymentFields;
import com.memetrade.identity.domain.legal.IgnoredVersion;
import com.memetrade.identity.domain.legal.LegalActivation;
import com.memetrade.identity.domain.legal.LegalSettings;
import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.domain.terms.TermsAcceptanceService;
import com.memetrade.identity.domain.terms.TermsAcceptanceSource;
import com.memetrade.identity.domain.terms.TermsAcceptanceStore;
import com.memetrade.identity.domain.terms.TermsEvents;
import com.memetrade.identity.web.LegalDocumentsView;
import com.memetrade.identity.web.TermsReacceptanceFilter;
import com.memetrade.privacy.infra.PrivacyRetentionTableSource;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.retention.RetentionEnforcerDeclaration;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.testsupport.RecordingAuditPublisher;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261221-site-comercial (BR2.1, BR2.2, BR2.4, BR2.6, BR3.3): v5 in force, with the REAL catalog of the classpath and an
 * injectable clock. The lawyer approved v5 and the founder chose 2026-12-22, a date before the one of v4, so v5 takes
 * over from v3: one second before it v3 stays with 22 rows, from it v5 is current with 23, and whoever accepted only an
 * earlier version accepts again, with the withdrawal still reachable. What v4 became is in {@link TermsV4ActivationTest}.
 */
@Tag("u2-legal-texts")
class TermsV5ActivationTest {

    private static final String CATALOG = "classpath:terms/";
    private static final Instant V5_EFFECTIVE = Instant.parse("2026-12-22T00:00:00Z");
    private static final Instant JUST_BEFORE_V5 = Instant.parse("2026-12-21T23:59:59Z");
    private static final String REQUEST_FOR_AN_INVITE = "Pedido de convite feito no site (e-mail e horário)";
    private static final String WITHDRAWAL = "/api/v1/real/bot-wallet/withdrawals/0b8f0d4e-6d7e-4a43-9a3c-2a8f51f0c001";
    private static final List<String> ALLOWED = List.of(
            "/api/v1/legal/",
            "/api/v1/terms/acceptances",
            "/api/v1/account",
            "/api/v1/auth/logout",
            "/api/v1/auth/refresh",
            "/api/v1/privacy/");

    private final Principal person = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    @Test
    void v5IsTheOnlyMarkedVersionReviewedAndEffectiveFrom22December2026() {
        List<LegalVersion> versions =
                LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                        .map(LegalCatalogReader.LoadedVersion::legal)
                        .toList();

        assertThat(versions.stream().filter(LegalVersion::markedCurrent))
                .singleElement()
                .satisfies(v5 -> {
                    assertThat(v5.version()).isEqualTo("v5");
                    assertThat(v5.legacy()).isFalse();
                    assertThat(v5.reviewed()).isTrue();
                    assertThat(v5.effectiveAt()).isEqualTo(V5_EFFECTIVE);
                    assertThat(v5.legalReviewedAt()).isEqualTo(LocalDate.parse("2026-12-22"));
                    assertThat(v5.legalReviewedBy()).isEqualTo("Assessoria jurídica do projeto");
                });
    }

    @Test
    void oneSecondBeforeItsDateV5WaitsAndV3StaysWithTwentyTwoRows() {
        TermsCatalog catalog = catalog(JUST_BEFORE_V5);

        assertThat(catalog.current().version()).isEqualTo("v3");
        assertThat(catalog.find("v5")).isEmpty();
        assertThat(catalog.active().history()).extracting(LegalVersion::version).containsExactly("v3", "v1");
        assertThat(catalog.active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(Tuple.tuple("v5", LegalActivation.FUTURE));
        assertThat(rows(catalog)).hasSize(22).doesNotContain(REQUEST_FOR_AN_INVITE);
    }

    @Test
    void fromItsDateV5IsInForceWithTwentyThreeRowsAndTheHistoryKeepsV3() {
        TermsCatalog catalog = catalog(V5_EFFECTIVE);

        assertThat(catalog.current().version()).isEqualTo("v5");
        assertThat(catalog.active().history()).extracting(LegalVersion::version).containsExactly("v5", "v3", "v1");
        assertThat(rows(catalog)).hasSize(23).endsWith(REQUEST_FOR_AN_INVITE);
    }

    /** BR2.6: the version is decided at start-up, so the deployment happens on the date or after it. */
    @Test
    void aCatalogStartedBeforeTheDateDoesNotChangeVersionByItself() {
        MutableClock clock = new MutableClock(JUST_BEFORE_V5);
        TermsCatalog started = catalog(LegalSettings.defaults(), clock);

        clock.set(V5_EFFECTIVE);

        assertThat(started.current().version()).isEqualTo("v3");
        assertThat(rows(started)).hasSize(22);
        assertThat(catalog(LegalSettings.defaults(), clock).current().version())
                .as("a new start on the date")
                .isEqualTo("v5");
    }

    @Test
    void inProductionWithoutTheDeploymentFieldsV5IsNeverActivated() {
        TermsCatalog catalog =
                catalog(new LegalSettings(true, new DeploymentFields(null, null, null)), fixed(V5_EFFECTIVE));

        assertThat(catalog.current().version()).isNotEqualTo("v5");
        assertThat(catalog.active().publishable()).isFalse();
        assertThat(catalog.active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(Tuple.tuple("v5", LegalActivation.NOT_PUBLISHABLE));
    }

    @Test
    void inProductionWithEveryDeploymentFieldV5IsCurrentAndPublishable() {
        LegalSettings production = new LegalSettings(
                true,
                new DeploymentFields(
                        "Estados Unidos (AWS, região us-east-1)",
                        "Há transferência internacional para os Estados Unidos",
                        "administrativo@cubotecnologia.com.br"));

        TermsCatalog catalog = catalog(production, fixed(V5_EFFECTIVE));

        assertThat(catalog.current().version()).isEqualTo("v5");
        assertThat(catalog.active().publishable()).isTrue();
        assertThat(catalog(production, fixed(JUST_BEFORE_V5)).current().version())
                .isEqualTo("v3");
    }

    /** BR2.4 (team.md, mandatory risk test): both halves, the locked routes and the way out with the money. */
    @Test
    void whoAcceptedOnlyV3IsLockedAfterTheDateButStillReadsTheBotWalletAndWithdraws() throws Exception {
        TermsCatalog catalog = catalog(V5_EFFECTIVE);
        TermsReacceptanceFilter filter = filterForWhoAccepted("v3", catalog);

        for (String path : List.of("/api/v1/bots", "/api/v1/scanner/tokens", "/api/v1/real/orders")) {
            MockHttpServletResponse locked = new MockHttpServletResponse();
            assertThat(run(filter, "GET", path, locked)).as(path).isFalse();
            assertThat(locked.getStatus()).as(path).isEqualTo(403);
            JsonNode problem = new ObjectMapper().readTree(locked.getContentAsString());
            assertThat(problem.get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
            assertThat(problem.get("currentVersion").asText()).isEqualTo("v5");
        }

        assertThat(run(filter, "GET", "/api/v1/real/bot-wallet", new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filter, "POST", "/api/v1/real/bot-wallet/withdrawals", new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filter, "GET", WITHDRAWAL, new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filterForWhoAccepted("v5", catalog), "GET", "/api/v1/bots", new MockHttpServletResponse()))
                .as("after the new acceptance")
                .isTrue();
    }

    @Test
    void beforeTheDateTheAcceptanceOfV3IsStillEnough() throws Exception {
        TermsReacceptanceFilter filter = filterForWhoAccepted("v3", catalog(JUST_BEFORE_V5));

        assertThat(run(filter, "GET", "/api/v1/bots", new MockHttpServletResponse()))
                .isTrue();
    }

    @Test
    void afterTheDateTheAcceptanceOfAnEarlierVersionIsRefusedAndTheOneOfV5IsRecorded() {
        InMemoryAcceptances store = new InMemoryAcceptances();
        TermsAcceptanceService service = service(catalog(V5_EFFECTIVE), store, V5_EFFECTIVE);

        assertRefused(service, "v3");
        assertRefused(service, "v4");
        assertThat(store.rows).isEmpty();
        assertThat(service.accept(acceptance("v5")).status().upToDate()).isTrue();
        assertThat(store.rows).singleElement().satisfies(row -> {
            assertThat(row.version()).isEqualTo("v5");
            assertThat(row.acceptedAt()).isEqualTo(V5_EFFECTIVE);
        });
    }

    // ----- helpers -----

    private void assertRefused(TermsAcceptanceService service, String version) {
        assertThatThrownBy(() -> service.accept(acceptance(version)))
                .isInstanceOfSatisfying(ApiException.class, refused -> {
                    assertThat(refused.code()).isEqualTo(ErrorCode.TERMS_VERSION_OUTDATED);
                    assertThat(refused.extensions()).containsEntry("currentVersion", "v5");
                });
    }

    /** The data of the table the policy page shows, from the source of the Privacy module, as the api wires it. */
    private static List<String> rows(TermsCatalog catalog) {
        RetentionTableSource source = new PrivacyRetentionTableSource(
                new StaticListableBeanFactory().getBeanProvider(RetentionEnforcerDeclaration.class));
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        return new LegalDocumentsView(catalog, source, mapper)
                .current().body().retention().stream()
                        .map(row -> row.dataItem())
                        .toList();
    }

    private static TermsCatalog catalog(Instant now) {
        return catalog(LegalSettings.defaults(), fixed(now));
    }

    private static TermsCatalog catalog(LegalSettings settings, Clock clock) {
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(), new TermsProperties(CATALOG), settings, clock);
    }

    private static Clock fixed(Instant now) {
        return Clock.fixed(now, ZoneOffset.UTC);
    }

    private static TermsAcceptanceService service(TermsCatalog catalog, InMemoryAcceptances store, Instant now) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        return new TermsAcceptanceService(
                store,
                catalog,
                new IdempotencyService(new InMemoryIdempotencyStore(), clock, Duration.ofHours(24)),
                new RecordingAuditPublisher(),
                new NoEvents(),
                clock);
    }

    private TermsAcceptanceService.Acceptance acceptance(String version) {
        return new TermsAcceptanceService.Acceptance(person, version, new IdempotencyKey(UUID.randomUUID()), "corr-1");
    }

    private TermsReacceptanceFilter filterForWhoAccepted(String accepted, TermsCatalog catalog) {
        AuthContext auth = new AuthContext() {
            @Override
            public Principal current() {
                return person;
            }

            @Override
            public Optional<Principal> optional() {
                return Optional.of(person);
            }
        };
        return new TermsReacceptanceFilter(
                auth,
                catalog,
                (userId, tenantId, version) -> version.equals(accepted),
                new ReacceptanceProperties(ALLOWED),
                new ProblemWriter(new ObjectMapper()),
                new NoEvents());
    }

    private static boolean run(TermsReacceptanceFilter filter, String method, String path, MockHttpServletResponse res)
            throws Exception {
        AtomicBoolean reached = new AtomicBoolean(false);
        filter.doFilter(new MockHttpServletRequest(method, path), res, new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse response) {
                reached.set(true);
                response.setStatus(200);
            }
        }));
        return reached.get();
    }

    private static final class NoEvents implements TermsEvents {
        @Override
        public void blocked() {}

        @Override
        public void accepted(TermsAcceptanceSource source) {}
    }

    /** Insert-only store in memory, with the uniqueness of (person, version). */
    private static final class InMemoryAcceptances implements TermsAcceptanceStore {
        private final List<NewAcceptance> rows = new java.util.ArrayList<>();

        @Override
        public boolean insertIfAbsent(NewAcceptance acceptance) {
            boolean present = acceptedAt(acceptance.userId(), acceptance.tenantId(), acceptance.version())
                    .isPresent();
            if (!present) {
                rows.add(acceptance);
            }
            return !present;
        }

        @Override
        public Optional<Instant> acceptedAt(UUID userId, UUID tenantId, String version) {
            return rows.stream()
                    .filter(row -> row.userId().equals(userId)
                            && row.tenantId().equals(tenantId)
                            && row.version().equals(version))
                    .map(NewAcceptance::acceptedAt)
                    .findFirst();
        }
    }
}
