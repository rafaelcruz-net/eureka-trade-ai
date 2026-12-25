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
 * 261221-site-comercial U6, Step 4 (team.md module boundaries; SD-9): the count of visits uses only the shared package
 * and the public interfaces of the other modules, they reach it only through {@code sitevisits.api}, and it and the
 * waitlist do not know each other.
 */
class SiteVisitsArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    static final ArchRule IT_USES_ONLY_SHARED_AND_PUBLIC_APIS = classes()
            .that()
            .resideInAPackage("com.memetrade.sitevisits..")
            .should()
            .onlyDependOnClassesThat()
            .resideInAnyPackage(
                    "com.memetrade.sitevisits..",
                    "com.memetrade.shared..",
                    "com.memetrade..api..",
                    "java..",
                    "org.springframework..",
                    "org.slf4j..",
                    "io.micrometer..",
                    "jakarta.servlet..",
                    "io.swagger.v3.oas.annotations..")
            .because("the count of visits reads no table, repository or internal class of another module");

    static final ArchRule OTHERS_USE_ONLY_ITS_PUBLIC_API = noClasses()
            .that()
            .resideOutsideOfPackage("com.memetrade.sitevisits..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.memetrade.sitevisits.domain..",
                    "com.memetrade.sitevisits.infra..",
                    "com.memetrade.sitevisits.web..")
            .because("another module reads the visits only through sitevisits.api");

    static final ArchRule IT_AND_THE_WAITLIST_ARE_STRANGERS = noClasses()
            .that()
            .resideInAPackage("com.memetrade.sitevisits..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.memetrade.waitlist..")
            .because("only the summary of the administration reads the two, through their public interfaces");

    @Test
    void theVisitsDependOnlyOnSharedAndOnPublicApis() {
        IT_USES_ONLY_SHARED_AND_PUBLIC_APIS.check(PRODUCTION);
    }

    @Test
    void otherModulesReachOnlyThePublicApiOfTheVisits() {
        OTHERS_USE_ONLY_ITS_PUBLIC_API.check(PRODUCTION);
    }

    @Test
    void theVisitsAndTheWaitlistDoNotKnowEachOther() {
        IT_AND_THE_WAITLIST_ARE_STRANGERS.check(PRODUCTION);
        noClasses()
                .that()
                .resideInAPackage("com.memetrade.waitlist..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("com.memetrade.sitevisits..")
                .check(PRODUCTION);
    }

    @Test
    void theSecondRuleDetectsAReachIntoTheVisits() {
        // The base class of the integration tests resets the limiter, which production code of another module may not
        // do.
        JavaClasses probe = new ClassFileImporter().importClasses(com.memetrade.testsupport.AbstractPostgresIT.class);

        assertThatThrownBy(() -> OTHERS_USE_ONLY_ITS_PUBLIC_API.check(probe)).isInstanceOf(AssertionError.class);
    }
}
