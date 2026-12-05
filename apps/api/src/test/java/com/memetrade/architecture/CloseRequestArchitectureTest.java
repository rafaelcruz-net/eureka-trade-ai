package com.memetrade.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.architecture.closerequest.CallingPositionCloseSample;
import com.memetrade.architecture.closerequest.ForeignCloseQuantitySourceSample;
import com.memetrade.bots.domain.TenantScope;
import com.memetrade.bots.infra.JdbcPositionCloseRequestRepository;
import com.memetrade.realexecution.api.CloseQuantitySource;
import com.memetrade.realexecution.api.PositionClose;
import com.memetrade.realexecution.archsample.ReadingThePnlSample;
import com.memetrade.realexecution.infra.JdbcCloseItemRepository;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * 261201-bot-delete-discovery U4, Step 14 (security-design.md SD-1 and SD-5; NFR3.3): the boundaries of the close
 * requests. Each rule is proven on a sample made to break it.
 *
 * <ul>
 *   <li>{@code REALEXECUTION_DOES_NOT_DEPEND_ON_PNL}: the REAL execution never reads the P&L; it receives the quantity
 *       of a bot through {@link CloseQuantitySource};
 *   <li>{@code ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE}: the only implementation lives in the {@code bots} module;
 *   <li>{@code ONLY_BOTS_CALLS_POSITION_CLOSE}: outside its owner, only the {@code bots} module calls
 *       {@link PositionClose};
 *   <li>the tenant in every method and every statement of the two new repositories (the scan of the job is the one
 *       statement without a tenant, and it hands the job the tenant recorded in each item);
 *   <li>no module reads the table of the other: the {@code bots} never reads the items nor the receipts, the REAL
 *       execution never reads the requests.
 * </ul>
 */
class CloseRequestArchitectureTest {

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.memetrade");

    private static final Path MAIN = Path.of("src", "main", "java");

    static final ArchRule REALEXECUTION_DOES_NOT_DEPEND_ON_PNL = noClasses()
            .that()
            .resideInAPackage("com.memetrade.realexecution..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.memetrade.pnl..")
            .because("the REAL execution receives the quantity of a bot through CloseQuantitySource (BR2.1, C9)");

    static final ArchRule ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE = classes()
            .that()
            .implement(CloseQuantitySource.class)
            .should()
            .resideInAPackage("com.memetrade.bots..")
            .because("the quantity of a bot comes from the read of the bots (BR2.1, C9)");

    static final ArchRule ONLY_BOTS_CALLS_POSITION_CLOSE = noClasses()
            .that()
            .resideOutsideOfPackages("com.memetrade.bots..", "com.memetrade.realexecution..")
            .should()
            .dependOnClassesThat()
            .areAssignableTo(PositionClose.class)
            .because("only the bots ask for a close request and read it (C9, SD-5)");

    @Test
    void theRealExecutionNeverDependsOnThePnl() {
        REALEXECUTION_DOES_NOT_DEPEND_ON_PNL.check(PRODUCTION);
        JavaClasses sample = new ClassFileImporter().importClasses(ReadingThePnlSample.class);
        assertThatThrownBy(() -> REALEXECUTION_DOES_NOT_DEPEND_ON_PNL.check(sample))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    void onlyTheBotsImplementTheSourceOfTheQuantity() {
        ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE.check(PRODUCTION);
        assertThat(PRODUCTION.stream()
                        .filter(type -> type.isAssignableTo(CloseQuantitySource.class) && !type.isInterface())
                        .map(type -> type.getName())
                        .toList())
                .containsExactly("com.memetrade.bots.infra.BotHoldingsAdapter");
        JavaClasses sample = new ClassFileImporter().importClasses(ForeignCloseQuantitySourceSample.class);
        assertThatThrownBy(() -> ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE.check(sample))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    void onlyTheBotsCallThePositionClose() {
        ONLY_BOTS_CALLS_POSITION_CLOSE.check(PRODUCTION);
        JavaClasses sample = new ClassFileImporter().importClasses(CallingPositionCloseSample.class);
        assertThatThrownBy(() -> ONLY_BOTS_CALLS_POSITION_CLOSE.check(sample)).isInstanceOf(AssertionError.class);
    }

    @Test
    void theRepositoryOfTheRequestsAlwaysTakesTheTenant() throws IOException {
        for (Method method : JdbcPositionCloseRequestRepository.class.getDeclaredMethods()) {
            if (Modifier.isPublic(method.getModifiers())) {
                assertThat(method.getParameterTypes()).as(method.getName()).contains(TenantScope.class);
            }
        }
        String code = code(MAIN.resolve("com/memetrade/bots/infra/JdbcPositionCloseRequestRepository.java"));
        assertThat(count(code, "jdbc\\.sql\\(")).as("statements").isEqualTo(2);
        assertThat(count(code, "tenant_id = :tenant"))
                .as("statements that filter by the tenant")
                .isEqualTo(2);
    }

    @Test
    void theRepositoryOfTheItemsTakesTheTenantEverywhereButTheScanOfTheJob() throws IOException {
        for (Method method : JdbcCloseItemRepository.class.getDeclaredMethods()) {
            if (Modifier.isPublic(method.getModifiers()) && !method.getName().equals("openRequests")) {
                assertThat(method.getParameterTypes()[0])
                        .as("the first parameter of %s is the tenant", method.getName())
                        .isEqualTo(UUID.class);
            }
        }
        String code = code(MAIN.resolve("com/memetrade/realexecution/infra/JdbcCloseItemRepository.java"));
        String[] parts = code.split("\"\"\"", -1);
        List<String> statements = new java.util.ArrayList<>();
        for (int i = 1; i < parts.length; i += 2) {
            statements.add(parts[i]);
        }
        assertThat(statements).as("the SQL text blocks").hasSize(10);
        assertThat(statements.stream()
                        .filter(sql -> !sql.contains("tenant_id = :tenant"))
                        .filter(sql -> !sql.contains("insert into real_close_item")))
                .as("only the scan of the job reads without the tenant")
                .singleElement()
                .satisfies(sql ->
                        assertThat(sql).contains("from real_close_item i").contains("group by"));
        assertThat(statements.stream().filter(sql -> sql.contains("insert into real_close_item")))
                .as("the insert writes the tenant of the request")
                .allSatisfy(sql -> assertThat(sql).contains(":tenant"));
        assertThat(code).contains("public List<OpenRequest> openRequests(int limit)");
    }

    @Test
    void noModuleReadsTheTableOfTheOther() throws IOException {
        for (Path file : sources("com/memetrade/bots")) {
            assertThat(code(file))
                    .as(file.toString())
                    .doesNotContain("real_close_item")
                    .doesNotContain("real_close_outcome");
        }
        for (Path file : sources("com/memetrade/realexecution")) {
            assertThat(code(file)).as(file.toString()).doesNotContain("bot_position_close_request");
        }
    }

    @Test
    void theRuleOfTheTablesFailsOnACodeThatReadsTheTableOfTheOther() {
        String sample = "jdbc.sql(\"select count(*) from real_close_item where bot_id = :bot\")";

        assertThatThrownBy(() -> assertThat(sample).doesNotContain("real_close_item"))
                .isInstanceOf(AssertionError.class);
    }

    private static List<Path> sources(String folder) throws IOException {
        try (Stream<Path> files = Files.walk(MAIN.resolve(folder))) {
            return files.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    /** The source without its comments: a Javadoc may name a table; only the code counts. */
    private static String code(Path file) throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        return text.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)^\\s*//.*$", "");
    }

    private static int count(String code, String pattern) {
        return code.split(pattern, -1).length - 1;
    }
}
