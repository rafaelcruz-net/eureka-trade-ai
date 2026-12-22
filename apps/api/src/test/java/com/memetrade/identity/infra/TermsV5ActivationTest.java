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
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261221-site-comercial U2, Step 4, written BEFORE the texts of v5 (BR2.1, BR2.2, BR2.4, BR2.6, BR3.3).
 *
 * <ul>
 *   <li>The REAL catalog: v5 waits for the confirmation of the lawyer, so it is ignored on every date, is not listed
 *       and cannot be accepted, and v3 and then v4 stay in force.
 *   <li>A temporary COPY of it where v5 is reviewed and marked, the only way to see the change without a review that
 *       did not happen in the repository: before its date v4 stays with 22 rows, from its date v5 is in force with 23,
 *       and whoever accepted only v4 has to accept again, with the withdrawal still reachable.
 * </ul>
 */
@Tag("u2-legal-texts")
class TermsV5ActivationTest {

    private static final String CATALOG = "classpath:terms/";
    private static final List<String> FILES = List.of(
            "version.properties",
            "terms.txt",
            "terms-summary.txt",
            "risk-notice.txt",
            "privacy.txt",
            "privacy-summary.txt",
            "retention.tsv");
    private static final Instant V4_EFFECTIVE = Instant.parse("2027-01-01T00:00:00Z");
    private static final Instant V5_EFFECTIVE = Instant.parse("2027-06-01T00:00:00Z");
    private static final Instant JUST_BEFORE_V5 = Instant.parse("2027-05-31T23:59:59Z");
    private static final Instant AFTER_V5 = Instant.parse("2027-06-02T00:00:00Z");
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

    @TempDir
    Path dir;

    // ----- the real catalog: v5 in preparation -----

