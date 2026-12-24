package com.memetrade.infra;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/** CI integrity (team.md): third-party actions pinned by commit SHA, minimal permissions, no pull_request_target. */
@Tag("u1")
class WorkflowsTest {

    private static final Path WORKFLOWS = Path.of("..", "..", ".github", "workflows");
    /** The only job of each file that may ask GitHub for an OIDC token, by exact names (founder, 2026-12-24 for the site). */
    private static final Map<String, String> OIDC_JOBS = Map.of("deploy.yml", "deploy", "site-publish.yml", "publish");

    private static final Pattern USES = Pattern.compile("(?m)^\\s*-?\\s*uses:\\s*(\\S+)");

    @Test
    void everyThirdPartyActionIsPinnedByAFullCommitSha() throws IOException {
        List<String> unpinned = new ArrayList<>();
        for (Path workflow : workflows()) {
            unpinned.addAll(unpinnedActions(Files.readString(workflow, StandardCharsets.UTF_8)));
        }
        assertThat(unpinned).isEmpty();
    }

    @Test
    void everyWorkflowDeclaresReadOnlyPermissionsAndNeverUsesPullRequestTarget() throws IOException {
        for (Path workflow : workflows()) {
            String text = Files.readString(workflow, StandardCharsets.UTF_8);
            assertThat(permissionViolations(workflow.getFileName().toString(), text))
                    .as(workflow.toString())
                    .isEmpty();
        }
    }

    /**
     * 261201-mainnet-beta-launch U1 (FR4.1, team.md "Integridade da CI"): the one write permission accepted in
     * {@code deploy.yml} is {@code id-token: write} (OIDC to AWS) inside its {@code deploy} job.
     */
    @Test
    void idTokenWriteIsAcceptedOnlyInTheDeployJobOfDeployYml() {
        assertThat(permissionViolations(
                        "deploy.yml",
                        deployWorkflow("    permissions:\n" + "      contents: read\n" + "      id-token: write\n")))
                .isEmpty();
    }

    @Test
    void idTokenWriteAtTheTopIsRefused() {
        String text = """
                name: deploy
                on: workflow_dispatch
                permissions:
                  contents: read
                  id-token: write
                jobs:
                  deploy:
                    runs-on: ubuntu-latest
                    steps:
                      - run: echo deploy
                """;

        assertThat(permissionViolations("deploy.yml", text))
                .anyMatch(violation -> violation.contains("top-level permissions"));
    }

    @Test
    void idTokenWriteInAnotherJobOrAnotherFileIsRefused() {
        String otherJob = """
                name: deploy
                on: workflow_dispatch
                permissions:
                  contents: read
                jobs:
                  verify:
                    runs-on: ubuntu-latest
                    permissions:
                      actions: read
                      id-token: write
                    steps:
                      - run: echo verify
                """;
        String deployJob = "    permissions:\n      contents: read\n      id-token: write\n";

        assertThat(permissionViolations("deploy.yml", otherJob))
                .containsExactly("job verify has the write permission id-token");
        assertThat(permissionViolations("ci.yml", deployWorkflow(deployJob)))
                .containsExactly("job deploy has the write permission id-token");
    }

    @Test
    void anyOtherWriteInTheDeployJobIsRefused() {
        assertThat(permissionViolations(
                        "deploy.yml",
                        deployWorkflow("    permissions:\n" + "      contents: write\n" + "      id-token: write\n")))
                .containsExactly("job deploy has the write permission contents");
        assertThat(permissionViolations("deploy.yml", deployWorkflow("    permissions: write-all\n")))
                .containsExactly("job deploy has the permissions write-all");
    }

    /**
     * 261221-site-comercial U5 (NFR1.9): the publication of the site has its own exception, only in the {@code publish}
     * job, which runs nothing of the build.
     */
    @Test
    void idTokenWriteIsAcceptedInThePublishJobOfTheSite() {
        assertThat(permissionViolations("site-publish.yml", siteWorkflow("publish", "id-token: write")))
                .isEmpty();
    }

