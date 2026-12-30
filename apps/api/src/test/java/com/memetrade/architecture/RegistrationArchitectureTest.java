package com.memetrade.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.identity.domain.account.GuestAccountRepository;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.identity.domain.registration.CpfProtector;
import com.memetrade.identity.domain.registration.RegistrationService;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.infra.cpf.CpfVault;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 261229-cadastro-usuario U1 (BR2.6, BR3.3, NFR1.5, NFR2.7, NFR11.1; SD-3, SD-7; team.md module boundaries): who may
 * read the digits of a CPF, who may read the registrations and what the domain of the registration depends on.
 */
class RegistrationArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    /** NFR1.5: the digits leave {@link Cpf} only for the vault. */
    static final ArchRule ONLY_THE_VAULT_READS_THE_DIGITS = noClasses()
            .that()
            .doNotBelongToAnyOf(CpfVault.class)
            .should()
            .callMethod(Cpf.class, "revealForProtection")
            .because("only CpfVault reads the 11 digits (SD-3)");

    /** SD-3: no route encrypts, decrypts or marks a CPF. */
    static final ArchRule NO_CONTROLLER_REACHES_THE_VAULT = noClasses()
            .that()
            .areAnnotatedWith(RestController.class)
            .should()
            .dependOnClassesThat()
            .belongToAnyOf(CpfVault.class, CpfProtector.class)
            .because("a controller never reaches the encryption of the CPF (SD-3)");

    /** SD-1, NFR1.6: the check before the signature cannot know what is stored, so it cannot tell who has an account. */
    static final ArchRule THE_CHECK_NEVER_REACHES_WHAT_IS_STORED = noClasses()
            .that()
            .haveSimpleName("RegistrationCheckController")
            .should()
            .dependOnClassesThat()
            .belongToAnyOf(
                    RegistrationStore.class,
                    RegistrationService.class,
                    InviteRepository.class,
                    GuestAccountRepository.class,
                    CpfVault.class,
                    CpfProtector.class)
            .orShould()
            .dependOnClassesThat()
            .resideInAnyPackage("java.sql..", "org.springframework.jdbc..")
            .because("the check of a registration never says whether a CPF has an account (SD-1)");

    /** NFR11.1: the rules run without Spring, web or database. */
    static final ArchRule THE_DOMAIN_IS_PURE = noClasses()
            .that()
            .resideInAPackage("com.memetrade.identity.domain.registration..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "org.springframework..",
                    "jakarta..",
                    "java.sql..",
                    "javax.sql..",
                    "com.fasterxml..",
                    "com.memetrade.identity.infra..",
                    "com.memetrade.identity.web..",
                    "com.memetrade.shared.web..",
                    "com.memetrade.shared.error..")
            .because("the domain of the registration depends on no framework, web class or database");

    @Test
    void onlyTheVaultReadsTheDigits() {
        ONLY_THE_VAULT_READS_THE_DIGITS.check(PRODUCTION);
    }

    @Test
    void noControllerReachesTheVault() {
        NO_CONTROLLER_REACHES_THE_VAULT.check(PRODUCTION);
    }

    @Test
    void theCheckNeverReachesWhatIsStored() {
        THE_CHECK_NEVER_REACHES_WHAT_IS_STORED.check(PRODUCTION);
    }

    @Test
    void theDomainOfTheRegistrationIsPure() {
        THE_DOMAIN_IS_PURE.check(PRODUCTION);
    }

    @Test
    void theRulesDetectAReaderOfTheDigitsAndAControllerWithTheVault() {
        JavaClasses violations = new ClassFileImporter().importClasses(ForbiddenController.class);

        assertThatThrownBy(() -> ONLY_THE_VAULT_READS_THE_DIGITS.check(violations))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ForbiddenController");
        assertThatThrownBy(() -> NO_CONTROLLER_REACHES_THE_VAULT.check(violations))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ForbiddenController");
    }

    /** Test-only violation; the profile is never active, so no context of the suite registers it. */
    @RestController
    @Profile("archunit-sample-never-active")
    static class ForbiddenController {
        private final CpfProtector protector;

        ForbiddenController(CpfProtector protector) {
            this.protector = protector;
        }

        String digits(Cpf cpf) {
            return protector + cpf.revealForProtection();
        }
    }
}
