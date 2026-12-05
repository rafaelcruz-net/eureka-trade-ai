package com.memetrade.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.architecture.u5admin.CrossTenantReadSample;
import com.memetrade.bots.api.DiscoveryUsage;
import com.memetrade.discovery.archsample.DiscoveryReadsBotsSample;
import com.memetrade.identity.api.FirstLogin;
import com.memetrade.ledger.api.PaperFirstOrder;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Step 11 of 261201-bot-delete-discovery U5 (NFR3.5, NFR3.13; security-design.md SD-2, SD-7; logical-components.md
 * "Arestas novas entre módulos"). On the compiled production classes:
 *
 * <ol>
 *   <li>the three reads ACROSS the tenants ({@link DiscoveryUsage}, {@link FirstLogin}, {@link PaperFirstOrder}) are
 *       used only by {@code com.memetrade.administration} (their implementations aside);
 *   <li>the discovery depends only on itself, on {@code audit.api} and {@code riskassessment.api} (the two new edges of
 *       the U5), on {@code identity.api} (the route of the U1) and on {@code shared}: never on the bots (ADR-005);
 *   <li>no source of {@code discovery.infra} holds an UPDATE or a DELETE of {@code default_filter_version}.
 * </ol>
 *
 * Each rule is proven on a sample made to break it.
 */
@Tag("u5-admin-filter")
class U5AdminFilterArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    private static final List<Class<?>> CROSS_TENANT_READS =
            List.of(DiscoveryUsage.class, FirstLogin.class, PaperFirstOrder.class);

    static final ArchRule ONLY_THE_ADMINISTRATION_READS_ACROSS_TENANTS = noClasses()
            .that()
            .resideOutsideOfPackage("com.memetrade.administration..")
            .and(new DescribedPredicate<JavaClass>("are not one of the reads or its implementation") {
                @Override
                public boolean test(JavaClass type) {
                    return CROSS_TENANT_READS.stream()
                            .noneMatch(read -> type.getName().startsWith(read.getName()) || type.isAssignableTo(read));
                }
            })
            .should()
            .dependOnClassesThat(
                    new DescribedPredicate<JavaClass>("are DiscoveryUsage, FirstLogin or PaperFirstOrder") {
                        @Override
                        public boolean test(JavaClass type) {
                            return CROSS_TENANT_READS.stream()
                                    .anyMatch(read -> type.getName().startsWith(read.getName()));
                        }
                    })
            .because("the reads across the tenants serve only the administrator (security-design.md SD-7, NFR3.13)");

    static final ArchRule THE_DISCOVERY_REACHES_ONLY_ITS_EDGES = noClasses()
            .that()
            .resideInAPackage("com.memetrade.discovery..")
            .should()
            .dependOnClassesThat(
                    new DescribedPredicate<JavaClass>("are of a module outside the edges of the discovery") {
                        @Override
                        public boolean test(JavaClass type) {
                            String name = type.getName();
                            return name.startsWith("com.memetrade.")
                                    && Stream.of(
                                                    "com.memetrade.discovery.",
                                                    "com.memetrade.audit.api.",
                                                    "com.memetrade.riskassessment.api.",
                                                    "com.memetrade.identity.api.",
                                                    "com.memetrade.shared.")
                                            .noneMatch(name::startsWith);
                        }
                    })
            .because("the discovery reads the risk limit and writes its audit, and never reaches the bots (ADR-005)");

    @Test
    void onlyTheAdministrationUsesTheReadsAcrossTheTenants() {
        ONLY_THE_ADMINISTRATION_READS_ACROSS_TENANTS.check(PRODUCTION);
    }

    @Test
    void aCallerOutsideTheAdministrationBreaksTheRule() {
        JavaClasses sample = new ClassFileImporter().importClasses(CrossTenantReadSample.class);

        assertThatThrownBy(() -> ONLY_THE_ADMINISTRATION_READS_ACROSS_TENANTS.check(sample))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("CrossTenantReadSample");
    }

    @Test
    void theDiscoveryDependsOnlyOnAuditApiRiskAssessmentApiIdentityApiAndShared() {
        THE_DISCOVERY_REACHES_ONLY_ITS_EDGES.check(PRODUCTION);
    }

    @Test
    void aDiscoveryClassThatReadsTheBotsBreaksTheRule() {
        JavaClasses sample = new ClassFileImporter().importClasses(DiscoveryReadsBotsSample.class);

        assertThatThrownBy(() -> THE_DISCOVERY_REACHES_ONLY_ITS_EDGES.check(sample))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("DiscoveryReadsBotsSample");
    }

    @Test
    void noSourceOfTheDiscoveryInfrastructureUpdatesOrDeletesAVersion() {
        assertThat(versionWriters(Path.of("src", "main", "java", "com", "memetrade", "discovery", "infra")))
                .isEmpty();
    }

    @Test
    void aSourceWithAnUpdateOfAVersionBreaksTheRule() {
        assertThat(versionWriters(Path.of("src", "test", "java", "com", "memetrade", "discovery", "archsample")))
                .singleElement()
                .asString()
                .endsWith("VersionWriterSample.java");
    }

    private static final Pattern WRITE = Pattern.compile(
            "update\\s+default_filter_version|delete\\s+from\\s+default_filter_version|truncate\\s+default_filter_version");

    /** The sources under {@code root} whose CODE (comments removed) updates, deletes or truncates the versions. */
    static List<Path> versionWriters(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> WRITE.matcher(code(path)).find())
                    .toList();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    private static String code(Path file) {
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            return text.replaceAll("(?s)/\\*.*?\\*/", "")
                    .replaceAll("(?m)^\\s*//.*$", "")
                    .toLowerCase(Locale.ROOT);
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }
}
