package com.memetrade.waitlist.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.infra.IdentityPurgeProperties;
import com.memetrade.infra.CloudWatchWindows;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.yaml.snakeyaml.Yaml;

/**
 * 261221-site-comercial U5 (SD-7, NFR8.1): the alert rules of the request for an invite in
 * {@code infra/observability/waitlist-alerts.yml} (Prometheus, promtool) and the CloudWatch alarms in
 * {@code infra/terraform/modules/observability/waitlist.tf} have the same names, limits, windows and rule for missing
 * data. The limits and the windows are read from the expressions of the rules. 261229-cadastro-usuario U2 (NFR10.5): the
 * two files also hold the rule and the alarm of the purge of the e-mails of the invitations. 261229-cadastro-usuario U3
 * (NFR10.1, NFR10.2): and those of a stored CPF that could not be read, with a runbook of its own; U4 (NFR10.7): and
 * those of the standing of an account that could not be read.
 */
class WaitlistAlarmParityTest {

    private static final Path ROOT = Path.of("..", "..");
    private static final Path RULES = ROOT.resolve("infra/observability/waitlist-alerts.yml");
    private static final Path ALARMS = ROOT.resolve("infra/terraform/modules/observability/waitlist.tf");

    /** Each purge by its rule: the start of the name of its metrics and the longest time between two rounds. */
    private static final Map<String, Purge> PURGES = Map.of(
            "waitlist-purge-stale", new Purge("waitlist_purge", WaitlistProperties.MAX_PURGE_INTERVAL),
            "invite-email-purge-stale",
                    new Purge("invite_email_purge", IdentityPurgeProperties.MAX_INVITE_EMAIL_INTERVAL));

    private record Purge(String metrics, Duration maxInterval) {}

    private static final Pattern RESOURCE = Pattern.compile("(?m)^resource \"aws_cloudwatch_metric_alarm\" ");
    /** The comparison of a rule: {@code metric{label="value"} ... > 100}, with an optional range in hours or minutes. */
    private static final Pattern COUNT = Pattern.compile(
            "((?:waitlist|memetrade_registration|memetrade_account_standing)_\\w+)(?:\\{(\\w+)=\"(\\w+)\"})?(?:\\[(\\d+[hm])])?\\)+\\s*(>=|>)\\s*(\\d+)",
            Pattern.DOTALL);

    /** The runbook of each rule that is not of the site. */
    private static final Map<String, String> RUNBOOKS = Map.of(
            "registration-cpf-unreadable", "docs/runbooks/cadastro-publicacao.md",
            "account-standing-unreadable", "docs/runbooks/cadastro-publicacao.md");

