package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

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
import com.memetrade.identity.domain.registration.RegistrationEvents;
import com.memetrade.identity.domain.registration.RegistrationStore;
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
import com.memetrade.testsupport.AbstractPostgresIT;
import com.memetrade.testsupport.RecordingAuditPublisher;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 261229-cadastro-usuario U3, Step 4 (AC8.1.1, AC8.1.2; NFR2.5, SD-3).
 *
 * <ul>
 *   <li>The REAL catalog: v6 waits for the lawyer, so it is ignored on every date, is not listed and cannot be
 *       accepted, v5 stays in force, and the api outside the test profile does not start with the registration on.
 *   <li>A temporary COPY of it where v6 is reviewed and marked, the only way to see the change without a review that
 *       did not happen in the repository: from its date v6 is in force with 28 rows, and whoever accepted only v5 has to
 *       accept again, with the reading of the bot wallet and the withdrawal still reachable.
 * </ul>
 */
@Tag("u3-publication-readiness")
class TermsV6ActivationTest {

    private static final String CATALOG = "classpath:terms/";
    private static final List<String> FILES = List.of(
            "version.properties",
            "terms.txt",
            "terms-summary.txt",
            "risk-notice.txt",
            "privacy.txt",
            "privacy-summary.txt",
            "retention.tsv");
    private static final Instant TODAY = Instant.parse("2026-12-30T12:00:00Z");
    private static final Instant V6_EFFECTIVE = Instant.parse("2027-06-01T00:00:00Z");
    private static final Instant JUST_BEFORE_V6 = Instant.parse("2027-05-31T23:59:59Z");
    private static final Instant LONG_AFTER_V6 = Instant.parse("2031-01-01T00:00:00Z");
    private static final String REGISTRATION = "Cadastro (nome, e-mail, país, data de nascimento e CPF)";
    private static final String WITHDRAWAL = "/api/v1/real/bot-wallet/withdrawals/0b8f0d4e-6d7e-4a43-9a3c-2a8f51f0c001";
    private static final List<String> ALLOWED = List.of(
            "/api/v1/legal/",
            "/api/v1/terms/acceptances",
            "/api/v1/account",
            "/api/v1/auth/logout",
            "/api/v1/auth/refresh",
            "/api/v1/privacy/");

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RegistrationProperties.class)
    static class Settings {}

    @TempDir
    private Path dir;

    private final Principal person = new Principal(UUID.randomUUID(), UUID.randomUUID(), Role.BETA_USER);

    // ----- the real catalog -----

    @Test
    void v6IsInTheCatalogWithoutReviewAndWithoutTheMark() {
        LegalVersion v6 = LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), CATALOG).stream()
                .map(LegalCatalogReader.LoadedVersion::legal)
                .filter(version -> version.version().equals("v6"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("the real catalog has no v6"));

        assertThat(v6.markedCurrent()).isFalse();
        assertThat(v6.legacy()).isFalse();
        assertThat(v6.reviewed()).isFalse();
        assertThat(v6.legalReviewedAt()).isNull();
        assertThat(v6.legalReviewedBy()).isNull();
        assertThat(v6.effectiveAt()).isEqualTo(V6_EFFECTIVE);
    }

    @Test
    void v6IsIgnoredAsNotReviewedOnEveryDateAndV5StaysInForce() {
        for (Instant now : List.of(TODAY, V6_EFFECTIVE, LONG_AFTER_V6)) {
            TermsCatalog catalog = catalog(CATALOG, now);

            assertThat(catalog.current().version()).as(now.toString()).isEqualTo("v5");
            assertThat(catalog.active().history())
                    .as(now.toString())
                    .extracting(LegalVersion::version)
                    .containsExactly("v5", "v3", "v1");
            assertThat(catalog.find("v6")).as(now.toString()).isEmpty();
            assertThat(catalog.active().ignored())
                    .as(now.toString())
                    .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                    .contains(Tuple.tuple("v6", LegalActivation.NOT_REVIEWED));
            assertThat(rows(catalog)).as(now.toString()).hasSize(23).doesNotContain(REGISTRATION);
        }
    }

    @Test
    void v6CannotBeAcceptedWhileItIsInPreparation() {
        InMemoryAcceptances store = new InMemoryAcceptances();
        TermsAcceptanceService service = service(catalog(CATALOG, LONG_AFTER_V6), store, LONG_AFTER_V6);

        assertRefused(service, "v6", "v5");
        assertThat(store.rows).isEmpty();
    }

    /** AC8.1.2: with the texts of the repository as they are, the registration cannot be turned on in production. */
    @Test
    void theApiWithTheRegistrationOnStartsOnlyWhereV6IsInForce() throws IOException {
        registrationOn(catalog(CATALOG, LONG_AFTER_V6)).run(context -> assertThat(context)
                .hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageStartingWith("MEMETRADE_REGISTRATION_ENABLED ")
                .hasMessageContaining("v6")
                .hasMessageContaining("v5"));

        String approved = approvedV6();
        registrationOn(catalog(approved, JUST_BEFORE_V6))
                .run(context -> assertThat(context).hasFailed());
        registrationOn(catalog(approved, V6_EFFECTIVE))
                .run(context -> assertThat(context).hasNotFailed());
    }

    // ----- a copy of the catalog where v6 is approved -----

    /**
     * v4 is reviewed and dated 2027-01-01, and only the mark of v5 (an earlier date) keeps it out. When the mark goes to
     * a v6 of a later date, the rule of LegalActivation lets v4 back: it is the one in force until the date of v6, and
     * stays in the history afterwards, though nobody ever used it. This test pins that, so the change that puts v6 in
     * force does not meet it by surprise: docs/api/u1-legal-documents.md says what to decide first.
     */
    @Test
    void theApprovedV6WaitsForItsDateAndThenIsInForceWithTwentyEightRows() throws IOException {
        String approved = approvedV6();

        TermsCatalog before = catalog(approved, JUST_BEFORE_V6);
        assertThat(before.current().version())
                .as("v4, not v5: never mark v6 before its date")
                .isEqualTo("v4");
        assertThat(before.active().ignored())
                .extracting(IgnoredVersion::version, IgnoredVersion::reason)
                .contains(Tuple.tuple("v6", LegalActivation.FUTURE));
        assertThat(rows(before)).doesNotContain(REGISTRATION);

        TermsCatalog after = catalog(approved, V6_EFFECTIVE);
        assertThat(after.current().version()).isEqualTo("v6");
        assertThat(after.active().history())
                .extracting(LegalVersion::version)
                .containsExactly("v6", "v4", "v5", "v3", "v1");
        assertThat(rows(after)).hasSize(28).contains(REGISTRATION);
    }

    /** team.md, mandatory risk test: both halves, the locked routes and the way out with the money. */
    @Test
    void whoAcceptedOnlyV5IsLockedAfterTheDateButStillReadsTheBotWalletAndWithdraws() throws Exception {
        TermsCatalog catalog = catalog(approvedV6(), V6_EFFECTIVE);
        TermsReacceptanceFilter filter = filterForWhoAccepted("v5", catalog);

        for (String path : List.of("/api/v1/bots", "/api/v1/scanner/tokens", "/api/v1/real/orders")) {
            MockHttpServletResponse locked = new MockHttpServletResponse();
            assertThat(run(filter, "GET", path, locked)).as(path).isFalse();
            assertThat(locked.getStatus()).as(path).isEqualTo(403);
            JsonNode problem = new ObjectMapper().readTree(locked.getContentAsString());
            assertThat(problem.get("code").asText()).isEqualTo("TERMS_REACCEPTANCE_REQUIRED");
            assertThat(problem.get("currentVersion").asText()).isEqualTo("v6");
        }

        assertThat(run(filter, "GET", "/api/v1/real/bot-wallet", new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filter, "POST", "/api/v1/real/bot-wallet/withdrawals", new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filter, "GET", WITHDRAWAL, new MockHttpServletResponse()))
                .isTrue();
        assertThat(run(filterForWhoAccepted("v6", catalog), "GET", "/api/v1/bots", new MockHttpServletResponse()))
                .as("after the new acceptance")
                .isTrue();
    }

    @Test
    void afterTheDateTheAcceptanceOfV5IsRefusedAndTheOneOfV6IsRecorded() throws IOException {
        InMemoryAcceptances store = new InMemoryAcceptances();
        TermsAcceptanceService service = service(catalog(approvedV6(), V6_EFFECTIVE), store, V6_EFFECTIVE);

        assertRefused(service, "v5", "v6");
        assertThat(service.accept(acceptance("v6")).status().upToDate()).isTrue();
        assertThat(store.rows)
                .extracting(TermsAcceptanceStore.NewAcceptance::version)
                .containsExactly("v6");
    }

    // ----- helpers -----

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

    /** The api outside the test profile, with the registration on and its keys (test values of RegistrationStartupTest). */
    private static ApplicationContextRunner registrationOn(TermsCatalog catalog) {
        return RegistrationStartupTest.withWhatTheCompletionNeeds(new ApplicationContextRunner())
                .withUserConfiguration(Settings.class, RegistrationConfig.class)
                .withBean(TermsCatalog.class, () -> catalog)
                .withBean(Clock.class, Clock::systemUTC)
                .withBean(SecureRandom.class, SecureRandom::new)
                .withBean(RegistrationEvents.class, () -> mock(RegistrationEvents.class))
                .withBean(RegistrationStore.class, () -> mock(RegistrationStore.class))
                .withPropertyValues(
                        "memetrade.registration.enabled=true",
                        "memetrade.registration.request-digest-hmac-key="
                                + testKey("test-only-request-digest-key-0001"),
                        "memetrade.registration.cpf-key=" + testKey("test-only-cpf-encryption-key-002"),
                        "memetrade.registration.cpf-hmac-key=" + testKey("test-only-cpf-fingerprint-key-003"),
                        "memetrade.auth.access-token-signing-key=" + AbstractPostgresIT.TEST_SIGNING_KEY,
                        "memetrade.audit.wallet-hmac-key=test-only-wallet-hmac-key-not-a-secret-0000");
    }

    /** A test key made from a readable text, so no file holds anything that looks like a real one. */
    private static String testKey(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * The real catalog copied to the temporary folder, where the mark moves from v5 to v6 and v6 has a review. This
     * review exists only in this folder: the repository never says that a version was reviewed when it was not.
     */
    private String approvedV6() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        for (String version : List.of("v1", "v2", "v3", "v4", "v5", "v6")) {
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
        rewrite("v5", "current=true", "current=false");
        rewrite("v6", "current=false", "current=true\nlegalReviewedAt=2027-05-01\nlegalReviewedBy=Test reviewer");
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
        return new TermsCatalog(
                new PathMatchingResourcePatternResolver(),
                new TermsProperties(location),
                LegalSettings.defaults(),
                Clock.fixed(now, ZoneOffset.UTC));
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
        private final List<NewAcceptance> rows = new ArrayList<>();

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
