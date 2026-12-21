package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.api.AuthContext;
import com.memetrade.identity.api.IdempotencyKey;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.api.UnauthenticatedException;
import com.memetrade.identity.domain.idempotency.IdempotencyService;
import com.memetrade.identity.domain.idempotency.InMemoryIdempotencyStore;
import com.memetrade.identity.domain.legal.DeploymentFields;
import com.memetrade.identity.domain.legal.IgnoredVersion;
import com.memetrade.identity.domain.legal.LegalActivation;
import com.memetrade.identity.domain.legal.LegalSettings;
import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.domain.terms.TermsAcceptanceLookup;
import com.memetrade.identity.domain.terms.TermsAcceptanceService;
import com.memetrade.identity.domain.terms.TermsAcceptanceSource;
import com.memetrade.identity.domain.terms.TermsAcceptanceStore;
import com.memetrade.identity.domain.terms.TermsEvents;
import com.memetrade.identity.infra.LegalCatalogReader.LoadedVersion;
import com.memetrade.identity.web.TermsReacceptanceFilter;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.testsupport.RecordingAuditPublisher;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261221-textos-legais, Step 3, written BEFORE the texts of v4 (team.md Testing Posture: the new acceptance of the terms
 * is personal-data logic). With the REAL catalog of the classpath and an injectable clock:
 *
 * <ul>
 *   <li>v4 is the only marked version, effective from 2027-01-01T00:00:00Z, the launch date (FR1.1, FR1.3);
 *   <li>one second before that instant v3 stays the effective current version and v4 is ignored as future (NFR2);
 *   <li>from that instant v4 is the effective current version and the history keeps v3 (NFR2);
 *   <li>in production, without the deployment fields, v4 is never activated and v3 stays (FR6.1);
 *   <li>after the effective date an acceptance of v3 asks for the new acceptance, while the read of the bot wallet and
 *       the withdrawal stay reachable (FR1.4, team.md mandatory risk test).
 * </ul>
 */
@Tag("u1-legal-documents")
class TermsV4ActivationTest {

    private static final String CATALOG = "classpath:terms/";
    private static final Instant V4_EFFECTIVE = Instant.parse("2027-01-01T00:00:00Z");
    private static final Instant JUST_BEFORE = Instant.parse("2026-12-31T23:59:59Z");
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
    void v4IsTheOnlyMarkedVersionEffectiveFromJanuary2027() {
        List<LegalVersion> versions = realVersions();

        assertThat(versions.stream().filter(LegalVersion::markedCurrent))
                .extracting(LegalVersion::version)
                .containsExactly("v4");
        LegalVersion v4 = version(versions, "v4");
        assertThat(v4.legacy()).isFalse();
        assertThat(v4.reviewed()).isTrue();
        assertThat(v4.effectiveAt()).isEqualTo(V4_EFFECTIVE);
        assertThat(v4.legalReviewedAt()).isEqualTo(java.time.LocalDate.parse("2026-12-21"));
        assertThat(v4.legalReviewedBy()).isEqualTo("Rafael Cruz (fundador, Cubo Tecnologia)");
    }