    @Test
    void idTokenWriteInTheBuildOrSmokeJobOfTheSiteIsRefused() {
        for (String job : List.of("build", "smoke")) {
            assertThat(permissionViolations("site-publish.yml", siteWorkflow(job, "id-token: write")))
                    .containsExactly("job " + job + " has the write permission id-token");
        }
    }

    @Test
    void thePublishJobOfAnotherFileAndTheDeployJobOfTheSiteAreRefused() {
        for (String file : List.of("deploy.yml", "ci.yml", "site-publish.yaml")) {
            assertThat(permissionViolations(file, siteWorkflow("publish", "id-token: write")))
                    .as(file)
                    .containsExactly("job publish has the write permission id-token");
        }
        assertThat(permissionViolations(
                        "site-publish.yml", deployWorkflow("    permissions:\n      id-token: write\n")))
                .containsExactly("job deploy has the write permission id-token");
    }

    @Test
    void anyOtherWriteInThePublishJobOfTheSiteIsRefused() {
        assertThat(permissionViolations("site-publish.yml", siteWorkflow("publish", "contents: write")))
                .containsExactly("job publish has the write permission contents");
        assertThat(permissionViolations(
                        "site-publish.yml", siteWorkflow("publish", "id-token: write\n      packages: write")))
                .containsExactly("job publish has the write permission packages");
    }

    /** The three jobs of the publication, all read-only but the one given. */
    private static String siteWorkflow(String job, String permissions) {
        StringBuilder text =
                new StringBuilder("name: site-publish\non: workflow_dispatch\npermissions:\n  contents: read\njobs:\n");
        for (String name : List.of("build", "publish", "smoke")) {
            text.append("  ").append(name).append(":\n    runs-on: ubuntu-latest\n    permissions:\n      ");
            text.append(name.equals(job) ? permissions : "contents: read");
            text.append("\n    steps:\n      - run: echo ").append(name).append('\n');
        }
        return text.toString();
    }

    @Test
    void aWriteOutsideAnyPermissionsBlockAndPullRequestTargetAreRefused() {
        String text = """
                name: ci
                on:
                  pull_request_target:
                permissions:
                  contents: read
                jobs:
                  build:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: ./local-action
                        with:
                          mode: write
                """;

        assertThat(permissionViolations("ci.yml", text))
                .contains("uses pull_request_target")
                .anyMatch(violation -> violation.startsWith("has 1 write"));
    }

    @Test
    void theTopLevelMustBeExactlyContentsRead() {
        String missing = "name: x\non: push\njobs:\n  a:\n    runs-on: ubuntu-latest\n";
        String wider = "name: x\non: push\npermissions:\n  contents: read\n  actions: read\njobs: {}\n";

        assertThat(permissionViolations("x.yml", missing))
                .contains("top-level permissions must be {contents=read}: null");
        assertThat(permissionViolations("x.yml", wider))
                .contains("top-level permissions must be {contents=read}: {contents=read, actions=read}");
    }

    /**
     * Every rule of the permissions of one workflow file (team.md "Integridade da CI"): the top-level permissions are
     * exactly {@code contents: read}; no {@code pull_request_target}; no job has a {@code write} permission except
     * {@code id-token: write} in the {@code deploy} job of {@code deploy.yml} and in the {@code publish} job of
     * {@code site-publish.yml}; and the text has no other {@code : write} than that one (so a write hidden elsewhere
     * still fails).
     */
    @SuppressWarnings("unchecked")
    static List<String> permissionViolations(String fileName, String text) {
        List<String> violations = new ArrayList<>();
        Map<String, Object> yaml = new Yaml().load(text);
        String top = yaml == null ? "null" : String.valueOf(yaml.get("permissions"));
        if (!"{contents=read}".equals(top)) {
            violations.add("top-level permissions must be {contents=read}: " + top);
        }
        if (text.contains("pull_request_target")) {
            violations.add("uses pull_request_target");
        }
        int allowedWrites = 0;
        Object jobs = yaml == null ? null : yaml.get("jobs");
        if (jobs instanceof Map<?, ?> jobMap) {
            for (Map.Entry<?, ?> job : jobMap.entrySet()) {
                Object permissions = job.getValue() instanceof Map<?, ?> body
                        ? ((Map<String, Object>) body).get("permissions")
                        : null;
                if (permissions instanceof String scalar && scalar.contains("write")) {
                    violations.add("job " + job.getKey() + " has the permissions " + scalar);
                } else if (permissions instanceof Map<?, ?> scopes) {
                    for (Map.Entry<?, ?> scope : scopes.entrySet()) {
                        if (!"write".equals(String.valueOf(scope.getValue()))) {
                            continue;
                        }
                        String oidcJob = OIDC_JOBS.get(fileName);
                        if (oidcJob != null && oidcJob.equals(job.getKey()) && "id-token".equals(scope.getKey())) {
                            allowedWrites++;
                        } else {
                            violations.add("job " + job.getKey() + " has the write permission " + scope.getKey());
                        }
                    }
                }
            }
        }
        long textualWrites =
                Pattern.compile(":\\s*write\\b").matcher(text).results().count();
        long parsedViolations =
                violations.stream().filter(v -> v.contains("write")).count();
        if (textualWrites > allowedWrites + parsedViolations) {
            violations.add("has " + (textualWrites - allowedWrites - parsedViolations)
                    + " write outside the accepted id-token of the deploy or publish job");
        }
        return violations;
    }

