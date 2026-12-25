package com.memetrade.sitevisits.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.infra.CloudWatchWindows;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * 261221-site-comercial U6 (OD-3): the alert rules of the count of visits in
 * {@code infra/observability/site-visits-alerts.yml} (Prometheus, promtool) and the CloudWatch alarms in
 * {@code infra/terraform/modules/observability/site-visits.tf} have the same names, metric, limits, windows and rule for
 * missing data. The limits and the windows are read from the expressions of the rules.
 */
class SiteVisitsAlarmParityTest {

    private static final Path ROOT = Path.of("..", "..");
    private static final Path RULES = ROOT.resolve("infra/observability/site-visits-alerts.yml");
    private static final Path ALARMS = ROOT.resolve("infra/terraform/modules/observability/site-visits.tf");

    private static final Pattern RESOURCE = Pattern.compile("(?m)^resource \"aws_cloudwatch_metric_alarm\" ");
    private static final Pattern COUNT = Pattern.compile(
            "sum\\(increase\\((site_visits_total)\\{(outcome)=\"(\\w+)\"}\\[(\\d+)h]\\)\\) (>=|>) (\\d+)");

    @Test
    void everyRuleHasItsAlarmWithTheSameMetricLimitAndWindow() throws IOException {
        Map<String, String> rules = rules();
        Map<String, String> alarms = alarms();

        assertThat(rules).containsOnlyKeys("site-visits-ip-limit-high", "site-visits-route-failing");
        assertThat(alarms.keySet()).containsExactlyInAnyOrderElementsOf(rules.keySet());
        rules.forEach((name, expression) -> {
            String block = alarms.get(name);
            Matcher count = COUNT.matcher(expression);
            assertThat(count.matches()).as(name + ": " + expression).isTrue();

            assertThat(value(block, "metric_name")).as(name).isEqualTo(count.group(1));
            assertThat(block)
                    .as(name)
                    .containsPattern(
                            "(?m)^\\s*dimensions\\s*= \\{ " + count.group(2) + " = \"" + count.group(3) + "\" }$");
            assertThat(value(block, "statistic")).as(name).isEqualTo("Sum");
            assertThat(value(block, "comparison_operator"))
                    .as(name)
                    .isEqualTo(">=".equals(count.group(5)) ? "GreaterThanOrEqualToThreshold" : "GreaterThanThreshold");
            assertThat(new BigDecimal(value(block, "threshold"))).as(name).isEqualByComparingTo(count.group(6));
            long window = Long.parseLong(value(block, "period")) * Long.parseLong(value(block, "evaluation_periods"));
            assertThat(window)
                    .as(name)
                    .isEqualTo(CloudWatchWindows.cloudWindow(Long.parseLong(count.group(4)) * 3600, false));
        });
    }

    /** Without data nothing fires; the topic and the runbook are the ones of the site. */
    @Test
    void everyAlarmStaysQuietWithoutDataAndPointsToTheRunbook() throws IOException {
        assertThat(alarms()).hasSize(2).allSatisfy((name, block) -> {
            assertThat(value(block, "treat_missing_data")).isEqualTo("notBreaching");
            assertThat(value(block, "alarm_actions")).isEqualTo("[var.alarm_topic_arn]");
            assertThat(value(block, "alarm_description")).contains("docs/runbooks/site-publication.md");
        });
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> rules() throws IOException {
        Map<String, Object> document = new Yaml().load(Files.readString(RULES, StandardCharsets.UTF_8));
        Map<String, String> rules = new LinkedHashMap<>();
        for (Map<String, Object> group : (List<Map<String, Object>>) document.get("groups")) {
            for (Map<String, Object> rule : (List<Map<String, Object>>) group.get("rules")) {
                rules.put(
                        String.valueOf(rule.get("alert"))
                                .replaceAll("([a-z0-9])([A-Z])", "$1-$2")
                                .toLowerCase(Locale.ROOT),
                        String.valueOf(rule.get("expr")));
            }
        }
        return rules;
    }

    /** The block of each alarm by its name without the prefix of the environment. */
    private static Map<String, String> alarms() throws IOException {
        Map<String, String> alarms = new LinkedHashMap<>();
        String[] parts = RESOURCE.split(Files.readString(ALARMS, StandardCharsets.UTF_8));
        for (String block : List.of(parts).subList(1, parts.length)) {
            alarms.put(value(block, "alarm_name").replace("${var.name}-", ""), block);
        }
        return alarms;
    }

    private static String value(String block, String argument) {
        Matcher matcher = Pattern.compile("(?m)^\\s*" + argument + "\\s*=\\s*\"?([^\"\\n]+?)\"?$")
                .matcher(block);
        assertThat(matcher.find()).as(argument + " in " + block).isTrue();
        return matcher.group(1);
    }
}