    @SuppressWarnings("unchecked")
    private static Map<String, String> rules() throws IOException {
        Map<String, Object> document = new Yaml().load(Files.readString(RULES, StandardCharsets.UTF_8));
        Map<String, String> rules = new LinkedHashMap<>();
        for (Map<String, Object> group : (List<Map<String, Object>>) document.get("groups")) {
            for (Map<String, Object> rule : (List<Map<String, Object>>) group.get("rules")) {
                String name = String.valueOf(rule.get("alert"));
                rules.put(
                        name.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT),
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

    private static long window(String block) {
        return Long.parseLong(value(block, "period")) * Long.parseLong(value(block, "evaluation_periods"));
    }

    private static Matcher count(String name, String expression) {
        Matcher count = COUNT.matcher(expression);
        assertThat(count.find()).as(name + ": " + expression).isTrue();
        return count;
    }

    @Test
    void everyRuleHasItsAlarmWithTheSameRuleForMissingData() throws IOException {
        Map<String, String> rules = rules();
        Map<String, String> alarms = alarms();

        assertThat(rules).hasSize(7);
        assertThat(alarms.keySet()).containsExactlyInAnyOrderElementsOf(rules.keySet());
        rules.forEach((name, expression) -> {
            String block = alarms.get(name);
            // A rule with absent() fires when the metric is gone; the others stay quiet.
            assertThat(value(block, "treat_missing_data"))
                    .as(name)
                    .isEqualTo(expression.contains("absent(") ? "breaching" : "notBreaching");
            assertThat(value(block, "alarm_actions")).as(name).isEqualTo("[var.alarm_topic_arn]");
            String runbook = RUNBOOKS.getOrDefault(name, "docs/runbooks/site-publication.md");
            assertThat(value(block, "alarm_description")).as(name).contains(runbook);
            assertThat(ROOT.resolve(runbook)).as(name).exists();
        });
    }

    @Test
    void theCountsHaveTheSameMetricLimitAndWindow() throws Exception {
        Map<String, String> alarms = alarms();
        // The total of the day is a gauge without a range in its rule: its window is the interval between two readings.
        long refresh = Duration.parse(WaitlistDailyTotalRefresher.class
                        .getMethod("refresh")
                        .getAnnotation(Scheduled.class)
                        .fixedDelayString())
                .toSeconds();

        Map<String, String> counts = rules();
        counts.keySet().removeAll(PURGES.keySet());
        assertThat(counts).hasSize(5);
        counts.forEach((name, expression) -> {
            Matcher count = count(name, expression);
            String block = alarms.get(name);

            assertThat(value(block, "metric_name")).as(name).isEqualTo(count.group(1));
            if (count.group(2) == null) {
                // Without a range it is the gauge of the day; with one, a count that has no label.
                assertThat(block).as(name).doesNotContainPattern("(?m)^\\s*dimensions\\s*=");
                assertThat(value(block, "statistic")).as(name).isEqualTo(count.group(4) == null ? "Maximum" : "Sum");
            } else {
                assertThat(block)
                        .as(name)
                        .containsPattern(
                                "(?m)^\\s*dimensions\\s*= \\{ " + count.group(2) + " = \"" + count.group(3) + "\" }$");
                assertThat(value(block, "statistic")).as(name).isEqualTo("Sum");
            }
            assertThat(value(block, "comparison_operator"))
                    .as(name)
                    .isEqualTo(">=".equals(count.group(5)) ? "GreaterThanOrEqualToThreshold" : "GreaterThanThreshold");
            assertThat(new BigDecimal(value(block, "threshold"))).as(name).isEqualByComparingTo(count.group(6));

            long prometheus = count.group(4) == null
                    ? refresh
                    : Duration.parse("PT" + count.group(4).toUpperCase(Locale.ROOT))
                            .toSeconds();
            assertThat(window(block)).as(name).isEqualTo(CloudWatchWindows.cloudWindow(prometheus, false));
        });
    }

    /**
     * The rule compares the instant of the last success with the current time, which a simple alarm cannot do. The alarm
     * looks at the same 3 hours through the count of successful rounds, one or more per period, with two reads in each.
     */
    @ParameterizedTest
    @ValueSource(strings = {"waitlist-purge-stale", "invite-email-purge-stale"})
    void thePurgeAlarmLooksAtTheSameHoursThroughTheSuccessfulRounds(String name) throws IOException {
        Purge purge = PURGES.get(name);
        String expression = rules().get(name);
        String block = alarms().get(name);
        Matcher seconds = Pattern.compile("time\\(\\) - max\\(" + purge.metrics() + "_last_success_seconds\\) > (\\d+)")
                .matcher(expression);
        assertThat(seconds.find()).as(expression).isTrue();
        long prometheus = Long.parseLong(seconds.group(1));

        assertThat(expression).contains("[" + prometheus / 3600 + "h:");
        assertThat(window(block)).isEqualTo(CloudWatchWindows.cloudWindow(prometheus, true));
        assertThat(expression).contains("absent(" + purge.metrics() + "_last_success_seconds)");
        assertThat(value(block, "metric_name")).isEqualTo(purge.metrics() + "_runs_total");
        assertThat(block).containsPattern("dimensions\\s*=\\s*\\{ result = \"success\" }");
        assertThat(value(block, "statistic")).isEqualTo("Sum");
        assertThat(value(block, "comparison_operator")).isEqualTo("LessThanThreshold");
        assertThat(value(block, "threshold")).isEqualTo("1");
        long period = Long.parseLong(value(block, "period"));
        assertThat(period % CloudWatchWindows.TWO_READS_SECONDS).isZero();
        assertThat(period)
                .as("one round per period")
                .isGreaterThanOrEqualTo(purge.maxInterval().toSeconds());
    }
}