    @Test
    void v5IsInTheCatalogWithoutReviewAndWithoutTheMark() {
        LegalVersion v5 = LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                .map(LegalCatalogReader.LoadedVersion::legal)
                .filter(version -> version.version().equals("v5"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the real catalog has no v5"));

        assertThat(v5.markedCurrent()).isFalse();
        assertThat(v5.legacy()).isFalse();
        assertThat(v5.reviewed()).isFalse();
        assertThat(v5.legalReviewedAt()).isNull();
        assertThat(v5.legalReviewedBy()).isNull();
        assertThat(v5.effectiveAt()).isEqualTo(V5_EFFECTIVE);
    }

    @Test
    void v5IsIgnoredAsNotReviewedOnEveryDateAndTheVersionsBeforeItStayInForce() {
        assertNotReviewed(Instant.parse("2026-12-22T12:00:00Z"), "v3", List.of("v3", "v1"));
        assertNotReviewed(V4_EFFECTIVE, "v4", List.of("v4", "v3", "v1"));
        assertNotReviewed(AFTER_V5, "v4", List.of("v4", "v3", "v1"));
    }

    @Test
    void v5CannotBeAcceptedWhileItIsInPreparation() {
        InMemoryAcceptances store = new InMemoryAcceptances();
        TermsAcceptanceService service = service(catalog(CATALOG, AFTER_V5), store, AFTER_V5);

        assertRefused(service, "v5", "v4");
        assertThat(store.rows).isEmpty();
    }

    // ----- a copy of the catalog where v5 is approved -----

    @Test
    void oneSecondBeforeItsDateTheApprovedV5WaitsAndV4StaysWithTwentyTwoRows() throws IOException {
        TermsCatalog catalog = catalog(approvedV5(), JUST_BEFORE_V5);

        assertThat(catalog.current().version()).isEqualTo("v4");
        assertThat(catalog.active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(Tuple.tuple("v5", LegalActivation.FUTURE));
        assertThat(rows(catalog)).hasSize(22).doesNotContain(REQUEST_FOR_AN_INVITE);
    }

    @Test
    void fromItsDateTheApprovedV5IsInForceWithTwentyThreeRows() throws IOException {
        TermsCatalog catalog = catalog(approvedV5(), V5_EFFECTIVE);

        assertThat(catalog.current().version()).isEqualTo("v5");
        assertThat(catalog.active().history())
                .extracting(LegalVersion::version)
                .containsExactly("v5", "v4", "v3", "v1");
        assertThat(rows(catalog)).hasSize(23).endsWith(REQUEST_FOR_AN_INVITE);
    }

    /** BR2.6: the version is decided at start-up, so the deployment happens on the date or after it. */
    @Test
    void aCatalogStartedBeforeTheDateDoesNotChangeVersionByItself() throws IOException {
        MutableClock clock = new MutableClock(JUST_BEFORE_V5);
        TermsCatalog started = catalog(approvedV5(), clock);

        clock.set(AFTER_V5);

        assertThat(started.current().version()).isEqualTo("v4");
        assertThat(rows(started)).hasSize(22);
        assertThat(catalog(approvedV5(), clock).current().version())
                .as("a new start after the date")
                .isEqualTo("v5");
    }

    /** BR2.4 (team.md, mandatory risk test): both halves, the locked routes and the way out with the money. */
    @Test
    void whoAcceptedOnlyV4IsLockedAfterTheDateButStillReadsTheBotWalletAndWithdraws() throws Exception {
        TermsCatalog catalog = catalog(approvedV5(), V5_EFFECTIVE);
        TermsReacceptanceFilter filter = filterForWhoAccepted("v4", catalog);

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
    void afterTheDateTheAcceptanceOfV4IsRefusedAndTheOneOfV5IsRecorded() throws IOException {
        InMemoryAcceptances store = new InMemoryAcceptances();
        TermsAcceptanceService service = service(catalog(approvedV5(), V5_EFFECTIVE), store, V5_EFFECTIVE);

        assertRefused(service, "v4", "v5");
        assertThat(service.accept(acceptance("v5")).status().upToDate()).isTrue();
        assertThat(store.rows)
                .extracting(TermsAcceptanceStore.NewAcceptance::version)
                .containsExactly("v5");
    }

    // ----- helpers -----

    private static void assertNotReviewed(Instant now, String current, List<String> history) {
        TermsCatalog catalog = catalog(CATALOG, now);

        assertThat(catalog.current().version()).as(now.toString()).isEqualTo(current);
        assertThat(catalog.active().history())
                .as(now.toString())
                .extracting(LegalVersion::version)
                .containsExactlyElementsOf(history);
        assertThat(catalog.find("v5")).as(now.toString()).isEmpty();
        assertThat(catalog.active().ignored())
                .as(now.toString())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(Tuple.tuple("v5", LegalActivation.NOT_REVIEWED));
        assertThat(rows(catalog)).as(now.toString()).hasSize(22).doesNotContain(REQUEST_FOR_AN_INVITE);
    }

    private void assertRefused(TermsAcceptanceService service, String version, String current) {
        assertThatThrownBy(() -> service.accept(acceptance(version)))
                .isInstanceOfSatisfying(ApiException.class, refused -> {
                    assertThat(refused.code()).isEqualTo(ErrorCode.TERMS_VERSION_OUTDATED);
                    assertThat(refused.extensions()).containsEntry("currentVersion", current);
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

    /**
     * The real catalog copied to the temporary folder, where the mark moves from v4 to v5 and v5 has a review. This
     * review exists only in this folder: the repository never says that a version was reviewed when it was not (BR2.3).
     */
    private String approvedV5() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        for (String version : List.of("v1", "v2", "v3", "v4", "v5")) {
            Path folder = Files.createDirectories(dir.resolve(version));
            for (String name : FILES) {
                Resource source = resolver.getResource(CATALOG + version + "/" + name);
                if (source.exists()) {
                    try (InputStream in = source.getInputStream()) {
                        Files.write(folder.resolve(name), in.readAllBytes());
                    }
                }
            }
        }
        rewrite("v4", "current=true", "current=false");
        rewrite("v5", "current=false", "current=true\nlegalReviewedAt=2027-05-01\nlegalReviewedBy=Test reviewer");
        return dir.toUri().toString();
    }

    private void rewrite(String version, String from, String to) throws IOException {
        Path file = dir.resolve(version).resolve("version.properties");
        String text = Files.readString(file, StandardCharsets.ISO_8859_1);
        String line = "\n" + from + "\n";
        assertThat(text).as(version).containsOnlyOnce(line);
        Files.writeString(file, text.replace(line, "\n" + to + "\n"), StandardCharsets.ISO_8859_1);
    }

    private static TermsCatalog catalog(String location, Instant now) {
        return catalog(location, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static TermsCatalog catalog(String location, Clock clock) {
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties(location),
                LegalSettings.defaults(),
                clock);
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
