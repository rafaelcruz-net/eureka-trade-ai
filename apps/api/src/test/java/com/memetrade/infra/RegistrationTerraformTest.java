package com.memetrade.infra;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * 261229-cadastro-usuario U3, Steps 6 and 7 (NFR1.1, NFR1.3, NFR8.1; SD-3, SD-5): the Terraform gives the api the
 * variables that {@code application.yml} reads for the registration, by the same names, and no file of the Terraform
 * writes the value of a secret. The containers and the roles are checked by {@code services_secrets.tftest.hcl}.
 */
@Tag("u3-publication-readiness")
class RegistrationTerraformTest {

    private static final Path TERRAFORM = Path.of("..", "..", "infra", "terraform");
    private static final Path APPLICATION = Path.of("src", "main", "resources", "application.yml");

    private static final Pattern VARIABLE = Pattern.compile("^\\$\\{([A-Z_]+):.*}$");
    /** What puts a value in a secret: the version resource or its argument, in any provider spelling. */
    private static final Pattern SECRET_VALUE =
            Pattern.compile("(?m)^[^#\\n]*(aws_secretsmanager_secret_version|\\bsecret_(string|binary)\\w*\\s*=)");

    /** The variable of each setting of the registration that comes from the environment, by the name of the setting. */
    @SuppressWarnings("unchecked")
    private static Map<String, String> variables() throws IOException {
        Map<String, String> variables = new TreeMap<>();
        for (Object document : new Yaml().loadAll(Files.readString(APPLICATION, StandardCharsets.UTF_8))) {
            Object memetrade = ((Map<String, Object>) document).get("memetrade");
            if (memetrade instanceof Map<?, ?> settings && settings.get("registration") instanceof Map<?, ?> values) {
                values.forEach((name, value) -> {
                    Matcher variable = VARIABLE.matcher(String.valueOf(value));
                    if (variable.matches()) {
                        variables.put(String.valueOf(name), variable.group(1));
                    }
                });
            }
        }
        return variables;
    }

    private static String terraform(String file) throws IOException {
        return Files.readString(TERRAFORM.resolve(file), StandardCharsets.UTF_8);
    }

    /** The text from {@code start} to the first {@code end} after it. */
    private static String between(String text, String start, String end) {
        int from = text.indexOf(start);
        assertThat(from).as(start).isNotNegative();
        return text.substring(from, text.indexOf(end, from));
    }

    @Test
    void theKeysReachTheApiByTheNamesItReads() throws IOException {
        Map<String, String> variables = variables();
        String services = terraform("modules/services/api-worker.tf");
        String api = between(services, "api_secrets = [", "\n  ]");
        String worker = between(services, "worker_secrets = concat([", "\n  ]");

        for (String key : List.of("request-digest-hmac-key", "cpf-key", "cpf-hmac-key")) {
            String variable = variables.get(key);
            assertThat(variable).as(key).isNotNull();
            assertThat(api).as(key).contains("name = \"" + variable + "\"");
            assertThat(worker).as(key).doesNotContain(variable);
        }
    }

    @Test
    void theSwitchHasTheNameTheApiReadsAndIsInTheCommonBlock() throws IOException {
        String main = terraform("main.tf");

        assertThat(between(main, "app_environment = merge({", "api_environment = merge({"))
                .contains(variables().get("enabled") + " = tostring(var.registration_enabled)");
        assertThat(between(main, "variable \"registration_enabled\"", "\n}")).containsPattern("default\\s*= false");
        assertThat(terraform("environments/mainnet.tfvars.example"))
                .containsPattern("(?m)^registration_enabled\\s*= false$");
    }

    @Test
    void noTerraformFileWritesTheValueOfASecret() throws IOException {
        try (Stream<Path> files = Files.walk(TERRAFORM)) {
            List<Path> sources = files.filter(file -> !file.toString().contains(".terraform" + java.io.File.separator))
                    .filter(file -> file.toString().endsWith(".tf"))
                    .toList();

            assertThat(sources).hasSizeGreaterThan(10).allSatisfy(file -> assertThat(
                            Files.readString(file, StandardCharsets.UTF_8))
                    .as("%s", file)
                    .doesNotContainPattern(SECRET_VALUE));
        }
        // The pattern does find a value, written either way.
        assertThat("resource \"aws_secretsmanager_secret_version\" \"x\" {}").containsPattern(SECRET_VALUE);
        assertThat("  secret_string = random_password.x.result").containsPattern(SECRET_VALUE);
    }
}