    @Test
    void oneSecondBeforeItsEffectiveDateV3StaysCurrentAndV4IsIgnoredAsFuture() {
        TermsCatalog catalog = catalogAt(JUST_BEFORE, LegalSettings.defaults());

        assertThat(catalog.current().version()).isEqualTo("v3");
        assertThat(catalog.find("v4")).isEmpty();
        assertThat(catalog.active().history()).extracting(LegalVersion::version).containsExactly("v3", "v1");
        assertThat(catalog.active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(org.assertj.core.groups.Tuple.tuple("v4", LegalActivation.FUTURE));
    }

    @Test
    void fromItsEffectiveDateV4IsTheCurrentVersionAndTheHistoryKeepsV3() {
        TermsCatalog catalog = catalogAt(V4_EFFECTIVE, LegalSettings.defaults());

        assertThat(catalog.current().version()).isEqualTo("v4");
        assertThat(catalog.find("v4")).isPresent();
        assertThat(catalog.find("v3")).isPresent();
        assertThat(catalog.active().history()).extracting(LegalVersion::version).containsExactly("v4", "v3", "v1");
        assertThat(catalog.active().ignored())
                .extracting(IgnoredVersion::version)
                .doesNotContain("v4", "v3");
    }

    @Test
    void inProductionWithoutTheDeploymentFieldsV4IsNeverActivated() {
        LegalSettings productionWithoutFields = new LegalSettings(true, new DeploymentFields(null, null, null));

        TermsCatalog catalog = catalogAt(V4_EFFECTIVE, productionWithoutFields);

        assertThat(catalog.current().version()).isNotEqualTo("v4");
        assertThat(catalog.active().publishable()).isFalse();
        assertThat(catalog.active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(org.assertj.core.groups.Tuple.tuple("v4", LegalActivation.NOT_PUBLISHABLE));
    }

    @Test
    void inProductionWithEveryDeploymentFieldV4IsCurrentAndPublishable() {
        DeploymentFields fields = new DeploymentFields(
                "Estados Unidos (AWS, região us-east-1)",
                "Há transferência internacional para os Estados Unidos",
                "administrativo@cubotecnologia.com.br");

        TermsCatalog catalog = catalogAt(V4_EFFECTIVE, new LegalSettings(true, fields));

        assertThat(catalog.current().version()).isEqualTo("v4");
        assertThat(catalog.active().publishable()).isTrue();
        assertThat(catalogAt(JUST_BEFORE, new LegalSettings(true, fields))
                        .current()
                        .version())
                .isEqualTo("v3");
    }

    @Test
    void afterTheEffectiveDateTheAcceptanceOfV3IsRefusedAndV4IsAccepted() {
        TermsCatalog catalog = catalogAt(V4_EFFECTIVE, LegalSettings.defaults());
        Clock clock = Clock.fixed(V4_EFFECTIVE, ZoneOffset.UTC);
        InMemoryAcceptances store = new InMemoryAcceptances();
        TermsAcceptanceService service = new TermsAcceptanceService(
                store,
                catalog,
                new IdempotencyService(new InMemoryIdempotencyStore(), clock, Duration.ofHours(24)),
                new RecordingAuditPublisher(),
                new NoEvents(),
                clock);

        assertThatThrownBy(() -> service.accept(acceptance("v3")))
                .isInstanceOfSatisfying(ApiException.class, refused -> {
                    assertThat(refused.code()).isEqualTo(ErrorCode.TERMS_VERSION_OUTDATED);
                    assertThat(refused.extensions()).containsEntry("currentVersion", "v4");
                });
        assertThat(store.rows).isEmpty();

        TermsAcceptanceService.Result accepted = service.accept(acceptance("v4"));

        assertThat(accepted.status().currentVersion()).isEqualTo("v4");
        assertThat(accepted.status().upToDate()).isTrue();
        assertThat(store.rows).singleElement().satisfies(row -> {
            assertThat(row.version()).isEqualTo("v4");
            assertThat(row.acceptedAt()).isEqualTo(V4_EFFECTIVE);
        });
    }

    @Test
    void afterTheEffectiveDateAPersonWhoAcceptedV3IsLockedButStillReadsTheBotWalletAndWithdraws() throws Exception {
        Lookup lookup = new Lookup();
        lookup.accepted.add("v3");
        TermsReacceptanceFilter filter = filter(catalogAt(V4_EFFECTIVE, LegalSettings.defaults()), lookup);

        MockHttpServletResponse locked = new MockHttpServletResponse();
        assertThat(run(filter, "GET", "/api/v1/bots", locked)).isFalse();
        assertThat(locked.getStatus()).isEqualTo(403);
        JsonNode problem = new ObjectMapper().readTree(locked.getContentAsString());
        assertThat(problem.get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
        assertThat(problem.get("currentVersion").asText()).isEqualTo("v4");
        assertThat(run(filter, "GET", "/api/v1/real/orders", new MockHttpServletResponse()))
                .isFalse();

        assertThat(run(filter, "GET", "/api/v1/real/bot-wallet", new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filter, "POST", "/api/v1/real/bot-wallet/withdrawals", new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filter, "GET", WITHDRAWAL, new MockHttpServletResponse()))
                .isTrue();
    }

    @Test
    void beforeTheEffectiveDateTheAcceptanceOfV3IsStillEnough() throws Exception {
        Lookup lookup = new Lookup();
        lookup.accepted.add("v3");
        TermsReacceptanceFilter filter = filter(catalogAt(JUST_BEFORE, LegalSettings.defaults()), lookup);

        assertThat(run(filter, "GET", "/api/v1/bots", new MockHttpServletResponse()))
                .isTrue();
    }

    // ----- helpers -----

    private static TermsCatalog catalogAt(Instant now, LegalSettings settings) {
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties(CATALOG),
                settings,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    private static List<LegalVersion> realVersions() {
        return LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                .map(LoadedVersion::legal)
                .toList();
    }

    private static LegalVersion version(List<LegalVersion> versions, String name) {
        return versions.stream()
                .filter(item -> item.version().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the real catalog has no " + name));
    }

    private TermsAcceptanceService.Acceptance acceptance(String version) {
        return new TermsAcceptanceService.Acceptance(person, version, new IdempotencyKey(UUID.randomUUID()), "corr-1");
    }

    private TermsReacceptanceFilter filter(TermsCatalog catalog, Lookup lookup) {
        AuthContext auth = new AuthContext() {
            @Override
            public Principal current() {
                return Optional.of(person).orElseThrow(UnauthenticatedException::new);
            }

            @Override
            public Optional<Principal> optional() {
                return Optional.of(person);
            }
        };
        return new TermsReacceptanceFilter(
                auth,
                catalog,
                lookup,
                new ReacceptanceProperties(ALLOWED),
                new ProblemWriter(new ObjectMapper()),
                new NoEvents());
    }

    private static boolean run(TermsReacceptanceFilter filter, String method, String path, MockHttpServletResponse res)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        AtomicBoolean reached = new AtomicBoolean(false);
        filter.doFilter(request, res, new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse response) {
                reached.set(true);
                response.setStatus(200);
            }
        }));
        return reached.get();
    }

    /** Acceptances of the person of the test, by version. */
    private static final class Lookup implements TermsAcceptanceLookup {
        private final Set<String> accepted = new HashSet<>();

        @Override
        public boolean hasAccepted(UUID userId, UUID tenantId, String version) {
            return accepted.contains(version);
        }
    }

    private static final class NoEvents implements TermsEvents {
        @Override
        public void blocked() {}

        @Override
        public void accepted(TermsAcceptanceSource source) {}
    }

    /** Insert-only store in memory, with the uniqueness of (person, version). */
    private static final class InMemoryAcceptances implements TermsAcceptanceStore {
        private final List<NewAcceptance> rows = new ArrayList<>();

        @Override
        public boolean insertIfAbsent(NewAcceptance acceptance) {
            boolean present = rows.stream()
                    .anyMatch(row -> row.userId().equals(acceptance.userId())
                            && row.version().equals(acceptance.version()));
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
