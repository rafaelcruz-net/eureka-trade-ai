package com.memetrade.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.administration.application.ChangeAccountBlock;
import com.memetrade.administration.infra.KillSwitchApplier;
import com.memetrade.bots.api.AccountBotRelease;
import com.memetrade.bots.api.BotAdministration;
import com.memetrade.feedback.infra.FeedbackPurgeJob;
import com.memetrade.feedback.infra.FeedbackRetentionDataSource;
import com.memetrade.feedback.infra.FeedbackRetentionDataSourceConfig;
import com.memetrade.shared.config.ProcessRole;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Passo 15 of U8 (security-design.md "Separação de papéis", logical-components.md "Isolamento", team.md module
 * boundaries, project.md): rules of the Administration and Feedback modules on the compiled production classes.
 */
@Tag("u8")
class U8ArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    private static final String[] U8 = {"com.memetrade.administration..", "com.memetrade.feedback.."};

    /**
     * AC7.4.2, BR4.1: the administration never reaches the ledger, the P&L or the PAPER execution.
     *
     * <p>ONE narrow exception, a decision of the founder in 261201-bot-delete-discovery U5 (Code Generation plan,
     * "Decisões levadas das revisões e do fundador", item 3): {@code com.memetrade.ledger.api.PaperFirstOrder}, which
     * gives only the date of the first executed PAPER order of each bot, for the goals of the beta (NFR11.2). Every
     * other class of the ledger, the P&L and the decision stays forbidden to the administration
     * ({@code onlyPaperFirstOrderOfTheLedgerIsAllowed} proves it on sample classes).
     */
    static final ArchRule NO_LEDGER_PNL_OR_PAPER = noClasses()
            .that()
            .resideInAnyPackage(U8)
            .should()
            .dependOnClassesThat(
                    new DescribedPredicate<JavaClass>(
                            "reside in the ledger, the P&L or the decision, other than ledger.api.PaperFirstOrder") {
                        @Override
                        public boolean test(JavaClass type) {
                            String name = type.getName();
                            boolean guarded = name.startsWith("com.memetrade.ledger.")
                                    || name.startsWith("com.memetrade.pnl.")
                                    || name.startsWith("com.memetrade.decision.");
                            return guarded && !name.equals(PAPER_FIRST_ORDER);
                        }
                    })
            .because("the administrator never reads the ledger, the P&L or a trade of a person (AC7.4.2); the only"
                    + " exception is the date of the first executed PAPER order (decision of the founder, U5)");

    /** The single type of the ledger the administration may use (decision of the founder, 261201 U5). */
    static final String PAPER_FIRST_ORDER = "com.memetrade.ledger.api.PaperFirstOrder";

    /** team.md: a module talks to another one only through its public interface, never its internals. */
    static final ArchRule ONLY_PUBLIC_INTERFACES_OF_OTHER_MODULES = noClasses()
            .that()
            .resideInAnyPackage(U8)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.memetrade.bots.application..",
                    "com.memetrade.bots.domain..",
                    "com.memetrade.bots.infra..",
                    "com.memetrade.riskcontrol.domain..",
                    "com.memetrade.riskcontrol.infra..",
                    "com.memetrade.audit.domain..",
                    "com.memetrade.audit.infra..",
                    "com.memetrade.marketdata.domain..",
                    "com.memetrade.marketdata.infra..",
                    "com.memetrade.identity.domain..",
                    "com.memetrade.identity.infra..",
                    "com.memetrade.identity.web..",
                    // 261221-site-comercial U6 (SD-9): the summary of the site reads the two totals.
                    "com.memetrade.sitevisits.domain..",
                    "com.memetrade.sitevisits.infra..",
                    "com.memetrade.sitevisits.web..",
                    "com.memetrade.waitlist.domain..",
                    "com.memetrade.waitlist.infra..",
                    "com.memetrade.waitlist.web..")
            .because("U8 uses only bots.api, riskcontrol.api, audit.api, marketdata.api, identity.api, sitevisits.api"
                    + " and waitlist.api (C16, C17; 261221-site-comercial C5, C10)");

    /** BR2.8: only the applier calls the system pause of U5, always under the apply lock. */
    static final ArchRule ONLY_THE_APPLIER_PAUSES_THE_SYSTEM = noClasses()
            .that()
            .doNotHaveFullyQualifiedName(KillSwitchApplier.class.getName())
            .and()
            .resideOutsideOfPackage("com.memetrade.bots..")
            .should()
            .accessTargetWhere(new DescribedPredicate<JavaAccess<?>>("BotAdministration.apply/liftSystemPause") {
                @Override
                public boolean test(JavaAccess<?> access) {
                    return access.getTargetOwner().isAssignableTo(BotAdministration.class)
                            && (access.getName().equals("applySystemPause")
                                    || access.getName().equals("liftSystemPause"));
                }
            })
            .because("the order of BR2.8 holds only if every call goes through the apply lock");

    /** project.md: no floating point anywhere in U8 (counts, versions and limits are integers). */
    static final ArchRule NO_FLOATING_POINT = fields().that()
            .areDeclaredInClassesThat()
            .resideInAnyPackage(U8)
            .should()
            .notHaveRawType(double.class)
            .andShould()
            .notHaveRawType(float.class)
            .andShould()
            .notHaveRawType(Double.class)
            .andShould()
            .notHaveRawType(Float.class);

    /** project.md: the Solana SDK lives only in test code; production verifies Ed25519 natively. */
    static final ArchRule NO_SOLANA_SDK = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.p2p.solanaj..", "org.bitcoinj..", "org.sol4k..", "software.sava..")
            .because("the Solana SDK and key libraries are test-only (project.md)");

    /** NFR6.2: the retention pool reaches only the purge. */
    static final ArchRule RETENTION_POOL_ONLY_IN_THE_PURGE = noClasses()
            .that()
            .doNotHaveFullyQualifiedName(FeedbackPurgeJob.class.getName())
            .and()
            .doNotHaveFullyQualifiedName(FeedbackRetentionDataSourceConfig.class.getName())
            .and()
            .doNotHaveFullyQualifiedName(FeedbackRetentionDataSource.class.getName())
            .should()
            .dependOnClassesThat()
            .areAssignableTo(FeedbackRetentionDataSource.class)
            .because("the retention login deletes comments; only the purge receives it");

    /** logical-components.md: the worker runs nothing of U8; every job of U8 carries @ProcessRole(API). */
    static final ArchRule JOBS_ONLY_IN_THE_API = classes()
            .that()
            .resideInAnyPackage(U8)
            .and(new DescribedPredicate<JavaClass>("run on their own (@Scheduled or ApplicationReadyEvent)") {
                @Override
                public boolean test(JavaClass type) {
                    return type.getMethods().stream()
                            .anyMatch(method -> method.isAnnotatedWith(
                                            org.springframework.scheduling.annotation.Scheduled.class)
                                    || method.isAnnotatedWith(org.springframework.context.event.EventListener.class));
                }
            })
            .should(apiRole());

    @Test
    void theAdministrationAndTheFeedbackNeverReachTheLedgerThePnlOrThePaperExecution() {
        NO_LEDGER_PNL_OR_PAPER.check(PRODUCTION);
    }

    /**
     * 261201-bot-delete-discovery U5 (decision of the founder): the exception is narrow. A sample of the administration
     * that uses only {@code PaperFirstOrder} passes; samples that reach another type of {@code ledger.api}, the P&L or
     * the decision break the rule.
     */
    @Test
    void onlyPaperFirstOrderOfTheLedgerIsAllowed() {
        JavaClasses allowed = new ClassFileImporter()
                .importClasses(com.memetrade.administration.archsample.PaperFirstOrderOnlySample.class);
        NO_LEDGER_PNL_OR_PAPER.check(allowed);

        for (Class<?> sample : List.of(
                com.memetrade.administration.archsample.LedgerReadModelSample.class,
                com.memetrade.administration.archsample.PnlSample.class,
                com.memetrade.administration.archsample.DecisionSample.class)) {
            JavaClasses forbidden = new ClassFileImporter().importClasses(sample);
            assertThatThrownBy(() -> NO_LEDGER_PNL_OR_PAPER.check(forbidden))
                    .as(sample.getSimpleName())
                    .isInstanceOf(AssertionError.class)
                    .hasMessageContaining(sample.getSimpleName());
        }
    }

    /** 261229-cadastro-usuario U7 (SD-2, BR2.4): one use case has the transaction in which an unblock pauses the bots. */
    static final ArchRule ONLY_THE_UNBLOCK_RELEASES_THE_BOTS = noClasses()
            .that()
            .resideOutsideOfPackage("com.memetrade.bots..")
            .and()
            .doNotBelongToAnyOf(ChangeAccountBlock.class)
            .should()
            .dependOnClassesThat()
            .areAssignableTo(AccountBotRelease.class)
            .because(
                    "the release needs the account already held and the block already deleted in the same transaction");

    @Test
    void onlyTheUnblockReleasesTheBots() throws ClassNotFoundException {
        ONLY_THE_UNBLOCK_RELEASES_THE_BOTS.check(PRODUCTION);
        JavaClasses testOnly = new ClassFileImporter()
                .importClasses(Class.forName("com.memetrade.administration.AccountBotReleaseIT"));
        assertThatThrownBy(() -> ONLY_THE_UNBLOCK_RELEASES_THE_BOTS.check(testOnly))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("AccountBotRelease");
    }

    @Test
    void theyUseOnlyThePublicInterfacesOfTheOtherModules() {
        ONLY_PUBLIC_INTERFACES_OF_OTHER_MODULES.check(PRODUCTION);
    }

    @Test
    void onlyTheApplierCallsTheSystemPauseOfU5() {
        ONLY_THE_APPLIER_PAUSES_THE_SYSTEM.check(PRODUCTION);
    }

    @Test
    void noFloatingPointInU8() {
        NO_FLOATING_POINT.check(PRODUCTION);
    }

    @Test
    void noSolanaSdkInProduction() {
        NO_SOLANA_SDK.check(PRODUCTION);
    }

    @Test
    void theRetentionPoolReachesOnlyThePurge() {
        RETENTION_POOL_ONLY_IN_THE_PURGE.check(PRODUCTION);
    }

    @Test
    void everyJobOfU8RunsOnlyInTheApi() {
        JOBS_ONLY_IN_THE_API.check(PRODUCTION);
    }

    /** team.md: no module reads the tables of another; U8 names only its own tables (and none of identity). */
    @Test
    void noU8SourceNamesATableOfAnotherModule() throws IOException {
        List<String> foreign = List.of(
                "app_user", "wallet", "tenant ", "user_session", "bot ", "order_rejection", "audit_outbox", "ledger");
        List<String> offenders;
        try (Stream<Path> files = Stream.concat(
                Files.walk(Path.of("src", "main", "java", "com", "memetrade", "administration")),
                Files.walk(Path.of("src", "main", "java", "com", "memetrade", "feedback")))) {
            offenders = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> {
                        try {
                            String source = Files.readString(path, StandardCharsets.UTF_8);
                            return foreign.stream()
                                    .anyMatch(table -> source.contains("from " + table)
                                            || source.contains("into " + table)
                                            || source.contains("update " + table)
                                            || source.contains("join " + table));
                        } catch (IOException unreadable) {
                            throw new java.io.UncheckedIOException(unreadable);
                        }
                    })
                    .map(Path::toString)
                    .toList();
        }

        assertThat(offenders).isEmpty();
    }

    /** The rules are not vacuous: the controllable double of the tests calls the pause outside the applier. */
    @Test
    void theRulesDetectAViolation() throws ClassNotFoundException {
        JavaClasses testOnly =
                new ClassFileImporter().importClasses(Class.forName("com.memetrade.administration.KillSwitchCrashIT"));

        assertThatThrownBy(() -> ONLY_THE_APPLIER_PAUSES_THE_SYSTEM.check(testOnly))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("SystemPause");
    }

    private static ArchCondition<JavaClass> apiRole() {
        return new ArchCondition<>("carry @ProcessRole(API)") {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                boolean api = type.tryGetAnnotationOfType(ProcessRole.class)
                        .map(role -> role.value() == ProcessRole.Kind.API)
                        .orElse(false);
                if (!api) {
                    events.add(SimpleConditionEvent.violated(type, type.getName() + " has no @ProcessRole(API)"));
                }
            }
        };
    }
}