    private static String deployWorkflow(String deployJobPermissions) {
        return "name: deploy\n"
                + "on:\n"
                + "  workflow_dispatch:\n"
                + "permissions:\n"
                + "  contents: read\n"
                + "jobs:\n"
                + "  verify:\n"
                + "    runs-on: ubuntu-latest\n"
                + "    permissions:\n"
                + "      actions: read\n"
                + "    steps:\n"
                + "      - run: echo verify\n"
                + "  deploy:\n"
                + "    needs: verify\n"
                + "    runs-on: ubuntu-latest\n"
                + "    environment: mainnet\n"
                + deployJobPermissions
                + "    steps:\n"
                + "      - run: echo deploy\n";
    }

    @Test
    void theCheckRejectsTagsAndBranches() {
        String sample = """
                steps:
                  - uses: actions/checkout@v4
                  - uses: actions/setup-node@main
                  - uses: actions/cache@5a3ec84eff668545956fd18022155c47e93e2684 # v4.2.3
                  - uses: ./local-action
                """;

        assertThat(unpinnedActions(sample)).containsExactly("actions/checkout@v4", "actions/setup-node@main");
    }

    /** U2 (NFR6.3): the backend job resolves both compositions before the tests, with placeholders only. */
    @Test
    @Tag("u2")
    @SuppressWarnings("unchecked")
    void theBackendJobChecksTheConfigOfBothCompositions() throws IOException {
        Map<String, Object> ci = new Yaml().load(Files.readString(WORKFLOWS.resolve("ci.yml"), StandardCharsets.UTF_8));
        Map<String, Object> backend = (Map<String, Object>) ((Map<String, Object>) ci.get("jobs")).get("backend");
        List<Map<String, Object>> steps = (List<Map<String, Object>>) backend.get("steps");
        Map<String, Object> composeConfig = steps.stream()
                .filter(step -> "Compose config".equals(step.get("name")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("ci.yml backend job has no 'Compose config' step"));

        assertThat(String.valueOf(composeConfig.get("run")))
                .contains("docker compose -f docker-compose.yml config --quiet")
                .contains("docker compose -f docker-compose.yml -f infra/docker-compose.test.yml config --quiet");
        assertThat(((Map<String, Object>) composeConfig.get("env")).values())
                .allMatch(value -> String.valueOf(value).startsWith("ci"));
        assertThat(steps.indexOf(composeConfig))
                .isLessThan(steps.indexOf(steps.stream()
                        .filter(step -> "Verify backend".equals(step.get("name")))
                        .findFirst()
                        .orElseThrow()));
    }

    /** U2 (C8 change): the contract job compares the guest and the administrative specifications. */
    @Test
    @Tag("u2")
    void theContractJobComparesTheAdministrativeSpecificationToo() throws IOException {
        assertThat(Files.readString(WORKFLOWS.resolve("ci.yml"), StandardCharsets.UTF_8))
                .contains("-Dtest=GuestOpenApiContractTest,AdminOpenApiContractTest");
    }

    /**
     * U3 (Infrastructure Design review finding, Passo 21): the manual load workflow offers the u3 scenario and passes
     * the invitation lookup limit next to the login limit, only to the loadtest profile of this job.
     */
    @Test
    @Tag("u3")
    @SuppressWarnings("unchecked")
    void theLoadWorkflowOffersTheU3ScenarioAndRaisesTheLookupLimitOnlyThere() throws IOException {
        String text = Files.readString(WORKFLOWS.resolve("load-test.yml"), StandardCharsets.UTF_8);
        Map<String, Object> workflow = new Yaml().load(text);
        // YAML 1.1 (SnakeYAML) reads the key "on" as the boolean true.
        Object dispatch = workflow.containsKey("on") ? workflow.get("on") : ((Map<?, ?>) workflow).get(Boolean.TRUE);

        assertThat(String.valueOf(dispatch)).contains("u3").contains("u1").contains("u4");
        Map<String, Object> jobs = (Map<String, Object>) workflow.get("jobs");
        List<Map<String, Object>> steps =
                (List<Map<String, Object>>) ((Map<String, Object>) jobs.get("load")).get("steps");
        Map<String, Object> run = steps.stream()
                .filter(step -> String.valueOf(step.get("run")).contains("scripts/load-test.sh"))
                .findFirst()
                .orElseThrow();
        Map<String, Object> env = (Map<String, Object>) run.get("env");
        assertThat(env)
                .containsEntry("SPRING_PROFILES_ACTIVE", "test,loadtest")
                .containsKeys("LOGIN_RATE_LIMIT_PER_MINUTE", "INVITE_LOOKUP_RATE_LIMIT_PER_MINUTE", "LOAD_SCENARIO");
        for (Path other : workflows()) {
            if (!other.getFileName().toString().equals("load-test.yml")) {
                assertThat(Files.readString(other, StandardCharsets.UTF_8))
                        .as(other.toString())
                        .doesNotContain("INVITE_LOOKUP_RATE_LIMIT_PER_MINUTE")
                        .doesNotContain("loadtest");
            }
        }
    }

    /** U7 (Passo 23, cicd-pipeline.md): the manual load workflow offers u7 and u7-jobs, run by scripts/load-test.sh. */
    @Test
    @Tag("u7")
    void theLoadWorkflowAndTheScriptOfferTheU7Scenarios() throws IOException {
        String workflow = Files.readString(WORKFLOWS.resolve("load-test.yml"), StandardCharsets.UTF_8);
        String script = Files.readString(Path.of("..", "..", "scripts", "load-test.sh"), StandardCharsets.UTF_8);
        String runner =
                Files.readString(Path.of("..", "..", "scripts", "load", "load-test.mjs"), StandardCharsets.UTF_8);

        assertThat(workflow).contains("- u7\n").contains("- u7-jobs\n");
        assertThat(unpinnedActions(workflow)).isEmpty();
        assertThat(script)
                .contains("  u7)")
                .contains("  u7-jobs)")
                .contains("LOADTEST_CYCLE_BOTS")
                .contains("LOADTEST_FILLS_PER_PERSON:-10000")
                .contains("DURATION_S:-600")
                .contains("DURATION_S:-1800")
                .as("one invitation per person besides the smoke account")
                .contains("Number(process.env.LOADTEST_LEDGER_PEOPLE)-1");
        assertThat(runner)
                .contains("loadtest_paper_execute_seconds")
                .contains("Seq Scan on (ledger_entry|fill)")
                .contains("execute: 0.25")
                .contains("ms > 10_000")
                .contains("components?.loadtestLedger")
                .contains("docs/perf/u7-ledger-pnl-${report.date}.md")
                .as("the scenarios run since the load cycle driver exists (Passo 23, 2026-11-04)")
                .doesNotContain("cycle principal of C10 (U5)");
        // Review repair of the U7 code generation (2026-11-04): closePositions is measured in u7 (R-04), the
        // reconciliation rounds and "check now" are bounded (R-01), and only PostgreSQL in u7 has the 1 GB memory
        // guard decided by the project owner (R-02); every other container and scenario keeps 900 MB.
        assertThat(script).contains("LOADTEST_CLOSE_BOTS=\"${LOADTEST_CLOSE_BOTS:-10}\"");
        assertThat(runner)
                .contains("const MEMORY_LIMIT_MB = 900;")
                .contains("const U7_POSTGRES_MEMORY_LIMIT_MB = 1024;")
                .contains(
                        "SCENARIO === 'u7' && container === 'postgres' ? U7_POSTGRES_MEMORY_LIMIT_MB : MEMORY_LIMIT_MB")
                .contains("loadtest_paper_close_seconds")
                .contains("close: 0.25")
                .contains("checkNow: 5.0")
                .contains("const RECONCILIATION_ROUND_LIMIT_MS = 60_000;");
        for (Path other : workflows()) {
            if (!other.getFileName().toString().equals("load-test.yml")) {
                assertThat(Files.readString(other, StandardCharsets.UTF_8))
                        .as(other.toString())
                        .doesNotContain("LOADTEST_");
            }
        }
    }

    /**
     * U6 (Passo 16, cicd-pipeline.md): the manual load workflow offers u6, run by scripts/load-test.sh over the ledger
     * load (people from LOADTEST_LEDGER_PEOPLE, no seeded fills, 60 bots, invitations as in u7), with its windows,
     * limits, plans and report in scripts/load/load-test.mjs; the actions stay pinned by SHA.
     */
    @Test
    @Tag("u6")
    void theLoadWorkflowAndTheScriptOfferTheU6Scenario() throws IOException {
        String workflow = Files.readString(WORKFLOWS.resolve("load-test.yml"), StandardCharsets.UTF_8);
        String script = Files.readString(Path.of("..", "..", "scripts", "load-test.sh"), StandardCharsets.UTF_8);
        String runner =
                Files.readString(Path.of("..", "..", "scripts", "load", "load-test.mjs"), StandardCharsets.UTF_8);

        assertThat(workflow).contains("- u6\n");
        assertThat(unpinnedActions(workflow)).isEmpty();
        assertThat(script)
                .contains("  u6)")
                .contains("LOADTEST_LEDGER_PEOPLE=\"${LOADTEST_LEDGER_PEOPLE:-20}\" LOADTEST_FILLS_PER_PERSON=0")
                .contains("LOADTEST_CYCLE_BOTS=60")
                .contains("LOADTEST_U6_ENABLED=true")
                .contains("u7 | u7-jobs | u6)")
                .doesNotContain("LOADTEST_U6_PEOPLE");
        // Loop 3 (F12): the evaluate limits and the p95 from the samples live in scripts/load/u6-evaluate.mjs.
        String evaluate =
                Files.readString(Path.of("..", "..", "scripts", "load", "u6-evaluate.mjs"), StandardCharsets.UTF_8);
        assertThat(runner)
                .contains("loadtest_risk_evaluate_seconds")
                .contains("components?.loadtestRisk")
                .contains("Seq Scan on (order_evaluation|order_rejection)")
                .contains("...U6_EVALUATE_LIMITS")
                .contains("evaluateWindowFailures(evaluateSamples.beforePurge, evaluateSamples.withPurge, U6_LIMITS)")
                .contains("rejectionsS: 1.0")
                .contains("batchMs: 100")
                .contains("docs/perf/u6-risk-control-${report.date}.md");
        assertThat(evaluate)
                .contains("evaluateS: 0.25")
                .contains("withPurgeRatio: 1.1")
                .contains("Math.ceil(0.95 * sorted.length) - 1");
    }

    /**
     * U5 (Passo 20, cicd-pipeline.md): the manual load workflow offers u5, run by scripts/load-test.sh with the worker
     * (actuator on loopback 8082, docker stats, the stopwatch lines), the bot seed and the frequent-signal scenario;
     * the ledger load of U7 stays at 0 and the actions stay pinned by SHA.
     */
    @Test
    @Tag("u5")
    void theLoadWorkflowAndTheScriptOfferTheU5Scenario() throws IOException {
        String workflow = Files.readString(WORKFLOWS.resolve("load-test.yml"), StandardCharsets.UTF_8);
        String script = Files.readString(Path.of("..", "..", "scripts", "load-test.sh"), StandardCharsets.UTF_8);
        String runner =
                Files.readString(Path.of("..", "..", "scripts", "load", "load-test.mjs"), StandardCharsets.UTF_8);
        // 261201-bot-delete-discovery U1 (PD-3): the stopwatch line is parsed in the discovery module of the runner.
        String discovery =
                Files.readString(Path.of("..", "..", "scripts", "load", "u5-discovery.mjs"), StandardCharsets.UTF_8);

        assertThat(workflow).contains("- u5\n");
        assertThat(unpinnedActions(workflow)).isEmpty();
        assertThat(script)
                .contains("  u5)")
                .contains("DURATION_S=\"${DURATION_S:-1800}\"")
                .contains("LOADTEST_U5_ENABLED=true")
                .contains("MARKET_SIMULATED_SCENARIO=FREQUENT_SIGNALS")
                .contains("export LOADTEST_LEDGER_PEOPLE=0 LOADTEST_FILLS_PER_PERSON=0 LOADTEST_CYCLE_BOTS=0")
                .contains("WORKER_CONTAINER=\"$WORKER_CONTAINER\"")
                .contains("WORKER_MANAGEMENT_URL=\"http://127.0.0.1:8082\"");
        assertThat(runner)
                .contains("components?.loadtestBots")
                .contains("loadtest_bots_cycle_seconds")
                .contains("loadtest_bots_gate_seconds")
                .contains("parseStopwatch(")
                .contains("cycleS: 2.0")
                .contains("gateS: 0.5")
                .contains("routesS: 1.0")
                .contains("screenS: 2.0")
                .contains("liveS: 4.0")
                .contains("maxConnections: 14")
                .contains("/api/v1/stream/dashboard")
                .contains("docs/perf/u5-bots-decision-${report.date}.md");
        assertThat(discovery).contains("Loadtest cycle timing");
    }

    static List<String> unpinnedActions(String workflow) {
        List<String> unpinned = new ArrayList<>();
        Matcher matcher = USES.matcher(workflow);
        while (matcher.find()) {
            String action = matcher.group(1);
            if (!action.startsWith("./") && !action.matches("[^@]+@[0-9a-f]{40}")) {
                unpinned.add(action);
            }
        }
        return unpinned;
    }

    /**
     * U8 (R-03 of the Infrastructure Design): the administrator app has its own lockfile, so the dependency audit and
     * the automatic update PRs cover it next to apps/web, with the same wait for new npm versions.
     */
    @Test
    @Tag("u8")
    @SuppressWarnings("unchecked")
    void theAdministratorAppIsAuditedAndUpdatedLikeTheGuestApp() throws IOException {
        assertThat(Files.readString(WORKFLOWS.resolve("security.yml"), StandardCharsets.UTF_8))
                .contains("pnpm --dir apps/web audit --audit-level high")
                .contains("pnpm --dir apps/admin audit --audit-level high");

        Map<String, Object> dependabot = new Yaml()
                .load(Files.readString(WORKFLOWS.getParent().resolve("dependabot.yml"), StandardCharsets.UTF_8));
        List<Map<String, Object>> updates = (List<Map<String, Object>>) dependabot.get("updates");
        Map<String, Object> adminNpm = updates.stream()
                .filter(u -> "npm".equals(u.get("package-ecosystem")) && "/apps/admin".equals(u.get("directory")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("dependabot.yml has no npm entry for /apps/admin"));
        assertThat(((Map<String, Object>) adminNpm.get("cooldown")).get("default-days"))
                .isEqualTo(5);
        Map<String, Object> docker = updates.stream()
                .filter(u -> "docker".equals(u.get("package-ecosystem")))
                .findFirst()
                .orElseThrow();
        assertThat((List<String>) docker.get("directories")).contains("/apps/admin");
    }

    private static List<Path> workflows() throws IOException {
        try (Stream<Path> files = Files.list(WORKFLOWS)) {
            List<Path> found = files.filter(p -> p.toString().endsWith(".yml")).toList();
            assertThat(found).isNotEmpty();
            return found;
        }
    }
}
