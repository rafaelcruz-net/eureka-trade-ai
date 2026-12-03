package com.memetrade.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.architecture.othertenant.AskingOtherTenantsSample;
import com.memetrade.architecture.othertenant.AskingThroughTheImplementationSample;
import com.memetrade.bots.api.BotOwnership;
import com.memetrade.bots.application.BotDirectoryImpl;
import com.memetrade.bots.infra.JdbcBotRepository;
import com.memetrade.bots.web.DeletionNotFound;
import com.memetrade.pnl.web.PnlController;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 261121-paper-real-unico U3, Etapa 10 (decision F-2 of the NFR Design; NFR3.13, NFR3.17): the one read outside the
 * tenant of the caller ({@code BotDirectory.ownedByAnotherTenant}, a boolean by the primary key) is asked only by the
 * path of the 404 of the reads of the P&L ({@code PnlController}); its implementation reaches the repository only
 * through the adapter of the directory. The rule fails on a sample class that asks it from anywhere else.
 */
class PnlViewsArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    private static final JavaClasses SAMPLE = new ClassFileImporter().importClasses(AskingOtherTenantsSample.class);

    private static final JavaClasses SAMPLE_THROUGH_THE_IMPLEMENTATION =
            new ClassFileImporter().importClasses(AskingThroughTheImplementationSample.class);

    /**
     * A call of {@code ownedByAnotherTenant} on the interface OR on any type that implements it (the concrete adapter
     * {@code BotDirectoryImpl} included): the owner of the target only has to be assignable to {@link BotOwnership}
     * (since 261201-bot-delete-discovery U2, ADR-006; before, {@code pnl.api.BotDirectory}).
     */
    private static final DescribedPredicate<JavaMethodCall> ASKS_OTHER_TENANTS = DescribedPredicate.describe(
            "ownedByAnotherTenant(UUID, UUID) on BotOwnership or one of its implementations",
            call -> call.getName().equals("ownedByAnotherTenant")
                    && call.getTargetOwner().isAssignableTo(BotOwnership.class));

    /**
     * Only the paths of the 404 ask whether a bot belongs to another tenant: the reads of the P&L
     * ({@code PnlController}) and, since 261201-bot-delete-discovery U2 (BR5.3, NFR3.3), the deletion and its undo
     * ({@code DeletionNotFound}, the one class of {@code bots.web} that concentrates both).
     */
    static final ArchRule ONLY_THE_404_PATH_ASKS_OTHER_TENANTS = noClasses()
            .that()
            .doNotHaveFullyQualifiedName(PnlController.class.getName())
            .and()
            .doNotHaveFullyQualifiedName(DeletionNotFound.class.getName())
            .should()
            .callMethodWhere(ASKS_OTHER_TENANTS)
            .because("the only read outside the tenant answers only the 404 of the P&L, of the deletion and of the"
                    + " undo (F-2, NFR3.17; ADR-006, NFR3.3)");

    /**
     * 261201-bot-delete-discovery U2 (SD-2, ADR-006): the {@code pnl} depends on the {@code bots} only through
     * {@code bots.api.BotOwnership}; the dependency in both directions stays limited to that interface and to
     * {@code pnl.api.BotDirectory}.
     */
    static final ArchRule PNL_SEES_ONLY_BOT_OWNERSHIP = noClasses()
            .that()
            .resideInAPackage("com.memetrade.pnl..")
            .should()
            .dependOnClassesThat(DescribedPredicate.describe(
                    "a class of the bots other than bots.api.BotOwnership",
                    (com.tngtech.archunit.core.domain.JavaClass target) ->
                            target.getPackageName().startsWith("com.memetrade.bots")
                                    && !target.getName().equals(BotOwnership.class.getName())))
            .because("the pnl asks the bots only whether a bot is of another tenant (ADR-006)");

    /** The query of the repository is reached only by the adapter of the directory. */
    static final ArchRule ONLY_THE_DIRECTORY_RUNS_THE_QUERY = noClasses()
            .that()
            .doNotHaveFullyQualifiedName(BotDirectoryImpl.class.getName())
            .should()
            .callMethod(JdbcBotRepository.class, "ownedByAnotherTenant", UUID.class, UUID.class)
            .because("the read outside the tenant has one entrance, the port of the P&L (F-2)");

    /**
     * 261201-bot-delete-discovery U1 (security-design.md SD-1, NFR3.3): the classes of the selection answer the bot of
     * another tenant with the 404 of an unknown id, read inside the tenant of the token; none of them asks whether the
     * bot belongs to another tenant, through the port or the repository.
     */
    static final ArchRule THE_SELECTION_NEVER_ASKS_OTHER_TENANTS = noClasses()
            .that()
            .haveFullyQualifiedName(com.memetrade.bots.web.BotController.class.getName())
            .or()
            .haveFullyQualifiedName(com.memetrade.bots.application.BotQueries.class.getName())
            .or()
            .haveFullyQualifiedName(com.memetrade.bots.application.BotCommandService.class.getName())
            .or()
            .haveFullyQualifiedName(com.memetrade.bots.web.SelectionBodyLimitFilter.class.getName())
            .or()
            .haveFullyQualifiedName(com.memetrade.decision.infra.CycleSelectionRecordRepository.class.getName())
            .or()
            .haveFullyQualifiedName(com.memetrade.discovery.infra.DefaultFilterController.class.getName())
            .or()
            .haveFullyQualifiedName(com.memetrade.bots.worker.DiscoverySelectionReader.class.getName())
            .should()
            .callMethodWhere(ASKS_OTHER_TENANTS)
            .orShould()
            .callMethod(JdbcBotRepository.class, "ownedByAnotherTenant", UUID.class, UUID.class)
            .because("the selection reads only inside the tenant of the token (SD-1, NFR3.3)");

    @Test
    void onlyThe404PathAsksOtherTenants() {
        ONLY_THE_404_PATH_ASKS_OTHER_TENANTS.check(PRODUCTION);
        ONLY_THE_DIRECTORY_RUNS_THE_QUERY.check(PRODUCTION);
        THE_SELECTION_NEVER_ASKS_OTHER_TENANTS.check(PRODUCTION);
    }

    /** 261201-bot-delete-discovery U2 (SD-2): the pnl sees only BotOwnership of the bots. */
    @Test
    void thePnlSeesOnlyTheOwnerQueryOfTheBots() {
        PNL_SEES_ONLY_BOT_OWNERSHIP.check(PRODUCTION);
    }

    /** The new rule fails on a class of the pnl that reaches any other class of the bots. */
    @Test
    void theRuleOfThePnlFailsOnAnyOtherClassOfTheBots() {
        assertThatThrownBy(() -> PNL_SEES_ONLY_BOT_OWNERSHIP.check(
                        new ClassFileImporter().importClasses(com.memetrade.pnl.ReachingTheBotsSample.class)))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ReachingTheBotsSample");
    }

    @Test
    void theRuleFailsOnAClassThatAsksFromAnywhereElse() {
        assertThatThrownBy(() -> ONLY_THE_404_PATH_ASKS_OTHER_TENANTS.check(SAMPLE))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(AskingOtherTenantsSample.class.getName());
    }

    @Test
    void theRuleFailsOnAClassThatAsksThroughTheConcreteAdapter() {
        assertThatThrownBy(() -> ONLY_THE_404_PATH_ASKS_OTHER_TENANTS.check(SAMPLE_THROUGH_THE_IMPLEMENTATION))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(AskingThroughTheImplementationSample.class.getName());
    }
}
