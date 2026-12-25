# Alarms of the count of visits of the commercial site (261221-site-comercial U6; OD-3). The same names, thresholds and
# windows as infra/observability/site-visits-alerts.yml (Prometheus, checked by promtool); SiteVisitsAlarmParityTest
# compares both files. The metric reaches Eureka/App through the allow-list of app-metrics.tf with the label outcome
# only, never an address, a key nor the header of the browser. They exist with or without the site: without it the
# counts stay at zero.

resource "aws_cloudwatch_metric_alarm" "site_visits_ip_limit_high" {
  alarm_name          = "${var.name}-site-visits-ip-limit-high"
  alarm_description   = "More than 100 visits were refused by the limit per origin in 1 hour (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "site_visits_total"
  dimensions          = { outcome = "ip_limit" }
  statistic           = "Sum"
  period              = 3600
  evaluation_periods  = 1
  threshold           = 100
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}

resource "aws_cloudwatch_metric_alarm" "site_visits_route_failing" {
  alarm_name          = "${var.name}-site-visits-route-failing"
  alarm_description   = "The route of the count of visits failed 5 or more times in 1 hour (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "site_visits_total"
  dimensions          = { outcome = "failure" }
  statistic           = "Sum"
  period              = 3600
  evaluation_periods  = 1
  threshold           = 5
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}
