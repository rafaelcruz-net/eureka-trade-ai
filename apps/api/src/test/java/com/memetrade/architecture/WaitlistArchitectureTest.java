package com.memetrade.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

/**
 * 261221-site-comercial U1, Step 13 (team.md module boundaries): the waitlist uses only the shared package and the public
 * interfaces of the other modules, and they reach it only through {@code waitlist.api}.
 */
class WaitlistArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    static final ArchRule IT_USES_ONLY_SHARED_AND_PUBLIC_APIS = classes()
            .that()
            .resideInAPackage("com.memetrade.waitlist..")
            .should()
            .onlyDependOnClassesThat()
            .resideInAnyPackage(
                    "com.memetrade.waitlist..",
                    "com.memetrade.shared..",
                    "com.memetrade..api..",
                    "java..",
                    "org.springframework..",
                    "org.slf4j..",
                    "net.javacrumbs.shedlock..",
                    "io.micrometer..",
                    "com.fasterxml.jackson..",
                    "jakarta.servlet..",
                    "io.swagger.v3.oas.annotations..")
            .because("the waitlist reads no table, repository or internal class of another module");

    static final ArchRule OTHERS_USE_ONLY_ITS_PUBLIC_API = noClasses()
            .that()
            .resideOutsideOfPackage("com.memetrade.waitlist..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.memetrade.waitlist.domain..",
                    "com.memetrade.waitlist.infra..",
                    "com.memetrade.waitlist.web..",
                    "com.memetrade.waitlist.loadtest..")
            .because("another module reads the waitlist only through waitlist.api");

    @Test
    void theWaitlistDependsOnlyOnSharedAndOnPublicApis() {
        IT_USES_ONLY_SHARED_AND_PUBLIC_APIS.check(PRODUCTION);
    }

    @Test
    void otherModulesReachOnlyThePublicApiOfTheWaitlist() {
        OTHERS_USE_ONLY_ITS_PUBLIC_API.check(PRODUCTION);
    }

    @Test
    void theSecondRuleDetectsAReachIntoTheWaitlist() {
        // The base class of the integration tests resets the limiter, which production code of another module may not
        // do.
        JavaClasses probe = new ClassFileImporter().importClasses(com.memetrade.testsupport.AbstractPostgresIT.class);

        assertThatThrownBy(() -> OTHERS_USE_ONLY_ITS_PUBLIC_API.check(probe)).isInstanceOf(AssertionError.class);
    }
}
